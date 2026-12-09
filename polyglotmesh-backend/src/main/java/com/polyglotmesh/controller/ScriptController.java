package com.polyglotmesh.controller;

import com.polyglotmesh.dto.ScriptRequest;
import com.polyglotmesh.dto.ScriptResponse;
import com.polyglotmesh.service.ScriptService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@RestController
@RequestMapping("/api/scripts")
public class ScriptController {

    private final ScriptService scriptService;

    public ScriptController(ScriptService scriptService) {
        this.scriptService = scriptService;
    }

    @GetMapping
    public Flux<ScriptResponse> list() {
        return scriptService.findAll();
    }

    @GetMapping("/{id}")
    public Mono<ScriptResponse> get(@PathVariable String id) {
        return scriptService.findById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Mono<ScriptResponse> create(@Valid @RequestBody ScriptRequest request) {
        return scriptService.create(request);
    }

    @PutMapping("/{id}")
    public Mono<ScriptResponse> update(
            @PathVariable String id,
            @Valid @RequestBody ScriptRequest request) {
        return scriptService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public Mono<Void> delete(@PathVariable String id) {
        return scriptService.delete(id);
    }
}
