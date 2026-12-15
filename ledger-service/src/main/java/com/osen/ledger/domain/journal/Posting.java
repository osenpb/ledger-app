package com.osen.ledger.domain.journal;

import com.osen.ledger.domain.Currencies;
import com.osen.ledger.domain.account.Account;
import com.osen.ledger.domain.exception.InsufficientFundsException;
import com.osen.ledger.domain.exception.InvalidEntryException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

public record Posting(List<PostedLine> lines, Map<UUID, BigDecimal> balances) {

    public static Posting of(List<Line> requested, Map<UUID, Account> accounts) {
        if (requested.size() < 2) {
            throw new InvalidEntryException("an entry needs at least two lines");
        }
        String missing = requested.stream()
                .map(Line::accountId)
                .filter(id -> !accounts.containsKey(id))
                .map(UUID::toString)
                .collect(Collectors.joining(", "));
        if (!missing.isEmpty()) {
            throw new InvalidEntryException("unknown accounts: " + missing);
        }
        // Cada monto se guarda con los decimales de la moneda de su cuenta.
        List<Line> lines = requested.stream()
                .map(line -> checkAmount(line, accounts.get(line.accountId()).currency()))
                .toList();
        checkBalanced(lines, accounts);

        Map<UUID, BigDecimal> balances = new LinkedHashMap<>();
        List<PostedLine> posted = new ArrayList<>(lines.size());
        for (Line line : lines) {
            Account account = accounts.get(line.accountId());
            BigDecimal delta = line.side() == account.type().normalSide()
                    ? line.amount()
                    : line.amount().negate();
            BigDecimal after =
                    balances.getOrDefault(account.id(), account.balance()).add(delta);
            balances.put(account.id(), after);
            posted.add(new PostedLine(line, after));
        }
        balances.forEach((id, balance) -> {
            Account account = accounts.get(id);
            if (!account.allowsNegative() && balance.signum() < 0) {
                throw new InsufficientFundsException(account.code());
            }
        });
        return new Posting(posted, balances);
    }

    private static Line checkAmount(Line line, String currency) {
        if (line.amount().signum() <= 0) {
            throw new InvalidEntryException("amounts must be positive");
        }
        int scale = Currencies.scale(currency);
        if (line.amount().stripTrailingZeros().scale() > scale) {
            throw new InvalidEntryException(currency + " allows " + scale + " decimals");
        }
        return line.withAmount(line.amount().setScale(scale));
    }

    private static void checkBalanced(List<Line> lines, Map<UUID, Account> accounts) {
        Map<String, BigDecimal> differences = new LinkedHashMap<>();
        for (Line line : lines) {
            BigDecimal signed =
                    line.side() == Side.DEBIT ? line.amount() : line.amount().negate();
            differences.merge(accounts.get(line.accountId()).currency(), signed, BigDecimal::add);
        }
        differences.forEach((currency, difference) -> {
            if (difference.signum() != 0) {
                throw new InvalidEntryException("debits and credits differ in " + currency);
            }
        });
    }
}
