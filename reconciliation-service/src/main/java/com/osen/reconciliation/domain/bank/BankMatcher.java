package com.osen.reconciliation.domain.bank;

import com.osen.reconciliation.domain.ledger.AccountMovement;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.function.ToLongFunction;

/**
 * Empareja el extracto con los movimientos de la cuenta, uno a uno, por monto exacto y fecha (con tolerancia en días).
 * Primero se emparejan las líneas cuya referencia es el id de la operación en el ledger; el resto, por monto y fecha
 * más cercana. Dos líneas idénticas en el extracto son legítimas y se emparejan con dos movimientos distintos.
 */
public final class BankMatcher {

    private BankMatcher() {}

    public static BankMatch match(
            List<BankLine> lines, List<AccountMovement> movements, ZoneId zone, int toleranceDays) {
        List<AccountMovement> free = new ArrayList<>(movements);
        List<BankLine> pending = new ArrayList<>(lines);
        pass(pending, free, zone, toleranceDays, true);
        pass(pending, free, zone, toleranceDays, false);
        return new BankMatch(lines.size() - pending.size(), pending, free);
    }

    private static void pass(
            List<BankLine> pending, List<AccountMovement> free, ZoneId zone, int toleranceDays, boolean byReference) {
        Iterator<BankLine> iterator = pending.iterator();
        while (iterator.hasNext()) {
            BankLine line = iterator.next();
            ToLongFunction<AccountMovement> distance = movement -> Math.abs(ChronoUnit.DAYS.between(
                    line.date(), movement.occurredAt().atZone(zone).toLocalDate()));
            free.stream()
                    .filter(movement -> movement.amount().compareTo(line.amount()) == 0)
                    .filter(movement -> distance.applyAsLong(movement) <= toleranceDays)
                    .filter(movement -> !byReference || movement.externalId().equals(line.reference()))
                    .min(Comparator.comparingLong(distance))
                    .ifPresent(best -> {
                        free.remove(best);
                        iterator.remove();
                    });
        }
    }
}
