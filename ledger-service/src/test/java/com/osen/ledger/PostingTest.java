package com.osen.ledger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.osen.ledger.domain.account.Account;
import com.osen.ledger.domain.account.AccountType;
import com.osen.ledger.domain.exception.InsufficientFundsException;
import com.osen.ledger.domain.exception.InvalidEntryException;
import com.osen.ledger.domain.journal.Line;
import com.osen.ledger.domain.journal.Posting;
import com.osen.ledger.domain.journal.Side;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

class PostingTest {

    @Test
    void bothNormalBalancesGrowOnTheirOwnSide() {
        Account expense = account(AccountType.EXPENSE);
        Account payable = account(AccountType.LIABILITY);

        Posting posting = post(List.of(expense, payable), List.of(debit(expense, "50.00"), credit(payable, "50.00")));

        assertEquals(new BigDecimal("50.00"), posting.balances().get(expense.id()));
        assertEquals(new BigDecimal("50.00"), posting.balances().get(payable.id()));
    }

    @Test
    void rejectsAnUnbalancedEntry() {
        Account cash = account(AccountType.ASSET);
        Account equity = account(AccountType.EQUITY);

        assertThrows(
                InvalidEntryException.class,
                () -> post(List.of(cash, equity), List.of(debit(cash, "10.00"), credit(equity, "9.99"))));
    }

    @Test
    void balancesEachCurrencySeparately() {
        Account soles = account(AccountType.ASSET, "0.00", "PEN");
        Account dollars = account(AccountType.EQUITY, "0.00", "USD");

        assertThrows(
                InvalidEntryException.class,
                () -> post(List.of(soles, dollars), List.of(debit(soles, "10.00"), credit(dollars, "10.00"))));
    }

    @Test
    void rejectsAnOverdraft() {
        Account cash = account(AccountType.ASSET, "5.00", "PEN");
        Account expense = account(AccountType.EXPENSE);

        assertThrows(
                InsufficientFundsException.class,
                () -> post(List.of(cash, expense), List.of(debit(expense, "6.00"), credit(cash, "6.00"))));
    }

    private static Account account(AccountType type) {
        return account(type, "0.00", "PEN");
    }

    private static Account account(AccountType type, String balance, String currency) {
        return new Account(
                UUID.randomUUID(), "A-" + UUID.randomUUID(), "test", type, currency, false, new BigDecimal(balance));
    }

    private static Line debit(Account account, String amount) {
        return new Line(account.id(), Side.DEBIT, new BigDecimal(amount));
    }

    private static Line credit(Account account, String amount) {
        return new Line(account.id(), Side.CREDIT, new BigDecimal(amount));
    }

    private static Posting post(List<Account> accounts, List<Line> lines) {
        return Posting.of(lines, accounts.stream().collect(Collectors.toMap(Account::id, Function.identity())));
    }
}
