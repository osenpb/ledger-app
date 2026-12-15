package com.osen.ledger.application.service;

import com.osen.ledger.application.model.PostingResult;
import com.osen.ledger.application.port.AccountRepository;
import com.osen.ledger.application.port.PostingRuleRepository;
import com.osen.ledger.domain.account.Account;
import com.osen.ledger.domain.exception.InvalidEntryException;
import com.osen.ledger.domain.journal.Line;
import com.osen.ledger.domain.journal.NewEntry;
import com.osen.ledger.domain.journal.Side;
import com.osen.ledger.domain.posting.BusinessEvent;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

/**
 * Convierte el hecho de un sistema de negocio en un asiento según su regla de contabilización. El {@code eventId} es el
 * {@code externalId} del asiento, así que un evento repetido no se duplica.
 */
@Service
public class EventPostingService {

    private static final Pattern PLACEHOLDER = Pattern.compile("\\{(\\w+)}");

    private final PostingRuleRepository rules;
    private final AccountRepository accounts;
    private final PostingService postings;

    public EventPostingService(PostingRuleRepository rules, AccountRepository accounts, PostingService postings) {
        this.rules = rules;
        this.accounts = accounts;
        this.postings = postings;
    }

    public Mono<PostingResult> post(BusinessEvent event) {
        return Mono.defer(() -> {
            if (event.amount().signum() == 0) {
                return Mono.error(new InvalidEntryException("event amount must not be zero"));
            }
            return rules.find(event.sourceSystem(), event.eventType())
                    .switchIfEmpty(Mono.error(() -> new InvalidEntryException(
                            "no posting rule for " + event.sourceSystem() + "/" + event.eventType())))
                    .flatMap(rule -> resolve(rule.debitAccount(), event)
                            .flatMap(debit -> resolve(rule.creditAccount(), event)
                                    .flatMap(credit -> postings.post(toEntry(event, debit, credit)))));
        });
    }

    private static NewEntry toEntry(BusinessEvent event, Account ruleDebit, Account ruleCredit) {
        boolean positive = event.amount().signum() > 0;
        Account debit = positive ? ruleDebit : ruleCredit;
        Account credit = positive ? ruleCredit : ruleDebit;
        BigDecimal amount = event.amount().abs();
        Map<String, String> metadata = new HashMap<>(event.attributes());
        metadata.put("eventType", event.eventType());

        return new NewEntry(
                event.sourceSystem(),
                event.eventId(),
                Objects.requireNonNullElse(event.description(), event.eventType()),
                event.occurredAt(),
                List.of(new Line(debit.id(), Side.DEBIT, amount), new Line(credit.id(), Side.CREDIT, amount)),
                metadata);
    }

    private Mono<Account> resolve(String template, BusinessEvent event) {
        return Mono.fromSupplier(() -> accountCode(template, event)).flatMap(code -> accounts.findByCode(code)
                .switchIfEmpty(Mono.error(() -> new InvalidEntryException("unknown account " + code)))
                .flatMap(account -> account.currency().equals(event.currency())
                        ? Mono.just(account)
                        : Mono.error(new InvalidEntryException("account " + code + " is in " + account.currency()
                                + ", the event is in " + event.currency()))));
    }

    private static String accountCode(String template, BusinessEvent event) {
        return PLACEHOLDER.matcher(template).replaceAll(match -> {
            String key = match.group(1);
            String value = "currency".equals(key)
                    ? event.currency()
                    : event.attributes().get(key);
            if (value == null) {
                throw new InvalidEntryException("event has no attribute '" + key + "'");
            }
            return Matcher.quoteReplacement(value);
        });
    }
}
