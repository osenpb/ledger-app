package com.osen.reconciliation.infrastructure.web.reconciliation;

import com.osen.reconciliation.application.service.StatementFormatService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

@RestController
@RequestMapping("/api/bank-formats/{accountCode}")
public class StatementFormatController {

    private final StatementFormatService service;

    public StatementFormatController(StatementFormatService service) {
        this.service = service;
    }

    /** El formato guardado de la cuenta o, si no hay, el de por defecto (saved: false). */
    @GetMapping
    public Mono<StatementFormatResponse> get(@PathVariable String accountCode) {
        return service.get(accountCode).map(lookup -> StatementFormatResponse.from(lookup.format(), lookup.saved()));
    }

    @PutMapping
    public Mono<StatementFormatResponse> save(
            @PathVariable String accountCode, @Valid @RequestBody StatementFormatRequest request) {
        return Mono.fromSupplier(request::toDomain)
                .flatMap(format -> service.save(accountCode, format))
                .map(format -> StatementFormatResponse.from(format, true));
    }

    /** Borra el formato guardado y la cuenta vuelve al de por defecto. */
    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public Mono<Void> reset(@PathVariable String accountCode) {
        return service.reset(accountCode).then();
    }
}
