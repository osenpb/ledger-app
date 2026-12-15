package com.osen.ledger.application;

import com.osen.ledger.domain.TrialBalanceRow;
import java.time.Instant;
import java.util.List;

public record TrialBalance(Instant asOf, List<TrialBalanceRow> rows, List<CurrencyTotal> totals) {}
