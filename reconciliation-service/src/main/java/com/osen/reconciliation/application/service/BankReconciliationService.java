package com.osen.reconciliation.application.service;

import com.osen.reconciliation.application.model.BankReconciliation;
import com.osen.reconciliation.application.model.SavedBankReconciliation;
import com.osen.reconciliation.application.port.LedgerProjection;
import com.osen.reconciliation.application.port.ReconciliationRepository;
import com.osen.reconciliation.domain.Currencies;
import com.osen.reconciliation.domain.bank.BankLine;
import com.osen.reconciliation.domain.bank.BankMatch;
import com.osen.reconciliation.domain.bank.BankMatcher;
import com.osen.reconciliation.domain.exception.InvalidEntryException;
import com.osen.reconciliation.domain.exception.NotFoundException;
import com.osen.reconciliation.domain.ledger.Account;
import com.osen.reconciliation.domain.ledger.AccountMovement;
import com.osen.reconciliation.domain.ledger.AccountType;
import com.osen.reconciliation.domain.reconciliation.DiscrepancyKind;
import com.osen.reconciliation.domain.reconciliation.NewReconciliationItem;
import com.osen.reconciliation.domain.reconciliation.RunKind;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

/**
 * Concilia el extracto de un banco con los movimientos de su cuenta en el ledger, en [from, to), con fechas:
 * {@code from} incluida y {@code to} excluida, en la zona horaria del banco. Las diferencias se guardan como una corrida
 * BANK, con el mismo ciclo OPEN/RESOLVED/IGNORED que la conciliación con el origen. No modifica el ledger: una comisión
 * bancaria que falta se corrige registrando un asiento aparte.
 */
@Service
public class BankReconciliationService {

    private static final int MAX_TOLERANCE_DAYS = 5;
    private static final int MAX_ID_LENGTH = 120;

    private final LedgerProjection ledger;
    private final ReconciliationRepository repository;

    public BankReconciliationService(LedgerProjection ledger, ReconciliationRepository repository) {
        this.ledger = ledger;
        this.repository = repository;
    }

    public Mono<SavedBankReconciliation> run(
            String accountCode, LocalDate from, LocalDate to, List<BankLine> lines, ZoneId zone, int toleranceDays) {
        return Mono.defer(() -> {
            if (!from.isBefore(to)) {
                return Mono.error(new InvalidEntryException("'from' must be before 'to'"));
            }
            if (toleranceDays < 0 || toleranceDays > MAX_TOLERANCE_DAYS) {
                return Mono.error(new InvalidEntryException("toleranceDays must be between 0 and 5"));
            }
            Instant start = from.atStartOfDay(zone).toInstant();
            Instant end = to.atStartOfDay(zone).toInstant();

            return bank(accountCode).flatMap(account -> {
                List<BankLine> checked = lines.stream()
                        .map(line -> check(line, account.currency(), from, to))
                        .toList();
                // Se buscan movimientos algo más allá del período para poder emparejar con tolerancia en los bordes,
                // pero solo los del período se reportan como inesperados.
                return ledger.movements(
                                account.code(),
                                start.minus(toleranceDays, ChronoUnit.DAYS),
                                end.plus(toleranceDays, ChronoUnit.DAYS))
                        .collectList()
                        .flatMap(movements -> {
                            BankMatch match = BankMatcher.match(checked, movements, zone, toleranceDays);
                            List<AccountMovement> unexpected = match.unexpectedInLedger().stream()
                                    .filter(movement -> !movement.occurredAt().isBefore(start)
                                            && movement.occurredAt().isBefore(end))
                                    .toList();
                            var result = new BankReconciliation(
                                    match.matched(), match.missingInLedger(), unexpected, account.currency());
                            return repository
                                    .saveRun(
                                            RunKind.BANK,
                                            accountCode,
                                            start,
                                            end,
                                            match.matched(),
                                            checked.size(),
                                            discrepancies(result))
                                    .map(runId -> new SavedBankReconciliation(runId, result));
                        });
            });
        });
    }

    private Mono<Account> bank(String accountCode) {
        return ledger.findAccount(accountCode)
                .switchIfEmpty(Mono.error(() -> new NotFoundException("account " + accountCode)))
                .flatMap(account -> account.type() == AccountType.ASSET
                        ? Mono.just(account)
                        : Mono.error(new InvalidEntryException(
                                "account " + accountCode + " is not an ASSET account, so it cannot be a bank")));
    }

    private static BankLine check(BankLine line, String currency, LocalDate from, LocalDate to) {
        int scale = Currencies.scale(currency);
        if (line.amount().stripTrailingZeros().scale() > scale) {
            throw new InvalidEntryException(currency + " allows " + scale + " decimals (" + line.date() + " "
                    + Objects.requireNonNullElse(line.reference(), "") + ")");
        }
        if (line.date().isBefore(from) || !line.date().isBefore(to)) {
            throw new InvalidEntryException("statement line of " + line.date() + " is outside the period");
        }
        return line.withAmount(line.amount().setScale(scale));
    }

    private static List<NewReconciliationItem> discrepancies(BankReconciliation result) {
        Stream<NewReconciliationItem> missing = result.missingInLedger().stream()
                .map(line -> new NewReconciliationItem(
                        DiscrepancyKind.MISSING,
                        truncate(Objects.requireNonNullElse(
                                line.reference(),
                                line.date() + " " + line.amount().toPlainString())),
                        result.currency(),
                        line.amount(),
                        null));
        Stream<NewReconciliationItem> unexpected = result.unexpectedInLedger().stream()
                .map(movement -> new NewReconciliationItem(
                        DiscrepancyKind.UNEXPECTED,
                        truncate(movement.externalId()),
                        result.currency(),
                        null,
                        movement.amount()));
        return Stream.concat(missing, unexpected).toList();
    }

    private static String truncate(String id) {
        return id.length() <= MAX_ID_LENGTH ? id : id.substring(0, MAX_ID_LENGTH);
    }
}
