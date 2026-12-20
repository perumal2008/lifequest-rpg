package com.perumal.lifequest.service;

import com.perumal.lifequest.model.AchievementCatalog;
import com.perumal.lifequest.model.Enums;
import com.perumal.lifequest.model.PlayerProfile;
import com.perumal.lifequest.model.SkillCatalog;
import com.perumal.lifequest.model.UserAchievement;
import com.perumal.lifequest.model.UserSkill;
import com.perumal.lifequest.model.WorkoutRecord;
import com.perumal.lifequest.model.XpTransaction;
import com.perumal.lifequest.repository.AchievementCatalogRepository;
import com.perumal.lifequest.repository.MissionCompletionRepository;
import com.perumal.lifequest.repository.PlayerProfileRepository;
import com.perumal.lifequest.repository.SkillCatalogRepository;
import com.perumal.lifequest.repository.UserAchievementRepository;
import com.perumal.lifequest.repository.UserSkillRepository;
import com.perumal.lifequest.repository.WorkoutRecordRepository;
import com.perumal.lifequest.repository.XpTransactionRepository;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class AchievementService {

    private final AchievementCatalogRepository catalogRepository;
    private final UserAchievementRepository userAchievementRepository;
    private final MissionCompletionRepository missionCompletionRepository;
    private final XpTransactionRepository xpTransactionRepository;
    private final UserSkillRepository userSkillRepository;
    private final SkillCatalogRepository skillCatalogRepository;
    private final WorkoutRecordRepository workoutRepository;
    private final PlayerProfileRepository profileRepository;
    private final NotificationService notificationService;

    public AchievementService(AchievementCatalogRepository catalogRepository,
                              UserAchievementRepository userAchievementRepository,
                              MissionCompletionRepository missionCompletionRepository,
                              XpTransactionRepository xpTransactionRepository,
                              UserSkillRepository userSkillRepository,
                              SkillCatalogRepository skillCatalogRepository,
                              WorkoutRecordRepository workoutRepository,
                              PlayerProfileRepository profileRepository,
                              NotificationService notificationService) {
        this.catalogRepository = catalogRepository;
        this.userAchievementRepository = userAchievementRepository;
        this.missionCompletionRepository = missionCompletionRepository;
        this.xpTransactionRepository = xpTransactionRepository;
        this.userSkillRepository = userSkillRepository;
        this.skillCatalogRepository = skillCatalogRepository;
        this.workoutRepository = workoutRepository;
        this.profileRepository = profileRepository;
        this.notificationService = notificationService;
    }

    private static final long CATALOG_TTL_MS = 300_000L;
    private volatile List<AchievementCatalog> cachedCatalog = List.of();
    private volatile long catalogCachedAt = 0L;
    private volatile List<SkillCatalog> cachedSkills = List.of();
    private volatile long skillsCachedAt = 0L;

    private List<AchievementCatalog> getCatalog() {
        long now = System.currentTimeMillis();
        List<AchievementCatalog> snap = cachedCatalog;
        if (snap.isEmpty() || (now - catalogCachedAt) > CATALOG_TTL_MS) {
            snap = catalogRepository.findAll();
            cachedCatalog = snap;
            catalogCachedAt = now;
        }
        return snap;
    }

    private List<SkillCatalog> getSkillsCatalog() {
        long now = System.currentTimeMillis();
        List<SkillCatalog> snap = cachedSkills;
        if (snap.isEmpty() || (now - skillsCachedAt) > CATALOG_TTL_MS) {
            snap = skillCatalogRepository.findAll();
            cachedSkills = snap;
            skillsCachedAt = now;
        }
        return snap;
    }

    public List<UserAchievement> evaluateAndUnlock(String userId) {
        List<AchievementCatalog> catalog = getCatalog();
        PlayerProfile profile = profileRepository.findByUserId(userId).orElse(null);
        if (profile == null) return List.of();

        long missionsDone = missionCompletionRepository.countByUserId(userId);
        List<XpTransaction> txs = xpTransactionRepository.findByUserIdOrderByCompletionTimestampDesc(userId);
        List<UserSkill> unlockedSkills = userSkillRepository.findByUserId(userId).stream()
                .filter(s -> s.getStatus() == Enums.SkillStatus.UNLOCKED)
                .toList();
        List<SkillCatalog> allSkills = getSkillsCatalog();
        Set<String> aiSkillCodes = allSkills.stream()
                .filter(s -> s.getTreeCategory() == Enums.SkillTreeCategory.AI_ML_LLMS)
                .map(SkillCatalog::getCode)
                .collect(Collectors.toSet());
        Set<String> commSkillCodes = allSkills.stream()
                .filter(s -> s.getTreeCategory() == Enums.SkillTreeCategory.COMMUNICATION)
                .map(SkillCatalog::getCode)
                .collect(Collectors.toSet());
        long workoutsDone = workoutRepository.countByUserIdAndRecordTypeAndStatus(
                userId, "WORKOUT_MISSION", Enums.WorkoutStatus.COMPLETED);

        Set<String> alreadyUnlocked = userAchievementRepository.findByUserIdOrderByUnlockedAtDesc(userId)
                .stream()
                .map(UserAchievement::getAchievementCode)
                .collect(Collectors.toSet());

        List<UserAchievement> newlyUnlocked = new ArrayList<>();
        for (AchievementCatalog item : catalog) {
            if (alreadyUnlocked.contains(item.getCode())) {
                continue;
            }
            String evidence = checkCondition(item, profile, missionsDone, txs, unlockedSkills, aiSkillCodes, commSkillCodes, workoutsDone);
            if (evidence != null) {
                UserAchievement ua = new UserAchievement();
                ua.setUserId(userId);
                ua.setAchievementCode(item.getCode());
                ua.setAchievementName(item.getName());
                ua.setDescription(item.getDescription());
                ua.setCategory(item.getCategory());
                ua.setRarity(item.getRarity());
                ua.setIcon(item.getIcon());
                ua.setEvidence(evidence);
                ua.setUnlockedAt(Instant.now());
                userAchievementRepository.save(ua);
                alreadyUnlocked.add(item.getCode());
                newlyUnlocked.add(ua);

                notificationService.notifyIfEnabled(
                        userId,
                        Enums.NotificationType.ACHIEVEMENT_UNLOCK,
                        "Achievement Unlocked: " + item.getName(),
                        item.getDescription() + " (" + item.getRarity() + ")",
                        "/achievements"
                );
            }
        }
        return newlyUnlocked;
    }

    private String checkCondition(AchievementCatalog item,
                                  PlayerProfile profile,
                                  long missionsDone,
                                  List<XpTransaction> txs,
                                  List<UserSkill> unlockedSkills,
                                  Set<String> aiSkillCodes,
                                  Set<String> commSkillCodes,
                                  long workoutsDone) {
        long threshold = item.getConditionThreshold();
        return switch (item.getConditionType()) {
            case "MISSIONS_COMPLETED" -> missionsDone >= threshold
                    ? "Verified " + missionsDone + " completed mission(s)" : null;
            case "CATEGORY_STUDY" -> {
                long count = txs.stream().filter(t -> t.getActivityCategory() == Enums.ActivityCategory.STUDY
                        || t.getActivityCategory() == Enums.ActivityCategory.ASSIGNMENT
                        || t.getActivityCategory() == Enums.ActivityCategory.BOOK_NOTES).count();
                yield count >= threshold ? "Verified " + count + " study/academic XP records" : null;
            }
            case "CATEGORY_PROGRAMMING" -> {
                long count = txs.stream().filter(t -> t.getActivityCategory() == Enums.ActivityCategory.PROGRAMMING).count();
                yield count >= threshold ? "Verified " + count + " programming challenge records" : null;
            }
            case "CATEGORY_PROJECT" -> {
                long count = txs.stream().filter(t -> t.getActivityCategory() == Enums.ActivityCategory.PROJECT).count();
                yield count >= threshold ? "Verified " + count + " project milestone records" : null;
            }
            case "CATEGORY_CYBERSECURITY" -> {
                long count = txs.stream().filter(t -> t.getActivityCategory() == Enums.ActivityCategory.CYBERSECURITY).count();
                yield count >= threshold ? "Verified " + count + " cybersecurity lab records" : null;
            }
            case "AI_SKILLS_UNLOCKED" -> {
                long count = unlockedSkills.stream().filter(s -> aiSkillCodes.contains(s.getSkillCode())).count();
                yield count >= threshold ? "Unlocked " + count + " verified AI/ML skill(s)" : null;
            }
            case "CATEGORY_CAREER" -> {
                long count = txs.stream().filter(t -> t.getActivityCategory() == Enums.ActivityCategory.CAREER
                        || t.getActivityCategory() == Enums.ActivityCategory.INTERVIEW).count();
                yield count >= threshold ? "Verified " + count + " career/interview activity records" : null;
            }
            case "CATEGORY_COMMUNICATION" -> {
                long count = txs.stream().filter(t -> t.getActivityCategory() == Enums.ActivityCategory.PRESENTATION).count()
                        + unlockedSkills.stream().filter(s -> commSkillCodes.contains(s.getSkillCode())).count();
                yield count >= threshold ? "Verified communication/presentation achievement" : null;
            }
            case "WORKOUTS_COMPLETED" -> workoutsDone >= threshold
                    ? "Verified " + workoutsDone + " readiness-matched workouts completed" : null;
            case "STREAK_DAYS" -> profile.getBestStreak() >= threshold
                    ? "Reached " + profile.getBestStreak() + "-day active streak" : null;
            case "LEVEL_REACHED" -> profile.getLevel() >= threshold
                    ? "Reached Level " + profile.getLevel() + " (" + profile.getRank() + ")" : null;
            case "SKILLS_UNLOCKED" -> unlockedSkills.size() >= threshold
                    ? "Unlocked " + unlockedSkills.size() + " verified skills" : null;
            default -> null;
        };
    }

    public List<Map<String, Object>> getAllForUser(String userId) {
        List<AchievementCatalog> catalog = getCatalog();
        Map<String, UserAchievement> unlockedMap = userAchievementRepository.findByUserIdOrderByUnlockedAtDesc(userId)
                .stream()
                .collect(Collectors.toMap(UserAchievement::getAchievementCode, u -> u, (a, b) -> a));

        List<Map<String, Object>> result = new ArrayList<>();
        for (AchievementCatalog item : catalog) {
            UserAchievement ua = unlockedMap.get(item.getCode());
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("code", item.getCode());
            row.put("name", item.getName());
            row.put("description", item.getDescription());
            row.put("category", item.getCategory());
            row.put("rarity", item.getRarity());
            row.put("icon", item.getIcon());
            row.put("unlockCondition", item.getUnlockCondition());
            row.put("unlocked", ua != null);
            row.put("unlockedAt", ua != null ? ua.getUnlockedAt() : null);
            row.put("evidence", ua != null ? ua.getEvidence() : null);
            result.add(row);
        }
        return result;
    }
}
