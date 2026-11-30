package com.polyglotmesh.service;

import com.polyglotmesh.dto.ScriptRequest;
import com.polyglotmesh.dto.ScriptResponse;
import com.polyglotmesh.exception.ResourceNotFoundException;
import com.polyglotmesh.model.ScriptDocument;
import com.polyglotmesh.model.SupportedLanguage;
import com.polyglotmesh.repository.ReactiveScriptRepository;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Instant;

/**
 * Manages CRUD operations for scripts stored in MongoDB using reactive repositories.
 */
@Service
public class ScriptService {

    private final ReactiveScriptRepository scriptRepository;

    public ScriptService(ReactiveScriptRepository scriptRepository) {
        this.scriptRepository = scriptRepository;
    }

    public Flux<ScriptResponse> findAll() {
        return scriptRepository.findAllByOrderByUpdatedAtDesc()
                .map(this::toDto);
    }

    public Mono<ScriptResponse> findById(String id) {
        return scriptRepository.findById(id)
                .switchIfEmpty(Mono.error(new ResourceNotFoundException("Script not found with id: " + id)))
                .map(this::toDto);
    }

    public Mono<ScriptResponse> create(ScriptRequest request) {
        SupportedLanguage normalizedLang = SupportedLanguage.fromString(request.language());
        Instant now = Instant.now();
        ScriptDocument doc = new ScriptDocument(
                null,
                request.name().trim(),
                normalizedLang.id(),
                request.code(),
                request.description() == null ? "" : request.description().trim(),
                now,
                now
        );
        return scriptRepository.save(doc).map(this::toDto);
    }

    public Mono<ScriptResponse> update(String id, ScriptRequest request) {
        SupportedLanguage normalizedLang = SupportedLanguage.fromString(request.language());
        return scriptRepository.findById(id)
                .switchIfEmpty(Mono.error(new ResourceNotFoundException("Script not found with id: " + id)))
                .flatMap(existing -> {
                    existing.setName(request.name().trim());
                    existing.setLanguage(normalizedLang.id());
                    existing.setCode(request.code());
                    existing.setDescription(request.description() == null ? "" : request.description().trim());
                    existing.setUpdatedAt(Instant.now());
                    return scriptRepository.save(existing);
                })
                .map(this::toDto);
    }

    public Mono<Void> delete(String id) {
        return scriptRepository.findById(id)
                .switchIfEmpty(Mono.error(new ResourceNotFoundException("Script not found with id: " + id)))
                .flatMap(scriptRepository::delete);
    }

    private ScriptResponse toDto(ScriptDocument doc) {
        return new ScriptResponse(
                doc.getId(),
                doc.getName(),
                doc.getLanguage(),
                doc.getCode(),
                doc.getDescription(),
                doc.getCreatedAt(),
                doc.getUpdatedAt()
        );
    }
}
