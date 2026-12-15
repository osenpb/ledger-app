package com.osen.ledger.infrastructure.web.account;

import com.osen.ledger.domain.BalanceMismatch;
import java.util.List;

public record IntegrityResponse(boolean consistent, List<BalanceMismatch> mismatches) {}
