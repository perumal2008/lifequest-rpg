package com.perumal.lifequest.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Document(collection = "user_achievements")
@CompoundIndex(name = "user_achievement_unique", def = "{'userId': 1, 'achievementCode': 1}", unique = true)
public class UserAchievement {
    @Id
    private String id;

    private String userId;
    private String achievementCode;
    private String achievementName;
    private String description;
    private Enums.AchievementCategory category;
    private Enums.AchievementRarity rarity;
    private String icon;
    private String evidence;
    private Instant unlockedAt;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }
    public String getAchievementCode() { return achievementCode; }
    public void setAchievementCode(String achievementCode) { this.achievementCode = achievementCode; }
    public String getAchievementName() { return achievementName; }
    public void setAchievementName(String achievementName) { this.achievementName = achievementName; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public Enums.AchievementCategory getCategory() { return category; }
    public void setCategory(Enums.AchievementCategory category) { this.category = category; }
    public Enums.AchievementRarity getRarity() { return rarity; }
    public void setRarity(Enums.AchievementRarity rarity) { this.rarity = rarity; }
    public String getIcon() { return icon; }
    public void setIcon(String icon) { this.icon = icon; }
    public String getEvidence() { return evidence; }
    public void setEvidence(String evidence) { this.evidence = evidence; }
    public Instant getUnlockedAt() { return unlockedAt; }
    public void setUnlockedAt(Instant unlockedAt) { this.unlockedAt = unlockedAt; }
}
