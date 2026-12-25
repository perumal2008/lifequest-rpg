package com.perumal.lifequest.repository;

import com.perumal.lifequest.model.PushSubscriptionRecord;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface PushSubscriptionRepository extends MongoRepository<PushSubscriptionRecord, String> {
    List<PushSubscriptionRecord> findByUserIdAndActiveTrue(String userId);
    List<PushSubscriptionRecord> findByUserId(String userId);
    Optional<PushSubscriptionRecord> findByUserIdAndEndpoint(String userId, String endpoint);
    List<PushSubscriptionRecord> findByActiveTrue();
}
