package com.polyglotmesh.repository;

import com.polyglotmesh.model.ExecutionRecordDocument;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.ReactiveMongoRepository;
import reactor.core.publisher.Flux;

/**
 * Reactive MongoDB repository for execution history records.
 */
public interface ReactiveExecutionHistoryRepository extends ReactiveMongoRepository<ExecutionRecordDocument, String> {

    Flux<ExecutionRecordDocument> findAllByOrderByExecutedAtDesc(Pageable pageable);
}
