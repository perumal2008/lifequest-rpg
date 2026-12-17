package com.perumal.lifequest.repository;

import com.perumal.lifequest.model.WeeklyReport;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface WeeklyReportRepository extends MongoRepository<WeeklyReport, String> {
    Optional<WeeklyReport> findByUserIdAndWeekStartDate(String userId, LocalDate weekStartDate);
    List<WeeklyReport> findByUserIdOrderByWeekStartDateDesc(String userId);
}
