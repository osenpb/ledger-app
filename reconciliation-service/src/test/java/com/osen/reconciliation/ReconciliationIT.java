package com.osen.reconciliation;

import com.osen.reconciliation.application.port.LedgerProjection;
import com.osen.reconciliation.domain.ledger.Account;
import com.osen.reconciliation.domain.ledger.AccountType;
import com.osen.reconciliation.domain.ledger.LedgerEntry;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.reactive.server.WebTestClient;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@SpringBootTest(properties = "spring.kafka.listener.auto-startup=false")
@Import(Containers.class)
class ReconciliationIT {

    private static final Instant AT = Instant.parse("2026-12-10T12:00:00Z");
    private static final Account BANK = new Account("bank:it", "Bank", AccountType.ASSET, "PEN");
    private static final Account INCOME = new Account("income:it", "Income", AccountType.REVENUE, "PEN");

    @Autowired
    LedgerProjection ledger;

    @Autowired
    ApplicationContext context;

    private WebTestClient client;

    @BeforeEach
    void bindClient() {
        client = WebTestClient.bindToApplicationContext(context).build();
    }

    @Test
    void reportsWhatIsMissingUnexpectedAndDifferent() {
        String source = source();
        entry(source, "a", "10.00", null, Map.of());
        entry(source, "b", "20.00", null, Map.of());
        entry(source, "c", "30.00", null, Map.of());

        // El origen dice: a coincide, b por otro monto, d nunca llegó; c no la menciona.
        reconcile(source, null, item("a", "10.00") + "," + item("b", "25.00") + "," + item("d", "5.00"))
                .jsonPath("$.consistent")
                .isEqualTo(false)
                .jsonPath("$.matched")
                .isEqualTo(1)
                .jsonPath("$.missingInLedger[0].externalId")
                .isEqualTo("d")
                .jsonPath("$.unexpectedInLedger[0].externalId")
                .isEqualTo("c")
                .jsonPath("$.amountMismatches[0].externalId")
                .isEqualTo("b")
                .jsonPath("$.amountMismatches[0].ledgerAmount")
                .isEqualTo("20.00");
    }

    @Test
    void aReversalPlusAnAdjustmentMakesTheOperationMatchAgain() {
        String source = source();
        UUID original = entry(source, "op-1", "40.00", null, Map.of());
        String op = item("op-1", "50.00");

        reconcile(source, null, op)
                .jsonPath("$.amountMismatches[0].ledgerAmount")
                .isEqualTo("40.00");

        entry(source, "reversal:op-1", "40.00", original, Map.of());
        reconcile(source, null, op).jsonPath("$.missingInLedger[0].externalId").isEqualTo("op-1");

        entry(source, "op-1-fix", "50.00", null, Map.of("adjusts", "op-1"));
        reconcile(source, null, op).jsonPath("$.consistent").isEqualTo(true);
    }

    @Test
    void canBeLimitedToOneEventType() {
        String source = source();
        entry(source, "s-1", "10.00", null, Map.of("eventType", "Sale"));
        entry(source, "r-1", "4.00", null, Map.of("eventType", "Refund"));
        String items = item("s-1", "10.00");

        reconcile(source, "Sale", items).jsonPath("$.consistent").isEqualTo(true);
        reconcile(source, null, items)
                .jsonPath("$.unexpectedInLedger[0].externalId")
                .isEqualTo("r-1");
    }

    @Test
    void aRunIsSavedZeroItemsAreIgnoredAndDifferencesAreResolvedWithANote() {
        byte[] body = reconcile(source(), null, item("z", "0.00") + "," + item("m", "9.00"))
                .jsonPath("$.missingInLedger.length()")
                .isEqualTo(1)
                .returnResult()
                .getResponseBody();
        String runId = json(body).required("runId").asString();

        byte[] run = get("/api/reconciliations/" + runId)
                .jsonPath("$.items[0].kind")
                .isEqualTo("MISSING")
                .jsonPath("$.items[0].status")
                .isEqualTo("OPEN")
                .returnResult()
                .getResponseBody();
        String itemId = json(run).required("items").get(0).required("id").asString();

        resolve(itemId, """
                {"status":"RESOLVED"}""")
                .expectStatus()
                .isEqualTo(422);
        resolve(itemId, """
                        {"status":"RESOLVED","note":"el origen lo reenvió"}""")
                .expectStatus()
                .isOk()
                .expectBody()
                .jsonPath("$.status")
                .isEqualTo("RESOLVED");
        get("/api/reconciliations")
                .jsonPath("$[?(@.id == '" + runId + "')].resolved")
                .isEqualTo(1);
    }

    private static String source() {
        return "core-" + UUID.randomUUID().toString().substring(0, 8);
    }

    private static String item(String id, String amount) {
        return """
                {"externalId":"%s","currency":"PEN","amount":"%s"}""".formatted(id, amount);
    }

    private UUID entry(String source, String id, String amount, UUID reverses, Map<String, String> metadata) {
        UUID entryId = UUID.randomUUID();
        var lines = List.of(
                new LedgerEntry.Line(BANK, reverses == null ? "DEBIT" : "CREDIT", new BigDecimal(amount)),
                new LedgerEntry.Line(INCOME, reverses == null ? "CREDIT" : "DEBIT", new BigDecimal(amount)));
        ledger.saveEntry(new LedgerEntry(entryId, source, id, AT, AT, reverses, metadata, lines))
                .block();
        return entryId;
    }

    private WebTestClient.BodyContentSpec reconcile(String source, String eventType, String items) {
        String type = eventType == null ? "" : "\"eventType\":\"" + eventType + "\",";
        return client.post()
                .uri("/api/reconciliations")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(
                        """
                        {"sourceSystem":"%s",%s"from":"2026-12-01T00:00:00Z","to":"2026-12-31T00:00:00Z","items":[%s]}
                        """
                                .formatted(source, type, items))
                .exchange()
                .expectStatus()
                .isOk()
                .expectBody();
    }

    private WebTestClient.BodyContentSpec get(String uri) {
        return client.get().uri(uri).exchange().expectStatus().isOk().expectBody();
    }

    private WebTestClient.ResponseSpec resolve(String itemId, String body) {
        return client.patch()
                .uri("/api/reconciliations/items/" + itemId)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(body)
                .exchange();
    }

    private static JsonNode json(byte[] body) {
        return JsonMapper.builder().build().readTree(body);
    }
}
