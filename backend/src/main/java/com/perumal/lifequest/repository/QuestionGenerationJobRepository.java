package com.perumal.lifequest.repository;

import com.perumal.lifequest.model.QuestionGenerationJob;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface QuestionGenerationJobRepository extends MongoRepository<QuestionGenerationJob, String> {
    Optional<QuestionGenerationJob> findByRequestId(String requestId);
    List<QuestionGenerationJob> findByUserIdOrderByCreatedAtDesc(String userId);
}
