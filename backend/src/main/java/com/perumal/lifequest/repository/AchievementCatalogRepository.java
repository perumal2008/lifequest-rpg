package com.perumal.lifequest.repository;

import com.perumal.lifequest.model.AchievementCatalog;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Optional;

public interface AchievementCatalogRepository extends MongoRepository<AchievementCatalog, String> {
    Optional<AchievementCatalog> findByCode(String code);
}
