package com.osen.reconciliation.infrastructure.web.reconciliation;

import com.osen.reconciliation.application.service.ReconciliationService;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@RestController
@RequestMapping("/api/reconciliations")
public class ReconciliationController {

    private final ReconciliationService service;

    public ReconciliationController(ReconciliationService service) {
        this.service = service;
    }

    /** Concilia, guarda la corrida y devuelve el resultado junto con el id de la corrida. */
    @PostMapping
    public Mono<ReconciliationResponse> reconcile(@Valid @RequestBody ReconciliationRequest request) {
        String eventType = request.eventType() == null || request.eventType().isBlank()
                ? null
                : request.eventType().strip();
        return service.run(
                        request.sourceSystem(),
                        request.from(),
                        request.to(),
                        request.items().stream().map(CoreItemRequest::toDomain).toList(),
                        eventType)
                .map(ReconciliationResponse::from);
    }

    @GetMapping
    public Flux<RunSummaryResponse> runs(@RequestParam(defaultValue = "30") int limit) {
        return service.runs(limit).map(RunSummaryResponse::from);
    }

    /** Hasta dónde llegan los datos: lo contabilizado después todavía no se compara. */
    @GetMapping("/status")
    public Mono<ProjectionStatusResponse> status() {
        return service.lastEntryPostedAt()
                .map(ProjectionStatusResponse::new)
                .defaultIfEmpty(new ProjectionStatusResponse(null));
    }

    @GetMapping("/{id}")
    public Mono<ReconciliationRunResponse> get(@PathVariable UUID id) {
        return service.get(id).map(ReconciliationRunResponse::from);
    }

    /** Marca una diferencia como resuelta, ignorada o pendiente. No modifica el ledger. */
    @PatchMapping("/items/{itemId}")
    public Mono<ReconciliationItemResponse> resolve(
            @PathVariable UUID itemId, @Valid @RequestBody ResolveItemRequest request) {
        return service.resolve(itemId, request.status(), request.note()).map(ReconciliationItemResponse::from);
    }
}
