package com.perumal.lifequest.repository;

import com.perumal.lifequest.model.Enums;
import com.perumal.lifequest.model.WorkoutRecord;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface WorkoutRecordRepository extends MongoRepository<WorkoutRecord, String> {
    Optional<WorkoutRecord> findFirstByUserIdAndRecordTypeOrderByCreatedAtDesc(String userId, String recordType);
    List<WorkoutRecord> findByUserIdAndRecordTypeOrderByCreatedAtDesc(String userId, String recordType);
    long countByUserIdAndRecordTypeAndStatus(String userId, String recordType, Enums.WorkoutStatus status);
    Optional<WorkoutRecord> findByIdAndUserId(String id, String userId);
    List<WorkoutRecord> findByUserIdAndRecordTypeAndStatusAndCompletedAtBetween(
            String userId, String recordType, Enums.WorkoutStatus status, Instant start, Instant end);
}
