package com.osen.ledger.application.service;

import com.osen.ledger.application.model.CommissionFact;
import com.osen.ledger.application.model.Movement;
import com.osen.ledger.application.model.PostingResult;
import com.osen.ledger.domain.account.Account;
import com.osen.ledger.domain.journal.Line;
import com.osen.ledger.domain.journal.NewEntry;
import com.osen.ledger.domain.journal.Side;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

@Service
public class CommissionBookkeeper {

    private static final String SOURCE_SYSTEM = "commissions-engine";

    private final AccountService accounts;
    private final PostingService postings;

    public CommissionBookkeeper(AccountService accounts, PostingService postings) {
        this.accounts = accounts;
        this.postings = postings;
    }

    /** Vacío si el hecho no mueve dinero. */
    public Mono<PostingResult> record(CommissionFact fact) {
        return Mono.justOrEmpty(fact.toMovement()).flatMap(movement -> accounts.ensure(movement.debit())
                .flatMap(debit -> accounts.ensure(movement.credit())
                        .flatMap(credit -> postings.post(toEntry(fact, movement, debit, credit)))));
    }

    private static NewEntry toEntry(CommissionFact fact, Movement movement, Account debit, Account credit) {
        return new NewEntry(
                SOURCE_SYSTEM,
                fact.operationId().toString(),
                fact.type() + " participant " + fact.participantId(),
                fact.occurredAt(),
                List.of(
                        new Line(debit.id(), Side.DEBIT, movement.amount()),
                        new Line(credit.id(), Side.CREDIT, movement.amount())),
                Map.of(
                        "factType", fact.type().name(),
                        "participantId", fact.participantId().toString(),
                        "messageId", fact.messageId().toString()));
    }
}
