package com.perumal.lifequest.repository;

import com.perumal.lifequest.model.ScheduleActivity;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface ScheduleActivityRepository extends MongoRepository<ScheduleActivity, String> {
    List<ScheduleActivity> findByUserIdOrderByDayGroupAscStartTimeAsc(String userId);
    List<ScheduleActivity> findByUserIdAndDayGroupOrderByStartTimeAsc(String userId, String dayGroup);
    Optional<ScheduleActivity> findByIdAndUserId(String id, String userId);
    void deleteByUserIdAndIsDefaultSeedTrue(String userId);
}
