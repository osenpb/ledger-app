package com.osen.ledger.infrastructure.web.period;

import com.osen.ledger.domain.Currencies;
import com.osen.ledger.domain.period.TrialBalanceRow;
import java.util.UUID;

public record TrialRowResponse(
        UUID accountId, String code, String name, String type, String currency, String debit, String credit) {

    public static TrialRowResponse from(TrialBalanceRow row) {
        int scale = Currencies.scale(row.currency());
        return new TrialRowResponse(
                row.accountId(),
                row.code(),
                row.name(),
                row.type(),
                row.currency(),
                row.debit().setScale(scale).toPlainString(),
                row.credit().setScale(scale).toPlainString());
    }
}
