package com.osen.reporting;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.osen.reporting.domain.account.Account;
import com.osen.reporting.domain.account.AccountBalance;
import com.osen.reporting.domain.account.AccountType;
import com.osen.reporting.domain.statement.BalanceSheet;
import com.osen.reporting.domain.statement.IncomeStatement;
import com.osen.reporting.domain.statement.Statements;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

class StatementsTest {

    private static final Instant DATE = Instant.parse("2026-12-31T00:00:00Z");

    @Test
    void currentEarningsKeepTheBalanceSheetBalanced() {
        BalanceSheet sheet = Statements.balanceSheet(
                DATE,
                List.of(
                        balance("cash", AccountType.ASSET, "PEN", "1380", "0"),
                        balance("capital", AccountType.EQUITY, "PEN", "0", "1000"),
                        balance("sales", AccountType.REVENUE, "PEN", "0", "500"),
                        balance("rent", AccountType.EXPENSE, "PEN", "120", "0")));

        BalanceSheet.CurrencySheet pen = sheet.currencies().getFirst();
        assertEquals(new BigDecimal("1380"), pen.totalAssets());
        assertEquals(new BigDecimal("380"), pen.currentEarnings());
        assertEquals(new BigDecimal("1380"), pen.totalEquity());
        assertTrue(pen.balanced());
    }

    @Test
    void anAssetWithMoreCreditsThanDebitsShowsAsNegative() {
        BalanceSheet sheet =
                Statements.balanceSheet(DATE, List.of(balance("cash", AccountType.ASSET, "PEN", "10", "25")));

        assertEquals(
                new BigDecimal("-15"),
                sheet.currencies().getFirst().assets().getFirst().amount());
    }

    @Test
    void currenciesAreNeverMixedAndOutOfBalanceIsReported() {
        BalanceSheet sheet = Statements.balanceSheet(
                DATE,
                List.of(
                        balance("cash:usd", AccountType.ASSET, "USD", "100", "0"),
                        balance("cash:pen", AccountType.ASSET, "PEN", "50", "0"),
                        balance("capital:pen", AccountType.EQUITY, "PEN", "0", "50")));

        assertEquals(
                List.of("PEN", "USD"),
                sheet.currencies().stream().map(c -> c.currency()).toList());
        assertTrue(sheet.currencies().get(0).balanced());
        assertFalse(sheet.currencies().get(1).balanced());
    }

    @Test
    void accountsWithAZeroBalanceAreLeftOut() {
        BalanceSheet sheet =
                Statements.balanceSheet(DATE, List.of(balance("cash", AccountType.ASSET, "PEN", "40", "40")));

        assertTrue(sheet.currencies().getFirst().assets().isEmpty());
    }

    @Test
    void incomeStatementSubtractsExpensesFromRevenue() {
        IncomeStatement statement = Statements.incomeStatement(
                DATE,
                DATE.plusSeconds(1),
                List.of(
                        balance("sales", AccountType.REVENUE, "PEN", "0", "500"),
                        balance("refunds", AccountType.REVENUE, "PEN", "20", "0"),
                        balance("rent", AccountType.EXPENSE, "PEN", "120", "0"),
                        balance("cash", AccountType.ASSET, "PEN", "999", "0")));

        IncomeStatement.CurrencyResult pen = statement.currencies().getFirst();
        assertEquals(new BigDecimal("480"), pen.totalRevenue());
        assertEquals(new BigDecimal("120"), pen.totalExpenses());
        assertEquals(new BigDecimal("360"), pen.netIncome());
    }

    private static AccountBalance balance(String code, AccountType type, String currency, String debit, String credit) {
        return new AccountBalance(
                new Account(code, code, type, currency), new BigDecimal(debit), new BigDecimal(credit));
    }
}
