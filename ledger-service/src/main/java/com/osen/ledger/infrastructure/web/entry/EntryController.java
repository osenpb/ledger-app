package com.osen.ledger.infrastructure.web.entry;

import com.osen.ledger.application.model.PostingResult;
import com.osen.ledger.application.service.PostingService;
import jakarta.validation.Valid;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.codec.ServerSentEvent;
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
@RequestMapping("/api/entries")
public class EntryController {

    private static final Duration HEARTBEAT = Duration.ofSeconds(15);

    private final PostingService service;
    private final EntryBroadcaster broadcaster;

    public EntryController(PostingService service, EntryBroadcaster broadcaster) {
        this.service = service;
        this.broadcaster = broadcaster;
    }

    /** Los asientos más recientes, del más nuevo al más antiguo. {@code before} pagina hacia atrás por postedAt. */
    @GetMapping
    public Flux<EntrySummaryResponse> recent(
            @RequestParam(required = false) Instant before, @RequestParam(defaultValue = "50") int limit) {
        Instant upperBound = before != null ? before : Instant.now().plusSeconds(60);
        return service.recent(upperBound, limit).map(EntrySummaryResponse::from);
    }

    /** Flujo SSE: un evento {@code entry} por cada asiento nuevo, y un comentario al conectar y cada 15 s. */
    @GetMapping(path = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<ServerSentEvent<EntryNotice>> stream() {
        Flux<ServerSentEvent<EntryNotice>> events = broadcaster.stream().map(notice -> ServerSentEvent.builder(notice)
                .event("entry")
                .id(notice.id().toString())
                .build());
        // El primer latido sale al instante: sin él, las cabeceras no viajan hasta el primer asiento y el navegador
        // cree que la conexión no se abrió (el front mostraría "Reconectando…" mientras no haya movimientos).
        Flux<ServerSentEvent<EntryNotice>> heartbeat = Flux.interval(Duration.ZERO, HEARTBEAT)
                .map(tick -> ServerSentEvent.<EntryNotice>builder()
                        .comment("keep-alive")
                        .build());
        return Flux.merge(events, heartbeat);
    }

    @PostMapping
    public Mono<ResponseEntity<EntryResponse>> post(@Valid @RequestBody PostEntryRequest request) {
        return service.post(request.toDomain()).map(EntryController::respond);
    }

    @PostMapping("/{id}/reversals")
    public Mono<ResponseEntity<EntryResponse>> reverse(
            @PathVariable UUID id, @Valid @RequestBody ReversalRequest request) {
        return service.reverse(id, request.toCommand()).map(EntryController::respond);
    }

    @GetMapping("/{id}")
    public Mono<EntryResponse> get(@PathVariable UUID id) {
        return service.get(id).map(EntryResponse::from);
    }

    /** Busca un asiento por el id con el que lo conoce su sistema de origen. */
    @GetMapping("/lookup")
    public Mono<EntryResponse> lookup(@RequestParam String sourceSystem, @RequestParam String externalId) {
        return service.findBySource(sourceSystem, externalId).map(EntryResponse::from);
    }

    private static ResponseEntity<EntryResponse> respond(PostingResult result) {
        return ResponseEntity.status(result.replayed() ? HttpStatus.OK : HttpStatus.CREATED)
                .body(EntryResponse.from(result.entry()));
    }
}
