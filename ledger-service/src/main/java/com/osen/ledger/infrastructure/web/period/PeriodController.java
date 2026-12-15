package com.osen.ledger.infrastructure.web.period;

import com.osen.ledger.application.service.PeriodService;
import jakarta.validation.Valid;
import java.time.Instant;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@RestController
@RequestMapping("/api")
public class PeriodController {

    private final PeriodService service;

    public PeriodController(PeriodService service) {
        this.service = service;
    }

    @GetMapping("/periods")
    public Flux<ClosedPeriodResponse> periods() {
        return service.list().map(ClosedPeriodResponse::from);
    }

    /** Cierra el ledger hasta {@code through}. No se puede deshacer. */
    @PostMapping("/periods/close")
    @ResponseStatus(HttpStatus.CREATED)
    public Mono<ClosedPeriodResponse> close(@Valid @RequestBody ClosePeriodRequest request) {
        return service.close(request.through(), request.note()).map(ClosedPeriodResponse::from);
    }

    /** Débitos y créditos por cuenta, opcionalmente hasta una fecha ({@code asOf}, por occurredAt). */
    @GetMapping("/trial-balance")
    public Mono<TrialBalanceResponse> trialBalance(@RequestParam(required = false) Instant asOf) {
        return service.trialBalance(asOf).map(TrialBalanceResponse::from);
    }
}
