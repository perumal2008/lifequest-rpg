package com.perumal.lifequest.service;

import com.perumal.lifequest.config.AppProperties;
import com.perumal.lifequest.model.Enums;
import com.perumal.lifequest.model.PlayerProfile;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Locale;

@Service
public class LevelAndClassService {

    private final AppProperties appProperties;

    public LevelAndClassService(AppProperties appProperties) {
        this.appProperties = appProperties;
    }

    public void recalculateLevel(PlayerProfile profile) {
        long base = Math.max(100L, appProperties.getRpg().getBaseXpPerLevel());
        long step = Math.max(0L, appProperties.getRpg().getLevelStepIncrement());

        long remaining = Math.max(0L, profile.getTotalXp());
        int level = 1;
        long thresholdForCurrent = base;

        while (remaining >= thresholdForCurrent) {
            remaining -= thresholdForCurrent;
            level++;
            thresholdForCurrent = base + (step * (level - 1L));
        }

        profile.setLevel(level);
        profile.setRank(resolveRank(level));
        profile.setCurrentLevelXp(remaining);
        profile.setXpForNextLevel(thresholdForCurrent);
    }

    public String resolveRank(int level) {
        if (level <= 5) return "Beginner";
        if (level <= 10) return "Learner";
        if (level <= 20) return "Skilled";
        if (level <= 30) return "Advanced";
        if (level <= 40) return "Expert";
        if (level <= 50) return "Master";
        return "Elite";
    }

    public double levelProgressPercentage(PlayerProfile profile) {
        if (profile.getXpForNextLevel() <= 0) return 0.0;
        return Math.min(100.0, Math.round((profile.getCurrentLevelXp() * 1000.0) / profile.getXpForNextLevel()) / 10.0);
    }

    public String nextLevelReward(int currentLevel) {
        int next = currentLevel + 1;
        String nextRank = resolveRank(next);
        if (!nextRank.equals(resolveRank(currentLevel))) {
            return "Rank Ascension to " + nextRank + " + Boss Battle Readiness";
        }
        return "Level " + next + " Mastery Seal + Advanced Mission Access";
    }

    public Enums.PlayerClass recommendClass(List<String> interests, List<String> careerGoals, String degree) {
        String combined = (String.join(" ", interests == null ? List.of() : interests) + " "
                + String.join(" ", careerGoals == null ? List.of() : careerGoals) + " "
                + (degree == null ? "" : degree)).toLowerCase(Locale.ROOT);

        if (combined.contains("cyber") || combined.contains("security") || combined.contains("ctf")) {
            return Enums.PlayerClass.CYBERSECURITY_APPRENTICE;
        }
        if (combined.contains("ai") || combined.contains("machine learning") || combined.contains("llm") || combined.contains("ml")) {
            return Enums.PlayerClass.AI_ENGINEER_IN_TRAINING;
        }
        if (combined.contains("full-stack") || combined.contains("fullstack") || combined.contains("react") || combined.contains("spring")) {
            return Enums.PlayerClass.FULL_STACK_DEVELOPER;
        }
        if (combined.contains("software") || combined.contains("developer") || combined.contains("coding")) {
            return Enums.PlayerClass.SOFTWARE_ENGINEER;
        }
        if (combined.contains("research") || combined.contains("exam") || combined.contains("gpa") || combined.contains("academic")) {
            return Enums.PlayerClass.SCHOLAR;
        }
        if (combined.contains("habit") || combined.contains("productivity") || combined.contains("discipline")) {
            return Enums.PlayerClass.PRODUCTIVITY_STRATEGIST;
        }
        return Enums.PlayerClass.BALANCED_SPECIALIST;
    }
}
