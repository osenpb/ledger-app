package com.osen.reconciliation.application.model;

import com.osen.reconciliation.domain.bank.StatementFormat;

public record FormatLookup(StatementFormat format, boolean saved) {}
