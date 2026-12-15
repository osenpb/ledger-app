package com.osen.ledger.application.model;

import com.osen.ledger.domain.account.AccountType;
import com.osen.ledger.domain.account.NewAccount;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

/**
 * {@code operationId} es el id del registro en el motor de comisiones (comisión o liquidación): el mismo que ese sistema
 * lista y usa para conciliar. {@code messageId} es solo el id del mensaje en el outbox y queda como metadato.
 */
public record CommissionFact(
        UUID operationId,
        UUID messageId,
        CommissionFactType type,
        UUID participantId,
        BigDecimal amount,
        String currency,
        Instant occurredAt) {

    public Optional<Movement> toMovement() {
        if (amount.signum() == 0) {
            return Optional.empty();
        }
        NewAccount payable = new NewAccount(
                "payable:participant:" + participantId + ":" + currency,
                "Commissions payable to participant",
                AccountType.LIABILITY,
                currency,
                true);
        Movement movement =
                switch (type) {
                    case ACCRUED, REVERSED -> new Movement(
                            new NewAccount(
                                    "expense:commissions:" + currency,
                                    "Commission expense",
                                    AccountType.EXPENSE,
                                    currency,
                                    true),
                            payable,
                            amount);
                    case SETTLEMENT_PAID -> new Movement(
                            payable,
                            new NewAccount(
                                    "bank:settlements:" + currency,
                                    "Settlement bank account",
                                    AccountType.ASSET,
                                    currency,
                                    true),
                            amount);
                };
        return Optional.of(
                amount.signum() > 0 ? movement : new Movement(movement.credit(), movement.debit(), amount.negate()));
    }
}
