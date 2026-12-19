package com.perumal.lifequest.repository;

import com.perumal.lifequest.model.PhysicalProgressState;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Optional;

public interface PhysicalProgressStateRepository extends MongoRepository<PhysicalProgressState, String> {
    Optional<PhysicalProgressState> findByUserId(String userId);
}
