package com.perumal.lifequest.repository;

import com.perumal.lifequest.model.ScheduleCompletion;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface ScheduleCompletionRepository extends MongoRepository<ScheduleCompletion, String> {
    Optional<ScheduleCompletion> findByUserIdAndActivityIdAndOccurrenceDate(String userId, String activityId, String occurrenceDate);
    List<ScheduleCompletion> findByUserIdAndOccurrenceDate(String userId, String occurrenceDate);
    List<ScheduleCompletion> findByUserIdAndOccurrenceDateBetween(String userId, String startDate, String endDate);
}
