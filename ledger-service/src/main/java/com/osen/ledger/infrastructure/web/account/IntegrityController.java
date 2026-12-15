package com.osen.ledger.infrastructure.web.account;

import com.osen.ledger.application.service.AccountService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

@RestController
public class IntegrityController {

    private final AccountService service;

    public IntegrityController(AccountService service) {
        this.service = service;
    }

    @GetMapping("/api/integrity")
    public Mono<IntegrityResponse> check() {
        return service.mismatches()
                .collectList()
                .map(mismatches -> new IntegrityResponse(mismatches.isEmpty(), mismatches));
    }
}
