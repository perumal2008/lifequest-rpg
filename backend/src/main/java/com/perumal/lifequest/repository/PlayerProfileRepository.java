package com.perumal.lifequest.repository;

import com.perumal.lifequest.model.PlayerProfile;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Optional;

public interface PlayerProfileRepository extends MongoRepository<PlayerProfile, String> {
    Optional<PlayerProfile> findByUserId(String userId);
}
