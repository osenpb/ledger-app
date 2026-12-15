package com.osen.ledger.application;

import com.osen.ledger.domain.StatementFormat;

public record FormatLookup(StatementFormat format, boolean saved) {}
