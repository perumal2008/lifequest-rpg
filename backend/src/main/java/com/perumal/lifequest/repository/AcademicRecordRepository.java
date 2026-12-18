package com.perumal.lifequest.repository;

import com.perumal.lifequest.model.AcademicRecord;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Optional;

public interface AcademicRecordRepository extends MongoRepository<AcademicRecord, String> {
    Optional<AcademicRecord> findByUserId(String userId);
}
