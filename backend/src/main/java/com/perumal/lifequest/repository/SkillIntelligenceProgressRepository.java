package com.perumal.lifequest.repository;

import com.perumal.lifequest.model.SkillIntelligenceProgress;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface SkillIntelligenceProgressRepository extends MongoRepository<SkillIntelligenceProgress, String> {
    Optional<SkillIntelligenceProgress> findByUserIdAndSkillKey(String userId, String skillKey);
    List<SkillIntelligenceProgress> findByUserId(String userId);
}
