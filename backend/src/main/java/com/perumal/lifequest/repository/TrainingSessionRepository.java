package com.perumal.lifequest.repository;

import com.perumal.lifequest.model.TrainingSession;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface TrainingSessionRepository extends MongoRepository<TrainingSession, String> {
    Optional<TrainingSession> findByUserIdAndSessionDate(String userId, LocalDate sessionDate);
    Optional<TrainingSession> findByIdAndUserId(String id, String userId);
    List<TrainingSession> findByUserIdOrderBySessionDateDesc(String userId);
}
