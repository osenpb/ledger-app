package com.osen.reporting;

import com.osen.reporting.application.port.LedgerProjection;
import com.osen.reporting.domain.account.Account;
import com.osen.reporting.domain.account.AccountType;
import com.osen.reporting.domain.entry.PostedEntry;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.reactive.server.WebTestClient;

/** Each test uses its own currency, so the statements of one never include the entries of another. */
@SpringBootTest(properties = "spring.kafka.listener.auto-startup=false")
@Import(Containers.class)
class ReportingIT {

    private static final Instant DAY_1 = Instant.parse("2026-12-01T12:00:00Z");
    private static final Instant DAY_2 = Instant.parse("2026-12-02T12:00:00Z");
    private static final Instant DAY_3 = Instant.parse("2026-12-03T12:00:00Z");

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
    void theBalanceSheetFollowsTheDateAndAlwaysBalances() {
        Account cash = account("cash", AccountType.ASSET, "USD");
        Account capital = account("capital", AccountType.EQUITY, "USD");
        Account sales = account("sales", AccountType.REVENUE, "USD");
        Account rent = account("rent", AccountType.EXPENSE, "USD");
        post(DAY_1, line(cash, "DEBIT", "1000"), line(capital, "CREDIT", "1000"));
        post(DAY_2, line(cash, "DEBIT", "500"), line(sales, "CREDIT", "500"));
        post(DAY_3, line(rent, "DEBIT", "120"), line(cash, "CREDIT", "120"));

        client.get()
                .uri("/api/reports/balance-sheet?asOf=2026-12-02T23:59:59Z")
                .exchange()
                .expectStatus()
                .isOk()
                .expectBody()
                .jsonPath("$.currencies[?(@.currency=='USD')].totalAssets")
                .isEqualTo("1500.00")
                .jsonPath("$.currencies[?(@.currency=='USD')].currentEarnings")
                .isEqualTo("500.00")
                .jsonPath("$.currencies[?(@.currency=='USD')].balanced")
                .isEqualTo(true);

        client.get()
                .uri("/api/reports/balance-sheet?asOf=2026-12-31T00:00:00Z")
                .exchange()
                .expectBody()
                .jsonPath("$.currencies[?(@.currency=='USD')].totalAssets")
                .isEqualTo("1380.00")
                .jsonPath("$.currencies[?(@.currency=='USD')].currentEarnings")
                .isEqualTo("380.00")
                .jsonPath("$.currencies[?(@.currency=='USD')].balanced")
                .isEqualTo(true);
    }

    @Test
    void theIncomeStatementCoversOnlyTheRequestedRange() {
        Account cash = account("cash", AccountType.ASSET, "GBP");
        Account sales = account("sales", AccountType.REVENUE, "GBP");
        Account rent = account("rent", AccountType.EXPENSE, "GBP");
        post(DAY_1, line(cash, "DEBIT", "900"), line(sales, "CREDIT", "900"));
        post(DAY_2, line(cash, "DEBIT", "500"), line(sales, "CREDIT", "500"));
        post(DAY_3, line(rent, "DEBIT", "120"), line(cash, "CREDIT", "120"));

        client.get()
                .uri("/api/reports/income-statement?from=2026-12-02T00:00:00Z&to=2026-12-04T00:00:00Z")
                .exchange()
                .expectStatus()
                .isOk()
                .expectBody()
                .jsonPath("$.currencies[?(@.currency=='GBP')].totalRevenue")
                .isEqualTo("500.00")
                .jsonPath("$.currencies[?(@.currency=='GBP')].totalExpenses")
                .isEqualTo("120.00")
                .jsonPath("$.currencies[?(@.currency=='GBP')].netIncome")
                .isEqualTo("380.00");
    }

    @Test
    void anEntryDeliveredTwiceCountsOnce() {
        Account cash = account("cash", AccountType.ASSET, "CHF");
        Account capital = account("capital", AccountType.EQUITY, "CHF");
        PostedEntry entry = entry(DAY_1, line(cash, "DEBIT", "70"), line(capital, "CREDIT", "70"));
        ledger.saveEntry(entry).block();
        ledger.saveEntry(entry).block();

        client.get()
                .uri("/api/reports/balance-sheet?asOf=2026-12-31T00:00:00Z")
                .exchange()
                .expectBody()
                .jsonPath("$.currencies[?(@.currency=='CHF')].totalAssets")
                .isEqualTo("70.00");
    }

    @Test
    void aRangeThatEndsBeforeItStartsIsRejected() {
        client.get()
                .uri("/api/reports/income-statement?from=2026-12-05T00:00:00Z&to=2026-12-01T00:00:00Z")
                .exchange()
                .expectStatus()
                .isEqualTo(422);
    }

    private void post(Instant occurredAt, PostedEntry.Line... lines) {
        ledger.saveEntry(entry(occurredAt, lines)).block();
    }

    private static PostedEntry entry(Instant occurredAt, PostedEntry.Line... lines) {
        return new PostedEntry(UUID.randomUUID(), occurredAt, occurredAt.plusSeconds(1), List.of(lines));
    }

    private static PostedEntry.Line line(Account account, String side, String amount) {
        return new PostedEntry.Line(account, side, new BigDecimal(amount));
    }

    private static Account account(String code, AccountType type, String currency) {
        return new Account(code + ":" + currency, code, type, currency);
    }
}
