package com.osen.ledger.infrastructure.web.account;

import com.osen.ledger.application.service.AccountService;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@RestController
@RequestMapping("/api/accounts")
public class AccountController {

    private static final int MAX_PAGE = 200;

    private final AccountService service;

    public AccountController(AccountService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Mono<AccountResponse> create(@Valid @RequestBody CreateAccountRequest request) {
        return service.create(request.toDomain()).map(AccountResponse::from);
    }

    @GetMapping
    public Flux<AccountResponse> list() {
        return service.list().map(AccountResponse::from);
    }

    @GetMapping("/{id}")
    public Mono<AccountResponse> get(@PathVariable UUID id) {
        return service.get(id).map(AccountResponse::from);
    }

    @GetMapping("/{id}/lines")
    public Mono<StatementResponse> statement(
            @PathVariable UUID id,
            @RequestParam(defaultValue = "0") long after,
            @RequestParam(defaultValue = "50") int limit) {
        int size = Math.clamp(limit, 1, MAX_PAGE);
        return service.statement(id, after, size + 1).collectList().map(lines -> {
            var page =
                    lines.stream().limit(size).map(StatementLineResponse::from).toList();
            Long nextAfter = lines.size() > size ? page.getLast().id() : null;
            return new StatementResponse(page, nextAfter);
        });
    }
}
