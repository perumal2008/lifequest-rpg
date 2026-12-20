package com.perumal.lifequest.repository;

import com.perumal.lifequest.model.MissionCompletion;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface MissionCompletionRepository extends MongoRepository<MissionCompletion, String> {
    boolean existsByUserIdAndMissionId(String userId, String missionId);
    long countByUserId(String userId);
    Optional<MissionCompletion> findByUserIdAndMissionId(String userId, String missionId);
    List<MissionCompletion> findByUserIdOrderByCompletedAtDesc(String userId);
    List<MissionCompletion> findByUserIdAndCompletedAtBetween(String userId, Instant start, Instant end);
}
