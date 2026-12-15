package com.osen.reconciliation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.osen.reconciliation.domain.bank.BankLine;
import com.osen.reconciliation.domain.bank.BankMatch;
import com.osen.reconciliation.domain.bank.BankMatcher;
import com.osen.reconciliation.domain.bank.StatementFormat;
import com.osen.reconciliation.domain.exception.InvalidEntryException;
import com.osen.reconciliation.domain.ledger.AccountMovement;
import com.osen.reconciliation.infrastructure.web.reconciliation.CsvStatementParser;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class BankStatementTest {

    private static final ZoneId UTC = ZoneOffset.UTC;

    @Test
    void matchesByExactAmountAndDateAndReportsTheRest() {
        BankMatch result = BankMatcher.match(
                List.of(line("2026-12-01", "100.00"), line("2026-12-02", "-5.00"), line("2026-12-03", "7.00")),
                List.of(movement("2026-12-01T10:00:00Z", "100.00"), movement("2026-12-04T10:00:00Z", "9.00")),
                UTC,
                0);

        assertEquals(1, result.matched());
        assertEquals(
                List.of(new BigDecimal("-5.00"), new BigDecimal("7.00")),
                result.missingInLedger().stream().map(BankLine::amount).toList());
        assertEquals(
                List.of(new BigDecimal("9.00")),
                result.unexpectedInLedger().stream()
                        .map(AccountMovement::amount)
                        .toList());
    }

    @Test
    void identicalStatementLinesMatchDistinctMovements() {
        List<BankLine> lines = List.of(line("2026-12-01", "20.00"), line("2026-12-01", "20.00"));
        BankMatch one = BankMatcher.match(lines, List.of(movement("2026-12-01T10:00:00Z", "20.00")), UTC, 0);
        assertEquals(1, one.matched());
        assertEquals(1, one.missingInLedger().size());

        BankMatch two = BankMatcher.match(
                lines,
                List.of(movement("2026-12-01T10:00:00Z", "20.00"), movement("2026-12-01T10:00:00Z", "20.00")),
                UTC,
                0);
        assertEquals(2, two.matched());
        assertTrue(two.missingInLedger().isEmpty() && two.unexpectedInLedger().isEmpty());
    }

    @Test
    void toleranceAdmitsADateShiftAndTheTimeZoneDecidesTheDay() {
        List<BankLine> lines = List.of(line("2026-12-01", "50.00"));
        List<AccountMovement> shifted = List.of(movement("2026-12-02T10:00:00Z", "50.00"));
        assertEquals(0, BankMatcher.match(lines, shifted, UTC, 0).matched());
        assertEquals(1, BankMatcher.match(lines, shifted, UTC, 1).matched());

        // 01:00Z del día 2 es todavía el día 1 en Lima (UTC-5): coincide sin tolerancia.
        List<AccountMovement> evening = List.of(movement("2026-12-02T01:00:00Z", "50.00"));
        assertEquals(0, BankMatcher.match(lines, evening, UTC, 0).matched());
        assertEquals(
                1,
                BankMatcher.match(lines, evening, ZoneId.of("America/Lima"), 0).matched());
    }

    @Test
    void aReferenceEqualToTheLedgerIdWinsOverAnEqualAmount() {
        BankMatch result = BankMatcher.match(
                List.of(line("2026-12-01", "30.00", "op-b")),
                List.of(
                        movement("2026-12-01T10:00:00Z", "30.00", "op-a"),
                        movement("2026-12-01T10:00:00Z", "30.00", "op-b")),
                UTC,
                0);

        assertEquals(1, result.matched());
        assertEquals(
                List.of("op-a"),
                result.unexpectedInLedger().stream()
                        .map(AccountMovement::externalId)
                        .toList());
    }

    @Test
    void parsesTheDefaultCsv() {
        String csv = "date,reference,amount\n2026-12-01,TRX-1,100.50\n2026-12-02,,-3.00\n";

        assertEquals(
                List.of(line("2026-12-01", "100.50", "TRX-1"), line("2026-12-02", "-3.00")),
                CsvStatementParser.parse(csv));
    }

    @Test
    void parsesASemicolonFileWithDebitAndCreditColumnsAndDecimalComma() {
        var format = new StatementFormat(';', "Fecha", "Operación", null, "Abono", "Cargo", "dd/MM/yyyy", ',', 1);
        String csv = "Cuenta 1234;;;\nFecha;Operación;Cargo;Abono\n01/12/2026;\"Pago; luz\";1.234,50;\n"
                + "02/12/2026;Depósito;;80,00\n";

        assertEquals(
                List.of(line("2026-12-01", "-1234.50", "Pago; luz"), line("2026-12-02", "80.00", "Depósito")),
                CsvStatementParser.parse(csv, format));
    }

    @Test
    void theSampleStatementReadsWithItsDocumentedFormat() throws IOException {
        var format = new StatementFormat(';', "Fecha", "Nro Operacion", null, "Abono", "Cargo", "dd/MM/yyyy", '.', 0);

        List<BankLine> lines =
                CsvStatementParser.parse(Files.readString(Path.of("samples/extracto-ejemplo.csv")), format);

        assertEquals(5, lines.size());
        assertEquals(line("2026-12-01", "1250.00", "000123"), lines.get(0));
        assertEquals(line("2026-12-02", "-85.40", "000124"), lines.get(1));
    }

    @Test
    void reportsTheLineOfABadRow() {
        InvalidEntryException error = assertThrows(
                InvalidEntryException.class,
                () -> CsvStatementParser.parse("date,reference,amount\n2026-12-01,a,10.00\n2026-12-02,b,abc\n"));

        assertTrue(error.getMessage().startsWith("line 3"), error.getMessage());
        assertThrows(InvalidEntryException.class, () -> CsvStatementParser.parse("fecha,monto\n2026-12-01,1\n"));
    }

    private static BankLine line(String date, String amount) {
        return line(date, amount, null);
    }

    private static BankLine line(String date, String amount, String reference) {
        return new BankLine(LocalDate.parse(date), reference, new BigDecimal(amount));
    }

    private static AccountMovement movement(String at, String amount) {
        return movement(at, amount, UUID.randomUUID().toString());
    }

    private static AccountMovement movement(String at, String amount, String externalId) {
        return new AccountMovement(UUID.randomUUID(), externalId, Instant.parse(at), new BigDecimal(amount));
    }
}
