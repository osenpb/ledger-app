package com.osen.ledger.infrastructure.web.account;

import com.osen.ledger.domain.period.BalanceMismatch;
import java.util.List;

public record IntegrityResponse(boolean consistent, List<BalanceMismatch> mismatches) {}
