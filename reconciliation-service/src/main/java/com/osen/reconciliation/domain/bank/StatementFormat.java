package com.osen.reconciliation.domain.bank;

/**
 * Cómo leer el extracto CSV de un banco. Con los valores por defecto se lee {@code date,reference,amount} con fechas
 * ISO.
 *
 * <p>El monto sale de {@code amountColumn} (con signo) o, si el banco separa cargos y abonos, de {@code creditColumn}
 * (entra, +) menos {@code debitColumn} (sale, -). Los nombres de columna se comparan sin distinguir mayúsculas.
 */
public record StatementFormat(
        char delimiter,
        String dateColumn,
        String referenceColumn,
        String amountColumn,
        String creditColumn,
        String debitColumn,
        String dateFormat,
        char decimalSeparator,
        int skipRows) {

    public StatementFormat {
        if (amountColumn == null && (creditColumn == null || debitColumn == null)) {
            throw new IllegalArgumentException("the format needs amountColumn, or creditColumn and debitColumn");
        }
        if (decimalSeparator != '.' && decimalSeparator != ',') {
            throw new IllegalArgumentException("decimalSeparator must be '.' or ','");
        }
        if (skipRows < 0) {
            throw new IllegalArgumentException("skipRows cannot be negative");
        }
    }

    public static StatementFormat defaults() {
        return new StatementFormat(',', "date", "reference", "amount", null, null, "yyyy-MM-dd", '.', 0);
    }
}
