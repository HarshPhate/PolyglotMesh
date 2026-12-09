package com.polyglotmesh.repository;

import com.polyglotmesh.model.ScriptDocument;
import org.springframework.data.mongodb.repository.ReactiveMongoRepository;
import reactor.core.publisher.Flux;

/**
 * Reactive MongoDB repository for saved scripts.
 */
public interface ReactiveScriptRepository extends ReactiveMongoRepository<ScriptDocument, String> {

    Flux<ScriptDocument> findAllByOrderByUpdatedAtDesc();
}
