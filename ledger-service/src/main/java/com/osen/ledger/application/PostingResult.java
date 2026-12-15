package com.osen.ledger.application;

import com.osen.ledger.domain.JournalEntry;

public record PostingResult(JournalEntry entry, boolean replayed) {}
