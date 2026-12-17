package com.perumal.lifequest.repository;

import com.perumal.lifequest.model.SkillCatalog;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface SkillCatalogRepository extends MongoRepository<SkillCatalog, String> {
    Optional<SkillCatalog> findByCode(String code);
    List<SkillCatalog> findAllByOrderByTreeCategoryAscTierAsc();
}
