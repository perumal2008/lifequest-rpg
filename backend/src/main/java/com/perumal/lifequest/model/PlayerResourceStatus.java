package com.perumal.lifequest.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Document(collection = "player_resources")
public class PlayerResourceStatus {

    @Id
    private String id;

    @Indexed(unique = true)
    private String userId;

    // Optional self-reported inputs (0-100)
    private Integer sleepQuality;
    private Integer perceivedEnergy;
    private Integer stressLevel;
    private Integer physicalFatigue;
    private Integer recoveryFeeling;
    private Integer studyFocus;

    // Transparently calculated gamified indicators (0-100 or null when unassessed; NOT medical measurements)
    private Integer hp;
    private Integer mp;
    private Integer stamina;
    private Integer energy;
    private Integer focus;

    private String note;
    private Instant updatedAt;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }
    public Integer getSleepQuality() { return sleepQuality; }
    public void setSleepQuality(Integer sleepQuality) { this.sleepQuality = sleepQuality; }
    public Integer getPerceivedEnergy() { return perceivedEnergy; }
    public void setPerceivedEnergy(Integer perceivedEnergy) { this.perceivedEnergy = perceivedEnergy; }
    public Integer getStressLevel() { return stressLevel; }
    public void setStressLevel(Integer stressLevel) { this.stressLevel = stressLevel; }
    public Integer getPhysicalFatigue() { return physicalFatigue; }
    public void setPhysicalFatigue(Integer physicalFatigue) { this.physicalFatigue = physicalFatigue; }
    public Integer getRecoveryFeeling() { return recoveryFeeling; }
    public void setRecoveryFeeling(Integer recoveryFeeling) { this.recoveryFeeling = recoveryFeeling; }
    public Integer getStudyFocus() { return studyFocus; }
    public void setStudyFocus(Integer studyFocus) { this.studyFocus = studyFocus; }
    public Integer getHp() { return hp; }
    public void setHp(Integer hp) { this.hp = hp; }
    public Integer getMp() { return mp; }
    public void setMp(Integer mp) { this.mp = mp; }
    public Integer getStamina() { return stamina; }
    public void setStamina(Integer stamina) { this.stamina = stamina; }
    public Integer getEnergy() { return energy; }
    public void setEnergy(Integer energy) { this.energy = energy; }
    public Integer getFocus() { return focus; }
    public void setFocus(Integer focus) { this.focus = focus; }
    public String getNote() { return note; }
    public void setNote(String note) { this.note = note; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
