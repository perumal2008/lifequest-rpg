package com.perumal.lifequest.repository;

import com.perumal.lifequest.model.GovJobRecord;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface GovJobRepository extends MongoRepository<GovJobRecord, String> {
    List<GovJobRecord> findByUserIdOrderByUpdatedAtDesc(String userId);
    Optional<GovJobRecord> findByIdAndUserId(String id, String userId);
}
