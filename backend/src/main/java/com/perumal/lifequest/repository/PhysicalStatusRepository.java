package com.perumal.lifequest.repository;

import com.perumal.lifequest.model.PhysicalStatusRecord;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Optional;

public interface PhysicalStatusRepository extends MongoRepository<PhysicalStatusRecord, String> {
    Optional<PhysicalStatusRecord> findByUserId(String userId);
}
