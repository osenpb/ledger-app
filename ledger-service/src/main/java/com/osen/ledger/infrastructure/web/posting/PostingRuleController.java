package com.osen.ledger.infrastructure.web.posting;

import com.osen.ledger.application.service.PostingRuleService;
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
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@RestController
@RequestMapping("/api/posting-rules")
public class PostingRuleController {

    private final PostingRuleService service;

    public PostingRuleController(PostingRuleService service) {
        this.service = service;
    }

    @GetMapping
    public Flux<PostingRuleResponse> list() {
        return service.list().map(PostingRuleResponse::from);
    }

    @PutMapping
    public Mono<PostingRuleResponse> save(@Valid @RequestBody PostingRuleRequest request) {
        return service.save(request.toDomain()).map(PostingRuleResponse::from);
    }

    @DeleteMapping("/{sourceSystem}/{eventType}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public Mono<Void> delete(@PathVariable String sourceSystem, @PathVariable String eventType) {
        return service.delete(sourceSystem, eventType);
    }
}
