package com.perumal.lifequest.repository;

import com.perumal.lifequest.model.DailyLog;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface DailyLogRepository extends MongoRepository<DailyLog, String> {
    Optional<DailyLog> findByUserIdAndLogDate(String userId, LocalDate logDate);
    List<DailyLog> findByUserIdAndLogDateBetweenOrderByLogDateAsc(String userId, LocalDate start, LocalDate end);
    List<DailyLog> findByUserIdOrderByLogDateDesc(String userId);
}
