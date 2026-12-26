package com.perumal.lifequest.repository;

import com.perumal.lifequest.model.TnpscExamSession;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface TnpscExamSessionRepository extends MongoRepository<TnpscExamSession, String> {
    Optional<TnpscExamSession> findByIdAndUserId(String id, String userId);
    List<TnpscExamSession> findByUserIdOrderByStartedAtDesc(String userId);
    List<TnpscExamSession> findByUserIdAndStatusOrderByStartedAtDesc(String userId, String status);
}
