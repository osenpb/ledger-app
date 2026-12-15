package com.osen.reporting.domain.statement;

import com.osen.reporting.domain.account.AccountBalance;
import com.osen.reporting.domain.account.AccountType;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

/** Builds the statements from account balances. Pure: no I/O, no Spring. */
public final class Statements {

    private Statements() {}

    public static BalanceSheet balanceSheet(Instant asOf, List<AccountBalance> balances) {
        List<BalanceSheet.CurrencySheet> sheets = byCurrency(balances).entrySet().stream()
                .map(entry -> sheet(entry.getKey(), entry.getValue()))
                .toList();
        return new BalanceSheet(asOf, sheets);
    }

    public static IncomeStatement incomeStatement(Instant from, Instant to, List<AccountBalance> balances) {
        List<IncomeStatement.CurrencyResult> results = byCurrency(balances).entrySet().stream()
                .map(entry -> result(entry.getKey(), entry.getValue()))
                .toList();
        return new IncomeStatement(from, to, results);
    }

    private static BalanceSheet.CurrencySheet sheet(String currency, List<AccountBalance> balances) {
        List<StatementLine> assets = lines(balances, AccountType.ASSET);
        List<StatementLine> liabilities = lines(balances, AccountType.LIABILITY);
        List<StatementLine> equity = lines(balances, AccountType.EQUITY);
        BigDecimal earnings =
                total(lines(balances, AccountType.REVENUE)).subtract(total(lines(balances, AccountType.EXPENSE)));
        BigDecimal totalAssets = total(assets);
        BigDecimal totalLiabilities = total(liabilities);
        BigDecimal totalEquity = total(equity).add(earnings);
        boolean balanced = totalAssets.compareTo(totalLiabilities.add(totalEquity)) == 0;
        return new BalanceSheet.CurrencySheet(
                currency, assets, liabilities, equity, earnings, totalAssets, totalLiabilities, totalEquity, balanced);
    }

    private static IncomeStatement.CurrencyResult result(String currency, List<AccountBalance> balances) {
        List<StatementLine> revenue = lines(balances, AccountType.REVENUE);
        List<StatementLine> expenses = lines(balances, AccountType.EXPENSE);
        BigDecimal totalRevenue = total(revenue);
        BigDecimal totalExpenses = total(expenses);
        return new IncomeStatement.CurrencyResult(
                currency, revenue, expenses, totalRevenue, totalExpenses, totalRevenue.subtract(totalExpenses));
    }

    private static Map<String, List<AccountBalance>> byCurrency(List<AccountBalance> balances) {
        return balances.stream()
                .collect(Collectors.groupingBy(
                        balance -> balance.account().currency(), TreeMap::new, Collectors.toList()));
    }

    private static List<StatementLine> lines(List<AccountBalance> balances, AccountType type) {
        return balances.stream()
                .filter(balance -> balance.account().type() == type)
                .filter(balance -> balance.natural().signum() != 0)
                .sorted(Comparator.comparing(balance -> balance.account().code()))
                .map(balance -> new StatementLine(
                        balance.account().code(), balance.account().name(), balance.natural()))
                .toList();
    }

    private static BigDecimal total(List<StatementLine> lines) {
        return lines.stream().map(StatementLine::amount).reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
