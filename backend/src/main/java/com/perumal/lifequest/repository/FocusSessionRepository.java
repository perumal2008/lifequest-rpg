package com.perumal.lifequest.repository;

import com.perumal.lifequest.model.FocusSession;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface FocusSessionRepository extends MongoRepository<FocusSession, String> {
    List<FocusSession> findByUserIdOrderByStartedAtDesc(String userId);
    List<FocusSession> findByUserIdAndSessionDateBetweenOrderByStartedAtDesc(String userId, String startDate, String endDate);
    Optional<FocusSession> findByIdAndUserId(String id, String userId);
}
