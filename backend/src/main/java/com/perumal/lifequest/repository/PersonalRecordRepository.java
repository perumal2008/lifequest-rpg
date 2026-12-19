package com.perumal.lifequest.repository;

import com.perumal.lifequest.model.PersonalRecord;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface PersonalRecordRepository extends MongoRepository<PersonalRecord, String> {
    List<PersonalRecord> findByUserIdOrderByAchievedAtDesc(String userId);
    Optional<PersonalRecord> findByUserIdAndExerciseKey(String userId, String exerciseKey);
}
