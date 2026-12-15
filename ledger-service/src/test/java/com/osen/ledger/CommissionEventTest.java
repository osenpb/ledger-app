package com.osen.ledger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.osen.ledger.application.model.CommissionFact;
import com.osen.ledger.application.model.CommissionFactType;
import com.osen.ledger.application.model.Movement;
import com.osen.ledger.infrastructure.messaging.CommissionEventParser;
import java.math.BigDecimal;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

class CommissionEventTest {

    private final CommissionEventParser parser =
            new CommissionEventParser(JsonMapper.builder().build());
    private final UUID participant = UUID.randomUUID();
    private final String payable = "payable:participant:" + participant + ":PEN";

    @Test
    void anAccrualDebitsExpenseAndCreditsWhatIsOwed() {
        Movement movement = movement("CommissionAccrued", "amount", "50.00");

        assertEquals("expense:commissions:PEN", movement.debit().code());
        assertEquals(payable, movement.credit().code());
        assertEquals(new BigDecimal("50.00"), movement.amount());
    }

    @Test
    void aNegativeReversalSwapsTheSides() {
        Movement movement = movement("CommissionReversed", "amount", "-50.00");

        assertEquals(payable, movement.debit().code());
        assertEquals("expense:commissions:PEN", movement.credit().code());
        assertEquals(new BigDecimal("50.00"), movement.amount());
    }

    @Test
    void aPaidSettlementMovesWhatIsOwedToTheBank() {
        Movement movement = movement("SettlementPaid", "total", "80.00");

        assertEquals(payable, movement.debit().code());
        assertEquals("bank:settlements:PEN", movement.credit().code());
    }

    @Test
    void theOperationIdIsTheAggregateIdAndNotTheMessageId() {
        UUID aggregate = UUID.randomUUID();
        UUID message = UUID.randomUUID();
        CommissionFact fact = parser.parse(
                        """
                        {"eventId":"%s","eventType":"CommissionAccrued","schemaVersion":1,
                         "aggregateType":"Commission","aggregateId":"%s",
                         "payload":{"occurredAt":"2026-12-02T12:00:00Z","participantId":"%s",
                                    "amount":{"amount":"5.00","currency":"PEN"}}}
                        """
                                .formatted(message, aggregate, participant))
                .orElseThrow();

        assertEquals(aggregate, fact.operationId());
        assertEquals(message, fact.messageId());
    }

    @Test
    void zeroAmountsAndEventsWithoutMoneyMovementProduceNothing() {
        CommissionFact zero =
                parser.parse(message("CommissionAccrued", "amount", "0.00")).orElseThrow();

        assertEquals(CommissionFactType.ACCRUED, zero.type());
        assertTrue(zero.toMovement().isEmpty());
        assertTrue(parser.parse(message("SettlementApproved", "total", "80.00")).isEmpty());
    }

    private String message(String type, String field, String amount) {
        return """
                {"eventId":"%s","eventType":"%s","schemaVersion":1,
                 "aggregateType":"Commission","aggregateId":"%s",
                 "payload":{"occurredAt":"2026-12-02T12:00:00Z","participantId":"%s",
                            "%s":{"amount":"%s","currency":"PEN"}}}
                """
                .formatted(UUID.randomUUID(), type, UUID.randomUUID(), participant, field, amount);
    }

    private Movement movement(String type, String field, String amount) {
        return parser.parse(message(type, field, amount))
                .orElseThrow()
                .toMovement()
                .orElseThrow();
    }
}
