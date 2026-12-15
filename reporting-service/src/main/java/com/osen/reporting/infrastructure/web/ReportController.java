package com.osen.reporting.infrastructure.web;

import com.osen.reporting.application.service.ReportService;
import java.time.Instant;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

@RestController
@RequestMapping("/api/reports")
public class ReportController {

    private final ReportService service;

    public ReportController(ReportService service) {
        this.service = service;
    }

    /** Assets, liabilities and equity per currency up to {@code asOf} (default: now), by when entries occurred. */
    @GetMapping("/balance-sheet")
    public Mono<BalanceSheetResponse> balanceSheet(@RequestParam(required = false) Instant asOf) {
        return service.balanceSheet(asOf).map(BalanceSheetResponse::from);
    }

    /** Revenue and expenses per currency for the entries that occurred in [from, to). */
    @GetMapping("/income-statement")
    public Mono<IncomeStatementResponse> incomeStatement(@RequestParam Instant from, @RequestParam Instant to) {
        return service.incomeStatement(from, to).map(IncomeStatementResponse::from);
    }

    /** How far the local copy of the ledger reaches: entries posted after this may be missing from the reports. */
    @GetMapping("/status")
    public Mono<Map<String, Instant>> status() {
        return service.lastPostedAt().map(at -> Map.of("lastEntryPostedAt", at)).defaultIfEmpty(Map.of());
    }
}
