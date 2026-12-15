package com.osen.ledger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.osen.ledger.application.AccountService;
import com.osen.ledger.application.PostingResult;
import com.osen.ledger.application.PostingService;
import com.osen.ledger.application.ReversalCommand;
import com.osen.ledger.domain.Account;
import com.osen.ledger.domain.AccountType;
import com.osen.ledger.domain.BalanceMismatch;
import com.osen.ledger.domain.ConflictException;
import com.osen.ledger.domain.InvalidEntryException;
import com.osen.ledger.domain.Line;
import com.osen.ledger.domain.NewAccount;
import com.osen.ledger.domain.NewEntry;
import com.osen.ledger.domain.Side;
import com.osen.ledger.infrastructure.web.entry.EntryBroadcaster;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.BiFunction;
import java.util.function.IntFunction;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.test.web.reactive.server.WebTestClient;
import org.springframework.transaction.reactive.TransactionalOperator;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.core.publisher.Signal;
import reactor.core.scheduler.Schedulers;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@SpringBootTest
@Import(Containers.class)
class LedgerIT {

    private static final Instant NOW = Instant.parse("2026-12-02T12:00:00Z");

    @Autowired
    AccountService accounts;

    @Autowired
    PostingService postings;

    @Autowired
    DatabaseClient db;

    @Autowired
    TransactionalOperator tx;

    @Autowired
    ApplicationContext context;

    @Autowired
    EntryBroadcaster broadcaster;

    private WebTestClient client;

    @BeforeEach
    void bindClient() {
        client = WebTestClient.bindToApplicationContext(context).build();
    }

    @Test
    void oppositeConcurrentMovementsDoNotDeadlockAndBalancesStayConsistent() {
        Account first = account(AccountType.ASSET, true);
        Account second = account(AccountType.ASSET, true);

        var results = concurrently(
                60,
                i -> i % 2 == 0
                        ? postings.post(transfer(first, second, "3.00"))
                        : postings.post(transfer(second, first, "1.00")));

        assertEquals(60, results.stream().filter(Signal::isOnNext).count());
        assertEquals(new BigDecimal("60.00"), balance(first));
        assertEquals(new BigDecimal("-60.00"), balance(second));
        assertTrue(mismatches().isEmpty());
    }

    @Test
    void theSameRequestSentConcurrentlyIsPostedOnce() {
        Account cash = account(AccountType.ASSET);
        Account equity = account(AccountType.EQUITY);
        NewEntry request = transfer(cash, equity, "100.00");

        var results = concurrently(20, i -> postings.post(request));

        assertEquals(20, results.stream().filter(Signal::isOnNext).count());
        assertEquals(
                1, results.stream().filter(signal -> !signal.get().replayed()).count());
        assertEquals(
                1,
                results.stream()
                        .map(signal -> signal.get().entry().id())
                        .distinct()
                        .count());
        assertEquals(new BigDecimal("100.00"), balance(cash));
    }

    @Test
    void concurrentWithdrawalsNeverOverdraw() {
        Account cash = account(AccountType.ASSET);
        Account equity = account(AccountType.EQUITY);
        Account expense = account(AccountType.EXPENSE);
        post(transfer(cash, equity, "100.00"));

        var results = concurrently(25, i -> postings.post(transfer(expense, cash, "10.00")));

        assertEquals(10, results.stream().filter(Signal::isOnNext).count());
        assertEquals(new BigDecimal("0.00"), balance(cash));
        assertTrue(mismatches().isEmpty());
    }

    @Test
    void anEntryIsReversedOnlyOnce() {
        Account cash = account(AccountType.ASSET);
        Account equity = account(AccountType.EQUITY);
        UUID original = post(transfer(cash, equity, "40.00")).entry().id();

        var results =
                concurrently(10, i -> postings.reverse(original, new ReversalCommand("TEST", unique(), "undo", NOW)));

        assertEquals(1, results.stream().filter(Signal::isOnNext).count());
        assertEquals(new BigDecimal("0.00"), balance(cash));
    }

