package com.osen.ledger.infrastructure.web.deadletter;

import com.osen.ledger.application.service.DeadLetterService;
import com.osen.ledger.domain.deadletter.DeadLetterStatus;
import jakarta.validation.Valid;
import java.util.Map;
import java.util.UUID;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@RestController
@RequestMapping("/api/dead-letters")
public class DeadLetterController {

    private final DeadLetterService service;

    public DeadLetterController(DeadLetterService service) {
        this.service = service;
    }

    @GetMapping
    public Flux<DeadLetterResponse> list(
            @RequestParam(required = false) DeadLetterStatus status, @RequestParam(defaultValue = "100") int limit) {
        return service.list(status, limit).map(DeadLetterResponse::from);
    }

    @GetMapping("/pending-count")
    public Mono<Map<String, Long>> pendingCount() {
        return service.pendingCount().map(pending -> Map.of("pending", pending));
    }

    @GetMapping("/{id}")
    public Mono<DeadLetterResponse> get(@PathVariable UUID id) {
        return service.get(id).map(DeadLetterResponse::from);
    }

    /** Vuelve a procesar el mensaje. Si falla otra vez responde 200 con el mensaje aún pendiente y su lastError. */
    @PostMapping("/{id}/reprocess")
    public Mono<DeadLetterResponse> reprocess(@PathVariable UUID id) {
        return service.reprocess(id).map(DeadLetterResponse::from);
    }

    @PostMapping("/{id}/discard")
    public Mono<DeadLetterResponse> discard(@PathVariable UUID id, @Valid @RequestBody DiscardRequest request) {
        return service.discard(id, request.note()).map(DeadLetterResponse::from);
    }
}
