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
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.reactive.server.WebTestClient;
import tools.jackson.databind.json.JsonMapper;

@SpringBootTest(properties = "spring.kafka.listener.auto-startup=false")
@Import(Containers.class)
class BankReconciliationIT {

    private static final String URL = "/api/bank-formats/{code}";
    private static final String RECONCILE_URL =
            "/api/bank-reconciliations?accountCode={code}&from=2026-12-01&to=2026-12-31";
    private static final MediaType CSV = new MediaType("text", "csv");

    @Autowired
    LedgerProjection ledger;

    @Autowired
    ApplicationContext context;

    @Test
    void aSavedFormatIsUsedToReadTheStatementAndDeletingItGoesBackToTheDefault() {
        Account bank = account("bank", AccountType.ASSET);
        WebTestClient client = WebTestClient.bindToApplicationContext(context).build();

        client.get()
                .uri(URL, bank.code())
                .exchange()
                .expectStatus()
                .isOk()
                .expectBody()
                .jsonPath("$.saved")
                .isEqualTo(false)
                .jsonPath("$.delimiter")
                .isEqualTo(",");

        client.put()
                .uri(URL, bank.code())
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(
                        """
                        {"delimiter":";","dateColumn":"Fecha","referenceColumn":"Operación","creditColumn":"Abono",
                         "debitColumn":"Cargo","dateFormat":"dd/MM/yyyy","decimalSeparator":",","skipRows":0}
                        """)
                .exchange()
                .expectStatus()
                .isOk()
                .expectBody()
                .jsonPath("$.saved")
                .isEqualTo(true);

        client.post()
                .uri(RECONCILE_URL, bank.code())
                .contentType(CSV)
                .bodyValue("Fecha;Operación;Cargo;Abono\n10/12/2026;Cobro;;1.000,50\n")
                .exchange()
                .expectStatus()
                .isOk()
                .expectBody()
                .jsonPath("$.missingInLedger[0].amount")
                .isEqualTo("1000.50");

        client.put()
                .uri(URL, bank.code())
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(
                        """
                        {"delimiter":",","dateColumn":"date","dateFormat":"yyyy-MM-dd","decimalSeparator":"."}""")
                .exchange()
                .expectStatus()
                .isEqualTo(422);

        client.delete().uri(URL, bank.code()).exchange().expectStatus().isNoContent();
        client.get()
                .uri(URL, bank.code())
                .exchange()
                .expectBody()
                .jsonPath("$.saved")
                .isEqualTo(false);
    }

    @Test
    void aBankStatementIsReconciledAndTheDifferencesAreStoredAsABankRun() {
        String source = "pos-" + UUID.randomUUID();
        Account bank = account("bank", AccountType.ASSET);
        Account income = account("income", AccountType.REVENUE);
        WebTestClient client = WebTestClient.bindToApplicationContext(context).build();

        deposit(source, "a", bank, income, "100.00");
        deposit(source, "b", bank, income, "40.00");

        // El banco muestra el cobro de 100.00 y una comisión de 3.00 que el ledger no tiene; el de 40.00 no aparece.
        String csv = "date,reference,amount\n2026-12-10,TRX-1,100.00\n2026-12-10,COMISION,-3.00\n";
        byte[] body = client.post()
                .uri(RECONCILE_URL, bank.code())
                .contentType(CSV)
                .bodyValue(csv)
                .exchange()
                .expectStatus()
                .isOk()
                .expectBody()
                .jsonPath("$.consistent")
                .isEqualTo(false)
                .jsonPath("$.matched")
                .isEqualTo(1)
                .jsonPath("$.missingInLedger[0].reference")
                .isEqualTo("COMISION")
                .jsonPath("$.missingInLedger[0].amount")
                .isEqualTo("-3.00")
                .jsonPath("$.unexpectedInLedger[0].externalId")
                .isEqualTo("b")
                .jsonPath("$.unexpectedInLedger[0].amount")
                .isEqualTo("40.00")
                .returnResult()
                .getResponseBody();
        String runId =
                JsonMapper.builder().build().readTree(body).required("runId").asString();

        client.get()
                .uri("/api/reconciliations/" + runId)
                .exchange()
                .expectStatus()
                .isOk()
                .expectBody()
                .jsonPath("$.kind")
                .isEqualTo("BANK")
                .jsonPath("$.sourceSystem")
                .isEqualTo(bank.code())
                .jsonPath("$.items.length()")
                .isEqualTo(2);

        client.post()
                .uri(RECONCILE_URL, income.code())
                .contentType(CSV)
                .bodyValue(csv)
                .exchange()
                .expectStatus()
                .isEqualTo(422);
    }

    private Account account(String name, AccountType type) {
        var account = new Account(UUID.randomUUID().toString(), name, type, "PEN");
        ledger.saveAccount(account).block();
        return account;
    }

    private void deposit(String source, String id, Account bank, Account income, String amount) {
        var at = Instant.parse("2026-12-10T12:00:00Z");
        var lines = List.of(
                new LedgerEntry.Line(bank, "DEBIT", new BigDecimal(amount)),
                new LedgerEntry.Line(income, "CREDIT", new BigDecimal(amount)));
        ledger.saveEntry(new LedgerEntry(UUID.randomUUID(), source, id, at, at, null, Map.of(), lines))
                .block();
    }
}
