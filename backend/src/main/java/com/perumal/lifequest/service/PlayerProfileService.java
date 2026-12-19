package com.perumal.lifequest.service;

import com.perumal.lifequest.common.BusinessException;
import com.perumal.lifequest.dto.RpgDtos;
import com.perumal.lifequest.model.CharacterAttribute;
import com.perumal.lifequest.model.Enums;
import com.perumal.lifequest.model.Mission;
import com.perumal.lifequest.model.PlayerProfile;
import com.perumal.lifequest.model.UserAccount;
import com.perumal.lifequest.repository.CharacterAttributeRepository;
import com.perumal.lifequest.repository.MissionCompletionRepository;
import com.perumal.lifequest.repository.MissionRepository;
import com.perumal.lifequest.repository.PlayerProfileRepository;
import com.perumal.lifequest.repository.UserAccountRepository;
import com.perumal.lifequest.repository.UserAchievementRepository;
import com.perumal.lifequest.repository.UserSkillRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class PlayerProfileService {

    private final PlayerProfileRepository profileRepository;
    private final UserAccountRepository userRepository;
    private final CharacterAttributeRepository attributeRepository;
    private final MissionRepository missionRepository;
    private final MissionCompletionRepository completionRepository;
    private final UserSkillRepository userSkillRepository;
    private final UserAchievementRepository userAchievementRepository;
    private final LevelAndClassService levelAndClassService;
    private final XpLedgerService xpLedgerService;
    private final AuditLogService auditLogService;

    public PlayerProfileService(PlayerProfileRepository profileRepository,
                                UserAccountRepository userRepository,
                                CharacterAttributeRepository attributeRepository,
                                MissionRepository missionRepository,
                                MissionCompletionRepository completionRepository,
                                UserSkillRepository userSkillRepository,
                                UserAchievementRepository userAchievementRepository,
                                LevelAndClassService levelAndClassService,
                                XpLedgerService xpLedgerService,
                                AuditLogService auditLogService) {
        this.profileRepository = profileRepository;
        this.userRepository = userRepository;
        this.attributeRepository = attributeRepository;
        this.missionRepository = missionRepository;
        this.completionRepository = completionRepository;
        this.userSkillRepository = userSkillRepository;
        this.userAchievementRepository = userAchievementRepository;
        this.levelAndClassService = levelAndClassService;
        this.xpLedgerService = xpLedgerService;
        this.auditLogService = auditLogService;
    }

    public Map<String, Object> getProfileView(String userId) {
        PlayerProfile profile = profileRepository.findByUserId(userId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Player profile not found"));
        UserAccount user = userRepository.findById(userId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "User account not found"));

        levelAndClassService.recalculateLevel(profile);

        Map<String, Object> view = new LinkedHashMap<>();
        view.put("profile", profile);
        view.put("onboardingCompleted", user.isOnboardingCompleted());
        view.put("levelProgressPercentage", levelAndClassService.levelProgressPercentage(profile));
        view.put("nextLevelReward", levelAndClassService.nextLevelReward(profile.getLevel()));
        view.put("primaryClassDisplay", profile.getPrimaryClass().getDisplayName());
        return view;
    }

    public Map<String, Object> updateOrOnboard(String userId, RpgDtos.ProfileUpdateRequest req, boolean markOnboardingComplete) {
        PlayerProfile profile = profileRepository.findByUserId(userId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Player profile not found"));
        UserAccount user = userRepository.findById(userId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "User account not found"));

        if (req.playerName() != null && !req.playerName().isBlank()) profile.setPlayerName(req.playerName().trim());
        if (req.avatarUrl() != null) profile.setAvatarUrl(req.avatarUrl().trim());
        if (req.education() != null) profile.setEducation(blankToUnknown(req.education()));
        if (req.institution() != null) profile.setInstitution(blankToUnknown(req.institution()));
        if (req.degreeSpecialization() != null) profile.setDegreeSpecialization(blankToUnknown(req.degreeSpecialization()));
        if (req.currentSemester() != null) profile.setCurrentSemester(blankToUnknown(req.currentSemester()));
        if (req.academicGoals() != null) profile.setAcademicGoals(cleanList(req.academicGoals()));
        if (req.careerGoals() != null) profile.setCareerGoals(cleanList(req.careerGoals()));
        if (req.technicalInterests() != null) profile.setTechnicalInterests(cleanList(req.technicalInterests()));
        if (req.learningGoals() != null) profile.setLearningGoals(cleanList(req.learningGoals()));
        if (req.fitnessGoals() != null) profile.setFitnessGoals(cleanList(req.fitnessGoals()));
        if (req.preferredStudyHours() != null) profile.setPreferredStudyHours(blankToUnknown(req.preferredStudyHours()));
        if (req.availableDailyMinutes() != null) profile.setAvailableDailyMinutes(req.availableDailyMinutes());
        if (req.preferredMissionDifficulty() != null) profile.setPreferredMissionDifficulty(req.preferredMissionDifficulty());
        if (req.secondarySpecializations() != null) profile.setSecondarySpecializations(cleanList(req.secondarySpecializations()));
        if (req.careerSpecialization() != null) profile.setCareerSpecialization(blankToUnknown(req.careerSpecialization()));

        if (req.primaryClass() != null) {
            profile.setPrimaryClass(req.primaryClass());
        } else {
            profile.setPrimaryClass(levelAndClassService.recommendClass(
                    profile.getTechnicalInterests(), profile.getCareerGoals(), profile.getDegreeSpecialization()));
        }

        // Historical achievements provided during onboarding remain USER_REPORTED with 0 XP until confirmed
        if (req.reportedAchievements() != null) {
            for (RpgDtos.HistoricalClaimInput claim : req.reportedAchievements()) {
                boolean exists = profile.getUserReportedAchievements().stream()
                        .anyMatch(c -> c.getTitle().equalsIgnoreCase(claim.title().trim()));
                if (!exists) {
                    PlayerProfile.HistoricalClaim entry = new PlayerProfile.HistoricalClaim();
                    entry.setId(UUID.randomUUID().toString());
                    entry.setTitle(claim.title().trim());
                    entry.setCategory(claim.category() != null && !claim.category().isBlank() ? claim.category().trim() : "GENERAL");
                    entry.setDescription(claim.description() != null ? claim.description().trim() : "");
                    entry.setEvidence(claim.evidence() != null ? claim.evidence().trim() : "Pending verification");
                    entry.setVerificationState(Enums.ClaimVerificationState.USER_REPORTED);
                    entry.setRecordedAt(Instant.now());
                    profile.getUserReportedAchievements().add(entry);
                }
            }
        }

        refreshHonestAssessmentSummary(userId, profile);
        profile.setUpdatedAt(Instant.now());
        profileRepository.save(profile);

        if (markOnboardingComplete && !user.isOnboardingCompleted()) {
            user.setOnboardingCompleted(true);
            user.setUpdatedAt(Instant.now());
            userRepository.save(user);
        }

        auditLogService.record(userId, markOnboardingComplete ? "ONBOARDING_COMPLETED" : "PROFILE_UPDATED",
                "player_profiles", profile.getId(), "Updated player profile cleanly without fabricating XP");

        return getProfileView(userId);
    }

    public Map<String, Object> confirmReportedAchievement(String userId, String claimId, RpgDtos.ConfirmClaimRequest req) {
        PlayerProfile profile = profileRepository.findByUserId(userId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Player profile not found"));

        PlayerProfile.HistoricalClaim target = profile.getUserReportedAchievements().stream()
                .filter(c -> c.getId().equals(claimId))
                .findFirst()
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Reported achievement claim not found"));

        profile.getUserReportedAchievements().remove(target);
        target.setEvidence(req.evidence().trim());
        target.setVerificationState(Enums.ClaimVerificationState.VERIFIED);
        target.setVerifiedAt(Instant.now());
        profile.getVerifiedAchievements().add(target);
        profile.setUpdatedAt(Instant.now());
        profileRepository.save(profile);

        auditLogService.record(userId, "CLAIM_VERIFIED", "player_profiles", claimId,
                "Confirmed historical achievement with evidence: " + target.getTitle());

        return getProfileView(userId);
    }

    public void refreshHonestAssessmentSummary(String userId, PlayerProfile profile) {
        List<CharacterAttribute> attrs = attributeRepository.findByUserIdOrderByAttributeKeyAsc(userId);
        List<String> strengths = new ArrayList<>();
        List<String> weaknesses = new ArrayList<>();
        long unknownCount = 0;

        for (CharacterAttribute attr : attrs) {
            if (attr.getCurrentScore() == null || attr.getStatus() == Enums.AttributeStatus.UNKNOWN) {
                unknownCount++;
            } else if (attr.getCurrentScore() >= 65) {
                strengths.add(attr.getDisplayName() + " (" + attr.getCurrentScore() + "/100, verified)");
            } else if (attr.getCurrentScore() < 50) {
                weaknesses.add(attr.getDisplayName() + " (" + attr.getCurrentScore() + "/100)");
            }
        }

        if (strengths.isEmpty()) {
            strengths.add(profile.getVerifiedAchievements().isEmpty()
                    ? "UNKNOWN — no verified high-score attributes or confirmed achievements recorded yet."
                    : "Verified historical achievements (" + profile.getVerifiedAchievements().size() + ")");
        }
        if (unknownCount == attrs.size()) {
            weaknesses.clear();
            weaknesses.add("All " + attrs.size() + " character attributes are currently UNKNOWN. Submit evidence-based assessments.");
        } else if (weaknesses.isEmpty() && unknownCount > 0) {
            weaknesses.add(unknownCount + " attribute(s) still UNKNOWN awaiting assessment evidence.");
        }

        List<String> recs = new ArrayList<>();
        if (unknownCount > 0) {
            recs.add("Assess key attributes with real project, exam, or coding evidence (" + unknownCount + " UNKNOWN).");
        }
        if (profile.getAvailableDailyMinutes() == null) {
            recs.add("Set your available daily minutes in Profile so START DAY calibrates realistic mission loads.");
        }
        if (!profile.getTechnicalInterests().isEmpty()) {
            recs.add("Begin Tier-1 Skill Tree prerequisites aligned with: " + String.join(", ", profile.getTechnicalInterests()));
        } else {
            recs.add("Add technical interests or academic goals to unlock tailored AI Game Master roadmaps.");
        }

        profile.setStrengths(strengths);
        profile.setWeaknesses(weaknesses);
        profile.setAiRecommendations(recs);
        profile.setAssessmentStatus(unknownCount < attrs.size() ? "PARTIALLY_ASSESSED" : "INITIALIZED_WITH_UNKNOWNS");
    }

    public Map<String, Object> getStats(String userId) {
        PlayerProfile profile = profileRepository.findByUserId(userId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Player profile not found"));
        levelAndClassService.recalculateLevel(profile);

        Map<String, Object> xpSummary = xpLedgerService.getSummary(userId);
        List<Mission> activeMissions = missionRepository.findByUserIdAndStatus(userId, Enums.MissionStatus.ACTIVE);
        List<Mission> availableMissions = missionRepository.findByUserIdAndStatus(userId, Enums.MissionStatus.AVAILABLE);
        long completedCount = completionRepository.findByUserIdOrderByCompletedAtDesc(userId).size();
        long skillsUnlocked = userSkillRepository.countByUserIdAndStatus(userId, Enums.SkillStatus.UNLOCKED);
        long achievementsUnlocked = userAchievementRepository.findByUserIdOrderByUnlockedAtDesc(userId).size();

        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("playerName", profile.getPlayerName());
        stats.put("avatarUrl", profile.getAvatarUrl());
        stats.put("primaryClass", profile.getPrimaryClass());
        stats.put("primaryClassDisplay", profile.getPrimaryClass().getDisplayName());
        stats.put("level", profile.getLevel());
        stats.put("rank", profile.getRank());
        stats.put("totalXp", profile.getTotalXp());
        stats.put("currentLevelXp", profile.getCurrentLevelXp());
        stats.put("xpForNextLevel", profile.getXpForNextLevel());
        stats.put("levelProgressPercentage", levelAndClassService.levelProgressPercentage(profile));
        stats.put("nextLevelReward", levelAndClassService.nextLevelReward(profile.getLevel()));
        stats.put("dailyXp", xpSummary.get("dailyXp"));
        stats.put("weeklyXp", xpSummary.get("weeklyXp"));
        stats.put("monthlyXp", xpSummary.get("monthlyXp"));
        stats.put("completedMissions", completedCount);
        stats.put("pendingMissions", activeMissions.size() + availableMissions.size());
        stats.put("activeMissionsCount", activeMissions.size());
        stats.put("currentStreak", profile.getCurrentStreak());
        stats.put("bestStreak", profile.getBestStreak());
        stats.put("skillsUnlocked", skillsUnlocked);
        stats.put("achievementsUnlocked", achievementsUnlocked);
        return stats;
    }

    private String blankToUnknown(String val) {
        if (val == null || val.isBlank()) return "UNKNOWN";
        return val.trim();
    }

    private List<String> cleanList(List<String> input) {
        return input.stream()
                .filter(s -> s != null && !s.isBlank())
                .map(String::trim)
                .distinct()
                .toList();
    }
}
