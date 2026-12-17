package com.perumal.lifequest.repository;

import com.perumal.lifequest.model.MonthlyReport;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface MonthlyReportRepository extends MongoRepository<MonthlyReport, String> {
    Optional<MonthlyReport> findByUserIdAndMonthKey(String userId, String monthKey);
    List<MonthlyReport> findByUserIdOrderByMonthKeyDesc(String userId);
}
