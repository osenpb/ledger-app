package com.osen.ledger.application.model;

import com.osen.ledger.domain.journal.JournalEntry;

public record PostingResult(JournalEntry entry, boolean replayed) {}
