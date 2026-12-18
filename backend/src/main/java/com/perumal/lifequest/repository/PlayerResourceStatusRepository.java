package com.perumal.lifequest.repository;

import com.perumal.lifequest.model.PlayerResourceStatus;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Optional;

public interface PlayerResourceStatusRepository extends MongoRepository<PlayerResourceStatus, String> {
    Optional<PlayerResourceStatus> findByUserId(String userId);
}
