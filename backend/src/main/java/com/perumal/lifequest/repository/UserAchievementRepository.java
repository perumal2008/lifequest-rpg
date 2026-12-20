package com.perumal.lifequest.repository;

import com.perumal.lifequest.model.UserAchievement;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.time.Instant;
import java.util.List;

public interface UserAchievementRepository extends MongoRepository<UserAchievement, String> {
    List<UserAchievement> findByUserIdOrderByUnlockedAtDesc(String userId);
    long countByUserId(String userId);
    boolean existsByUserIdAndAchievementCode(String userId, String achievementCode);
    List<UserAchievement> findByUserIdAndUnlockedAtBetween(String userId, Instant start, Instant end);
}
