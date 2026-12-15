package com.osen.ledger.application.model;

import com.osen.ledger.domain.period.TrialBalanceRow;
import java.time.Instant;
import java.util.List;

public record TrialBalance(Instant asOf, List<TrialBalanceRow> rows, List<CurrencyTotal> totals) {}
