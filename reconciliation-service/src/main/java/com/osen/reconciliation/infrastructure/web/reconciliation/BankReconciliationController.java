package com.osen.reconciliation.infrastructure.web.reconciliation;

import com.osen.reconciliation.application.service.BankReconciliationService;
import com.osen.reconciliation.application.service.StatementFormatService;
import com.osen.reconciliation.domain.exception.InvalidEntryException;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.ZoneId;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

@RestController
@RequestMapping("/api/bank-reconciliations")
public class BankReconciliationController {

    private final BankReconciliationService service;
    private final StatementFormatService formats;

    public BankReconciliationController(BankReconciliationService service, StatementFormatService formats) {
        this.service = service;
        this.formats = formats;
    }

    /**
     * Concilia el extracto CSV (cuerpo de la petición) con la cuenta banco {@code accountCode} en [from, to) (fechas;
     * {@code to} se excluye). Lo lee con el formato guardado de la cuenta ({@code /api/bank-formats}) o con el de por
     * defecto. {@code zone} es la zona horaria en que el banco fecha sus movimientos; {@code toleranceDays} admite
     * fechas desfasadas. El historial y la resolución de diferencias usan {@code /api/reconciliations}.
     */
    @PostMapping(consumes = {"text/csv", "text/plain"})
    public Mono<BankReconciliationResponse> reconcile(
            @RequestParam String accountCode,
            @RequestParam LocalDate from,
            @RequestParam LocalDate to,
            @RequestParam(defaultValue = "UTC") String zone,
            @RequestParam(defaultValue = "0") int toleranceDays,
            @RequestBody String csv) {
        return Mono.fromSupplier(() -> zoneId(zone)).flatMap(zoneId -> formats.get(accountCode)
                .flatMap(lookup -> service.run(
                        accountCode, from, to, CsvStatementParser.parse(csv, lookup.format()), zoneId, toleranceDays))
                .map(BankReconciliationResponse::from));
    }

    private static ZoneId zoneId(String zone) {
        try {
            return ZoneId.of(zone);
        } catch (DateTimeException unknown) {
            throw new InvalidEntryException("unknown time zone '" + zone + "'");
        }
    }
}
