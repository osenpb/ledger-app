package com.osen.ledger.infrastructure.persistence.entity;

import com.osen.ledger.domain.journal.Line;
import com.osen.ledger.domain.journal.PostedLine;
import com.osen.ledger.domain.journal.Side;
import java.math.BigDecimal;
import java.util.UUID;
import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Table;

@Table("journal_line")
public record JournalLineEntity(
        @Id Long id, UUID entryId, UUID accountId, Side side, BigDecimal amount, BigDecimal balanceAfter) {

    public PostedLine toDomain() {
        return new PostedLine(new Line(accountId, side, amount), balanceAfter);
    }

    public static JournalLineEntity from(UUID entryId, PostedLine posted) {
        return new JournalLineEntity(
                null,
                entryId,
                posted.line().accountId(),
                posted.line().side(),
                posted.line().amount(),
                posted.balanceAfter());
    }
}
