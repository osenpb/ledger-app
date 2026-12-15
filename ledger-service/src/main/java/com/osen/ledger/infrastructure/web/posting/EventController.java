package com.osen.ledger.infrastructure.web.posting;

import com.osen.ledger.application.service.EventPostingService;
import com.osen.ledger.infrastructure.web.entry.EntryResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

@RestController
@RequestMapping("/api/events")
public class EventController {

    private final EventPostingService service;

    public EventController(EventPostingService service) {
        this.service = service;
    }

    /** 201 nuevo, 200 repetido, 409 mismo eventId con otro contenido, 422 sin regla o regla incumplida. */
    @PostMapping
    public Mono<ResponseEntity<EntryResponse>> post(@Valid @RequestBody EventRequest request) {
        return service.post(request.toDomain())
                .map(result -> ResponseEntity.status(result.replayed() ? HttpStatus.OK : HttpStatus.CREATED)
                        .body(EntryResponse.from(result.entry())));
    }
}
