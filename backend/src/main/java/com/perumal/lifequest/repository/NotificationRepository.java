package com.perumal.lifequest.repository;

import com.perumal.lifequest.model.NotificationRecord;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface NotificationRepository extends MongoRepository<NotificationRecord, String> {
    List<NotificationRecord> findByUserIdOrderByCreatedAtDesc(String userId);
    long countByUserIdAndReadFalse(String userId);
    Optional<NotificationRecord> findByIdAndUserId(String id, String userId);
}
