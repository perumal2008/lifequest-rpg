package com.perumal.lifequest.repository;

import com.perumal.lifequest.model.TnpscExamResult;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface TnpscExamResultRepository extends MongoRepository<TnpscExamResult, String> {
    Optional<TnpscExamResult> findBySessionIdAndUserId(String sessionId, String userId);
    Optional<TnpscExamResult> findByIdAndUserId(String id, String userId);
    List<TnpscExamResult> findByUserIdOrderByCreatedAtDesc(String userId);
}
