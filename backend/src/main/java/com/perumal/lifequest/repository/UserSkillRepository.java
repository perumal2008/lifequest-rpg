package com.perumal.lifequest.repository;

import com.perumal.lifequest.model.Enums;
import com.perumal.lifequest.model.UserSkill;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface UserSkillRepository extends MongoRepository<UserSkill, String> {
    List<UserSkill> findByUserId(String userId);
    Optional<UserSkill> findByUserIdAndSkillCode(String userId, String skillCode);
    long countByUserIdAndStatus(String userId, Enums.SkillStatus status);
    List<UserSkill> findByUserIdAndUnlockedAtBetween(String userId, Instant start, Instant end);
}