    @Test
    void theDatabaseRejectsEditsAndUnbalancedLines() {
        Account cash = account(AccountType.ASSET);
        Account equity = account(AccountType.EQUITY);
        UUID entry = post(transfer(cash, equity, "5.00")).entry().id();

        var update = db.sql("UPDATE journal_line SET amount = 6 WHERE entry_id = :id")
                .bind("id", entry)
                .fetch()
                .rowsUpdated();
        var unbalanced = db.sql(
                        """
                        INSERT INTO journal_line (entry_id, account_id, side, amount, balance_after)
                        VALUES (:entry, :account, 'DEBIT', 1, 6)
                        """)
                .bind("entry", entry)
                .bind("account", cash.id())
                .fetch()
                .rowsUpdated()
                .as(tx::transactional);

        assertThrows(Exception.class, () -> update.block());
        assertThrows(Exception.class, () -> unbalanced.block());
    }

    @Test
    void integrityReportsATamperedBalance() {
        Account cash = account(AccountType.ASSET);
        Account equity = account(AccountType.EQUITY);
        post(transfer(cash, equity, "8.00"));

        setBalance(cash, "9.00");
        List<BalanceMismatch> mismatches = mismatches();
        setBalance(cash, "8.00");

        assertEquals(
                List.of(new BalanceMismatch(cash.id(), new BigDecimal("9.00"), new BigDecimal("8.00"))), mismatches);
    }

    @Test
    void listingAccountsReturnsThemWithTheirBalances() {
        Account created = account(AccountType.ASSET);

        get("/api/accounts")
                .jsonPath("$[?(@.id == '" + created.id() + "')].balance")
                .isEqualTo("0.00");
    }

    @Test
    void anEventIsBookedThroughItsRuleANegativeAmountFlipsTheSidesAndARepeatIsNotDuplicated() {
        String source = "core-" + unique();
        Account bank = account(AccountType.ASSET, true);
        Account income = account(AccountType.REVENUE);
        rule(source, "PaymentReceived", bank, income);

        sendEvent(source, "p1", "PaymentReceived", "100.00", 201);
        sendEvent(source, "p1", "PaymentReceived", "100.00", 200);
        sendEvent(source, "p1", "PaymentReceived", "90.00", 409);
        sendEvent(source, "p2", "PaymentReceived", "-30.00", 201);
        sendEvent(source, "p3", "Unknown", "10.00", 422);

        assertEquals(new BigDecimal("70.00"), balance(bank));
        assertEquals(new BigDecimal("70.00"), balance(income));
    }

