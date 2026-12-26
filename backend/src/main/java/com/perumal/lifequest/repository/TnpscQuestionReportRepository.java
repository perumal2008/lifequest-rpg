package com.perumal.lifequest.repository;

import com.perumal.lifequest.model.TnpscQuestionReport;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface TnpscQuestionReportRepository extends MongoRepository<TnpscQuestionReport, String> {
    List<TnpscQuestionReport> findByUserIdOrderByCreatedAtDesc(String userId);
}
