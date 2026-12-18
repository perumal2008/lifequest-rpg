package com.perumal.lifequest.repository;

import com.perumal.lifequest.model.GovExamRecord;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface GovExamRepository extends MongoRepository<GovExamRecord, String> {
    List<GovExamRecord> findByUserIdOrderByUpdatedAtDesc(String userId);
    Optional<GovExamRecord> findByIdAndUserId(String id, String userId);
}
