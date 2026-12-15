package com.osen.reconciliation.application;

import com.osen.reconciliation.domain.StatementFormat;

public record FormatLookup(StatementFormat format, boolean saved) {}
