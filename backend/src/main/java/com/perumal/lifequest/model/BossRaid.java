package com.perumal.lifequest.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Document(collection = "boss_raids")
@CompoundIndexes({
    @CompoundIndex(name = "boss_user_template_cycle_unique", def = "{'userId': 1, 'templateCode': 1, 'cycleKey': 1}", unique = true),
    @CompoundIndex(name = "boss_user_status_idx", def = "{'userId': 1, 'status': 1, 'updatedAt': -1}"),
    @CompoundIndex(name = "boss_user_defeated_idx", def = "{'userId': 1, 'status': 1, 'defeatedAt': -1}")
})
public class BossRaid {

    @Id
    private String id;
    private String userId;
    private String templateCode;
    /** ACADEMIC, PROGRAMMING, CYBERSECURITY, FITNESS, GOV_EXAM */
    private String category;
    /** DAILY or WEEKLY */
    private String cadence;
    /** IST cycle key e.g. 2026-12-20 or 2026-W51 */
    private String cycleKey;

    private String title;
    private String bossName;
    private String subtitle;
    private String description;
    private String rankLabel;
    private String artUrl;
    private int difficultyLevel;

    private int maxHp;
    private int currentHp;
    private long rewardXp;
    private String rewardTitle;
    private String rewardSummary;

    /** AVAILABLE, ACTIVE, DEFEATED */
    private String status = "AVAILABLE";
    private List<Objective> objectives = new ArrayList<>();

    private Instant acceptedAt;
    private Instant defeatedAt;
    private long xpAwarded;
    private String rewardTransactionUid;
    private Instant createdAt;
    private Instant updatedAt;

    public static class Objective {
        private String key;
        private String title;
        private String description;
        private int damage;
        private boolean completed = false;
        private Instant completedAt;
        private String evidence;

        public Objective() {}

        public Objective(String key, String title, String description, int damage) {
            this.key = key;
            this.title = title;
            this.description = description;
            this.damage = damage;
        }

        public String getKey() { return key; }
        public void setKey(String key) { this.key = key; }
        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
        public int getDamage() { return damage; }
        public void setDamage(int damage) { this.damage = damage; }
        public boolean isCompleted() { return completed; }
        public void setCompleted(boolean completed) { this.completed = completed; }
        public Instant getCompletedAt() { return completedAt; }
        public void setCompletedAt(Instant completedAt) { this.completedAt = completedAt; }
        public String getEvidence() { return evidence; }
        public void setEvidence(String evidence) { this.evidence = evidence; }
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }
    public String getTemplateCode() { return templateCode; }
    public void setTemplateCode(String templateCode) { this.templateCode = templateCode; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public String getCadence() { return cadence; }
    public void setCadence(String cadence) { this.cadence = cadence; }
    public String getCycleKey() { return cycleKey; }
    public void setCycleKey(String cycleKey) { this.cycleKey = cycleKey; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getBossName() { return bossName; }
    public void setBossName(String bossName) { this.bossName = bossName; }
    public String getSubtitle() { return subtitle; }
    public void setSubtitle(String subtitle) { this.subtitle = subtitle; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getRankLabel() { return rankLabel; }
    public void setRankLabel(String rankLabel) { this.rankLabel = rankLabel; }
    public String getArtUrl() { return artUrl; }
    public void setArtUrl(String artUrl) { this.artUrl = artUrl; }
    public int getDifficultyLevel() { return difficultyLevel; }
    public void setDifficultyLevel(int difficultyLevel) { this.difficultyLevel = difficultyLevel; }
    public int getMaxHp() { return maxHp; }
    public void setMaxHp(int maxHp) { this.maxHp = maxHp; }
    public int getCurrentHp() { return currentHp; }
    public void setCurrentHp(int currentHp) { this.currentHp = currentHp; }
    public long getRewardXp() { return rewardXp; }
    public void setRewardXp(long rewardXp) { this.rewardXp = rewardXp; }
    public String getRewardTitle() { return rewardTitle; }
    public void setRewardTitle(String rewardTitle) { this.rewardTitle = rewardTitle; }
    public String getRewardSummary() { return rewardSummary; }
    public void setRewardSummary(String rewardSummary) { this.rewardSummary = rewardSummary; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public List<Objective> getObjectives() { return objectives; }
    public void setObjectives(List<Objective> objectives) { this.objectives = objectives; }
    public Instant getAcceptedAt() { return acceptedAt; }
    public void setAcceptedAt(Instant acceptedAt) { this.acceptedAt = acceptedAt; }
    public Instant getDefeatedAt() { return defeatedAt; }
    public void setDefeatedAt(Instant defeatedAt) { this.defeatedAt = defeatedAt; }
    public long getXpAwarded() { return xpAwarded; }
    public void setXpAwarded(long xpAwarded) { this.xpAwarded = xpAwarded; }
    public String getRewardTransactionUid() { return rewardTransactionUid; }
    public void setRewardTransactionUid(String rewardTransactionUid) { this.rewardTransactionUid = rewardTransactionUid; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
