package com.perumal.lifequest.repository;

import com.perumal.lifequest.model.PushDeliveryLog;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface PushDeliveryLogRepository extends MongoRepository<PushDeliveryLog, String> {
    boolean existsByIdempotencyKey(String idempotencyKey);
    List<PushDeliveryLog> findTop20ByUserIdOrderByAttemptedAtDesc(String userId);
}
