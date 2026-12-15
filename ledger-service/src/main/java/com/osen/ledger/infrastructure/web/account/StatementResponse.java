package com.osen.ledger.infrastructure.web.account;

import java.util.List;

public record StatementResponse(List<StatementLineResponse> items, Long nextAfter) {}
