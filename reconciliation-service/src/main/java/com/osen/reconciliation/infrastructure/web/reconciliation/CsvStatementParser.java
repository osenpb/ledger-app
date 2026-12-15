package com.osen.reconciliation.infrastructure.web.reconciliation;

import com.osen.reconciliation.domain.bank.BankLine;
import com.osen.reconciliation.domain.bank.StatementFormat;
import com.osen.reconciliation.domain.exception.InvalidEntryException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.stream.IntStream;

/** Lee el extracto CSV de un banco según su {@link StatementFormat}. Los errores indican el número de línea. */
public final class CsvStatementParser {

    private CsvStatementParser() {}

    public static List<BankLine> parse(String text) {
        return parse(text, StatementFormat.defaults());
    }

    public static List<BankLine> parse(String text, StatementFormat format) {
        List<String> all = text.replaceFirst("^﻿", "").lines().toList();
        List<Row> rows = IntStream.range(0, all.size())
                .mapToObj(index -> new Row(index + 1, all.get(index)))
                .filter(row -> !row.text().isBlank())
                .skip(format.skipRows())
                .toList();
        if (rows.isEmpty()) {
            throw new InvalidEntryException("the statement is empty");
        }
        Columns columns = Columns.of(rows.getFirst(), format);
        DateTimeFormatter dates = formatter(format.dateFormat());
        return rows.stream()
                .skip(1)
                .map(row -> line(row, columns, format, dates))
                .toList();
    }

    private static DateTimeFormatter formatter(String pattern) {
        try {
            return DateTimeFormatter.ofPattern(pattern);
        } catch (IllegalArgumentException invalid) {
            throw new InvalidEntryException("invalid dateFormat '" + pattern + "'");
        }
    }

    private static BankLine line(Row row, Columns columns, StatementFormat format, DateTimeFormatter dates) {
        String where = "line " + row.number();
        List<String> cells = split(row.text(), format.delimiter());
        String rawDate = cell(cells, columns.date());
        if (rawDate == null) {
            throw new InvalidEntryException(where + ": empty date");
        }
        LocalDate date;
        try {
            date = LocalDate.parse(rawDate, dates);
        } catch (DateTimeParseException invalid) {
            throw new InvalidEntryException(where + ": date '" + rawDate + "' does not match " + format.dateFormat());
        }
        return new BankLine(date, cell(cells, columns.reference()), amount(cells, columns, format, where));
    }

    private static BigDecimal amount(List<String> cells, Columns columns, StatementFormat format, String where) {
        if (columns.amount() != null) {
            BigDecimal amount = number(cell(cells, columns.amount()), format, where);
            if (amount == null) {
                throw new InvalidEntryException(where + ": empty amount");
            }
            return amount;
        }
        BigDecimal credit = number(cell(cells, columns.credit()), format, where);
        BigDecimal debit = number(cell(cells, columns.debit()), format, where);
        return Objects.requireNonNullElse(credit, BigDecimal.ZERO)
                .abs()
                .subtract(Objects.requireNonNullElse(debit, BigDecimal.ZERO).abs());
    }

    private static String cell(List<String> cells, Integer at) {
        if (at == null || at >= cells.size()) {
            return null;
        }
        String value = cells.get(at).strip();
        return value.isEmpty() ? null : value;
    }

    private static BigDecimal number(String raw, StatementFormat format, String where) {
        if (raw == null) {
            return null;
        }
        // Con coma decimal, el punto es separador de miles ("1.234,50"); con punto decimal, lo es la coma ("1,234.50").
        String plain = format.decimalSeparator() == ',' ? raw.replace(".", "").replace(',', '.') : raw.replace(",", "");
        try {
            return new BigDecimal(plain);
        } catch (NumberFormatException invalid) {
            throw new InvalidEntryException(where + ": '" + raw + "' is not a number");
        }
    }

    /** Parte una línea respetando comillas dobles ({@code "a;b"}; {@code ""} es una comilla). */
    private static List<String> split(String line, char delimiter) {
        List<String> cells = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean quoted = false;
        int i = 0;
        while (i < line.length()) {
            char c = line.charAt(i);
            if (c == '"' && quoted && i + 1 < line.length() && line.charAt(i + 1) == '"') {
                current.append('"');
                i++;
            } else if (c == '"') {
                quoted = !quoted;
            } else if (c == delimiter && !quoted) {
                cells.add(current.toString());
                current.setLength(0);
            } else {
                current.append(c);
            }
            i++;
        }
        cells.add(current.toString());
        return cells;
    }

    private record Row(int number, String text) {}

    private record Columns(int date, Integer reference, Integer amount, Integer credit, Integer debit) {

        static Columns of(Row header, StatementFormat format) {
            List<String> names = split(header.text(), format.delimiter()).stream()
                    .map(name -> name.strip().toLowerCase(Locale.ROOT))
                    .toList();
            boolean separate = format.amountColumn() == null;
            return new Columns(
                    find(header, names, format.dateColumn(), true),
                    find(header, names, format.referenceColumn(), false),
                    find(header, names, format.amountColumn(), true),
                    find(header, names, format.creditColumn(), separate),
                    find(header, names, format.debitColumn(), separate));
        }

        private static Integer find(Row header, List<String> names, String name, boolean required) {
            if (name == null) {
                return null;
            }
            int index = names.indexOf(name.strip().toLowerCase(Locale.ROOT));
            if (index < 0 && required) {
                throw new InvalidEntryException(
                        "line " + header.number() + ": column '" + name + "' not found in header " + names);
            }
            return index >= 0 ? index : null;
        }
    }
}
