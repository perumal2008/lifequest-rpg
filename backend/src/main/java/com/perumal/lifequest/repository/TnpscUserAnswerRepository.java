package com.perumal.lifequest.repository;

import com.perumal.lifequest.model.TnpscUserAnswer;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface TnpscUserAnswerRepository extends MongoRepository<TnpscUserAnswer, String> {
    List<TnpscUserAnswer> findBySessionIdAndUserId(String sessionId, String userId);
    Optional<TnpscUserAnswer> findBySessionIdAndQuestionId(String sessionId, String questionId);
}
