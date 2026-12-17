package com.perumal.lifequest.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "achievements")
public class AchievementCatalog {
    @Id
    private String id;

    @Indexed(unique = true)
    private String code;

    private String name;
    private String description;
    private Enums.AchievementCategory category;
    private String icon;
    private Enums.AchievementRarity rarity;
    private String unlockCondition;
    private String conditionType;
    private long conditionThreshold;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public Enums.AchievementCategory getCategory() { return category; }
    public void setCategory(Enums.AchievementCategory category) { this.category = category; }
    public String getIcon() { return icon; }
    public void setIcon(String icon) { this.icon = icon; }
    public Enums.AchievementRarity getRarity() { return rarity; }
    public void setRarity(Enums.AchievementRarity rarity) { this.rarity = rarity; }
    public String getUnlockCondition() { return unlockCondition; }
    public void setUnlockCondition(String unlockCondition) { this.unlockCondition = unlockCondition; }
    public String getConditionType() { return conditionType; }
    public void setConditionType(String conditionType) { this.conditionType = conditionType; }
    public long getConditionThreshold() { return conditionThreshold; }
    public void setConditionThreshold(long conditionThreshold) { this.conditionThreshold = conditionThreshold; }
}