    @Test
    void reconciliationReportsWhatIsMissingUnexpectedAndDifferent() {
        String source = "core-" + unique();
        Account bank = account(AccountType.ASSET, true);
        Account income = account(AccountType.REVENUE);
        rule(source, "Pay", bank, income);
        sendEvent(source, "a", "Pay", "10.00", 201);
        sendEvent(source, "b", "Pay", "20.00", 201);
        sendEvent(source, "c", "Pay", "30.00", 201);

        // El core dice: a coincide, b por otro monto, d nunca llegó; c no la menciona.
        reconcile(
                        source,
                        """
                        {"externalId":"a","currency":"PEN","amount":"10.00"},
                        {"externalId":"b","currency":"PEN","amount":"25.00"},
                        {"externalId":"d","currency":"PEN","amount":"5.00"}""")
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
    void aNewEntryIsPushedOverSseAndTheFeedListsIt() throws Exception {
        Account cash = account(AccountType.ASSET);
        Account equity = account(AccountType.EQUITY);
        NewEntry request = transfer(cash, equity, "12.00");

        var received = CompletableFuture.supplyAsync(() -> client.get()
                .uri("/api/entries/stream")
                .accept(MediaType.TEXT_EVENT_STREAM)
                .exchange()
                .returnResult(String.class)
                .getResponseBody()
                .filter(data -> data.contains(request.externalId()))
                .next()
                .block(Duration.ofSeconds(10)));
        while (broadcaster.subscribers() == 0) {
            Thread.sleep(50);
        }

        post(request);
        post(request); // el reenvío no se anuncia

        assertTrue(received.get(15, TimeUnit.SECONDS).contains(request.externalId()));

        get("/api/entries?limit=20")
                .jsonPath("$[?(@.externalId == '" + request.externalId() + "')].amount")
                .isEqualTo("12.00");
    }

    @Test
    void aMismatchIsCorrectedWithAReversalPlusAnAdjustmentAndTheOperationMatchesAgain() {
        String source = "core-" + unique();
        Account bank = account(AccountType.ASSET, true);
        Account income = account(AccountType.REVENUE);
        rule(source, "Pay", bank, income);
        String entryId = field(sendEvent(source, "op-1", "Pay", "40.00", 201), "id");
        String op = """
                {"externalId":"op-1","currency":"PEN","amount":"50.00"}""";

        reconcile(source, op).jsonPath("$.amountMismatches[0].ledgerAmount").isEqualTo("40.00");

        // Reversa sin indicar sistema ni id: hereda los del original y resta de la operación.
        postJson(
                        "/api/entries/" + entryId + "/reversals",
                        """
                        {"description":"error de monto","occurredAt":"2026-12-10T13:00:00Z"}""")
                .expectStatus()
                .isCreated()
                .expectBody()
                .jsonPath("$.sourceSystem")
                .isEqualTo(source);
        reconcile(source, op).jsonPath("$.missingInLedger[0].externalId").isEqualTo("op-1");

        // El ajuste cuenta para la operación que corrige.
        postJson(
                        "/api/entries",
                        """
                        {"sourceSystem":"%s","externalId":"op-1-fix","description":"ajuste",
                         "occurredAt":"2026-12-10T13:05:00Z","metadata":{"adjusts":"op-1"},
                         "lines":[{"accountId":"%s","side":"DEBIT","amount":"50.00"},
                                  {"accountId":"%s","side":"CREDIT","amount":"50.00"}]}
                        """
                                .formatted(source, bank.id(), income.id()))
                .expectStatus()
                .isCreated();
        reconcile(source, op)
                .jsonPath("$.consistent")
                .isEqualTo(true)
                .jsonPath("$.matched")
                .isEqualTo(1);
    }

    @Test
    void aReconciliationIsSavedZeroCoreItemsAreIgnoredAndDifferencesAreResolvedWithANote() {
        String source = "core-" + unique();

        byte[] body = reconcile(
                        source,
                        """
                        {"externalId":"z","currency":"PEN","amount":"0.00"},
                        {"externalId":"m","currency":"PEN","amount":"9.00"}""")
                .jsonPath("$.missingInLedger.length()")
                .isEqualTo(1)
                .returnResult()
                .getResponseBody();
        String runId = field(body, "runId");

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
                .isEqualTo("RESOLVED")
                .jsonPath("$.note")
                .isEqualTo("el origen lo reenvió");
        get("/api/reconciliations")
                .jsonPath("$[?(@.id == '" + runId + "')].resolved")
                .isEqualTo(1);
    }

    @Test
    void eachCurrencyEnforcesItsOwnDecimals() {
        Account yenBank = account("JPY", AccountType.ASSET, true);
        Account yenIncome = account("JPY", AccountType.REVENUE, false);
        Account btcBank = account("BTC", AccountType.ASSET, true);
        Account btcIncome = account("BTC", AccountType.REVENUE, false);

        post(transfer(yenBank, yenIncome, "100"));
        assertEquals("100", balance(yenBank).toPlainString());
        assertThrows(InvalidEntryException.class, () -> post(transfer(yenBank, yenIncome, "100.5")));

        post(transfer(btcBank, btcIncome, "0.00000001"));
        assertEquals("0.00000001", balance(btcBank).toPlainString());
        assertThrows(InvalidEntryException.class, () -> post(transfer(btcBank, btcIncome, "0.000000001")));

        Account pen = account(AccountType.ASSET, true);
        Account penIncome = account(AccountType.REVENUE);
        assertThrows(InvalidEntryException.class, () -> post(transfer(pen, penIncome, "1.234")));
    }

    @Test
    void aClosedPeriodRejectsOlderEntriesButStillReplaysTheExistingOnes() {
        Account bank = account(AccountType.ASSET, true);
        Account income = account(AccountType.REVENUE);
        Instant old = Instant.parse("1999-06-01T00:00:00Z");
        NewEntry oldRequest = transfer(bank, income, "10.00", "old-" + unique()).withOccurredAt(old);
        post(oldRequest);

        close("""
                {"through":"2000-01-01T00:00:00Z","note":"cierre de prueba"}""", 201);
        close("""
                {"through":"1999-12-31T00:00:00Z"}""", 409);
        close("""
                {"through":"2999-01-01T00:00:00Z"}""", 422);

        NewEntry late = transfer(bank, income, "5.00", "late-" + unique()).withOccurredAt(old);
        assertThrows(ConflictException.class, () -> post(late));
        assertTrue(post(oldRequest).replayed());
        post(transfer(bank, income, "5.00"));
    }

    @Test
    void theTrialBalanceHasEqualDebitsAndCreditsPerCurrency() {
        Account bank = account(AccountType.ASSET, true);
        Account income = account(AccountType.REVENUE);
        post(transfer(bank, income, "12.50"));

        get("/api/trial-balance")
                .jsonPath("$.rows[?(@.code == '" + bank.code() + "')].debit")
                .isEqualTo("12.50")
                .jsonPath("$.rows[?(@.code == '" + income.code() + "')].credit")
                .isEqualTo("12.50")
                .jsonPath("$.totals[?(@.currency == 'PEN')].balanced")
                .isEqualTo(true);
    }

    @Test
    void reconciliationCanBeLimitedToOneEventType() {
        String source = "core-" + unique();
        Account bank = account(AccountType.ASSET, true);
        Account income = account(AccountType.REVENUE);
        rule(source, "Sale", bank, income);
        rule(source, "Refund", bank, income);
        sendEvent(source, "s-1", "Sale", "10.00", 201);
        sendEvent(source, "r-1", "Refund", "4.00", 201);
        String items = """
                {"externalId":"s-1","currency":"PEN","amount":"10.00"}""";

        postJson(
                        "/api/reconciliations",
                        """
                        {"sourceSystem":"%s","eventType":"Sale","from":"2026-12-01T00:00:00Z",
                         "to":"2026-12-31T00:00:00Z","items":[%s]}
                        """
                                .formatted(source, items))
                .expectStatus()
                .isOk()
                .expectBody()
                .jsonPath("$.consistent")
                .isEqualTo(true);
        reconcile(source, items).jsonPath("$.unexpectedInLedger[0].externalId").isEqualTo("r-1");
    }

    @Test
    void httpContractAnswers201200409And422() {
        Account cash = account(AccountType.ASSET);
        Account equity = account(AccountType.EQUITY);
        String externalId = unique();
        BiFunction<String, String, WebTestClient.ResponseSpec> send = (debit, credit) -> postJson(
                "/api/entries",
                """
                {"sourceSystem":"HTTP","externalId":"%s","description":"seed",
                 "occurredAt":"2026-12-02T12:00:00Z",
                 "lines":[{"accountId":"%s","side":"DEBIT","amount":"%s"},
                          {"accountId":"%s","side":"CREDIT","amount":"%s"}]}
                """
                        .formatted(externalId, cash.id(), debit, equity.id(), credit));

        send.apply("10.00", "9.00").expectStatus().isEqualTo(422);
        send.apply("10", "10.0")
                .expectStatus()
                .isCreated()
                .expectBody()
                .jsonPath("$.lines[0].amount")
                .isEqualTo("10.00");
        send.apply("10.00", "10.00").expectStatus().isOk();
        send.apply("11.00", "11.00").expectStatus().isEqualTo(409);

        get("/api/accounts/" + cash.id() + "/lines")
                .jsonPath("$.items.length()")
                .isEqualTo(1);
    }

    private static String unique() {
        return UUID.randomUUID().toString();
    }

    private Account account(AccountType type) {
        return account(type, false);
    }

    private Account account(AccountType type, boolean allowsNegative) {
        return account("PEN", type, allowsNegative);
    }

    private Account account(String currency, AccountType type, boolean allowsNegative) {
        return accounts.create(new NewAccount(unique(), "test", type, currency, allowsNegative))
                .block();
    }

    private static NewEntry transfer(Account debit, Account credit, String amount) {
        return transfer(debit, credit, amount, unique());
    }

    private static NewEntry transfer(Account debit, Account credit, String amount, String externalId) {
        return new NewEntry(
                "TEST",
                externalId,
                "movement",
                NOW,
                List.of(
                        new Line(debit.id(), Side.DEBIT, new BigDecimal(amount)),
                        new Line(credit.id(), Side.CREDIT, new BigDecimal(amount))),
                Map.of());
    }

    private PostingResult post(NewEntry request) {
        return postings.post(request).block();
    }

    private static List<Signal<PostingResult>> concurrently(int times, IntFunction<Mono<PostingResult>> block) {
        return Flux.range(0, times)
                .flatMap(
                        i -> Mono.defer(() -> block.apply(i))
                                .subscribeOn(Schedulers.parallel())
                                .materialize(),
                        times)
                .collectList()
                .block();
    }

    private BigDecimal balance(Account account) {
        return accounts.get(account.id()).block().balance();
    }

    private List<BalanceMismatch> mismatches() {
        return accounts.mismatches().collectList().block();
    }

    private void setBalance(Account account, String value) {
        db.sql("UPDATE account SET balance = :value WHERE id = :id")
                .bind("value", new BigDecimal(value))
                .bind("id", account.id())
                .fetch()
                .rowsUpdated()
                .block();
    }

    private WebTestClient.BodyContentSpec get(String uri) {
        return client.get().uri(uri).exchange().expectStatus().isOk().expectBody();
    }

    private WebTestClient.ResponseSpec postJson(String uri, String body) {
        return client.post()
                .uri(uri)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(body)
                .exchange();
    }

    private void rule(String source, String eventType, Account debit, Account credit) {
        client.put()
                .uri("/api/posting-rules")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(
                        """
                        {"sourceSystem":"%s","eventType":"%s","debitAccount":"%s","creditAccount":"%s"}
                        """
                                .formatted(source, eventType, debit.code(), credit.code()))
                .exchange()
                .expectStatus()
                .isOk();
    }

    private byte[] sendEvent(String source, String id, String type, String amount, int expected) {
        return postJson(
                        "/api/events",
                        """
                        {"sourceSystem":"%s","eventId":"%s","eventType":"%s","occurredAt":"2026-12-10T12:00:00Z",
                         "amount":"%s","currency":"PEN","attributes":{}}
                        """
                                .formatted(source, id, type, amount))
                .expectStatus()
                .isEqualTo(expected)
                .expectBody()
                .returnResult()
                .getResponseBody();
    }

    private WebTestClient.BodyContentSpec reconcile(String source, String items) {
        return postJson(
                        "/api/reconciliations",
                        """
                        {"sourceSystem":"%s","from":"2026-12-01T00:00:00Z","to":"2026-12-31T00:00:00Z","items":[%s]}
                        """
                                .formatted(source, items))
                .expectStatus()
                .isOk()
                .expectBody();
    }

    private WebTestClient.ResponseSpec resolve(String itemId, String body) {
        return client.patch()
                .uri("/api/reconciliations/items/" + itemId)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(body)
                .exchange();
    }

    private void close(String body, int expected) {
        postJson("/api/periods/close", body).expectStatus().isEqualTo(expected);
    }

    private static JsonNode json(byte[] body) {
        return JsonMapper.builder().build().readTree(body);
    }

    private static String field(byte[] body, String name) {
        return json(body).required(name).asString();
    }
}
