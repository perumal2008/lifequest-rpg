package com.perumal.lifequest.service;

import com.perumal.lifequest.common.BusinessException;
import com.perumal.lifequest.model.BossRaid;
import com.perumal.lifequest.model.Enums;
import com.perumal.lifequest.model.PlayerProfile;
import com.perumal.lifequest.model.XpTransaction;
import com.perumal.lifequest.repository.BossRaidRepository;
import com.perumal.lifequest.repository.PlayerProfileRepository;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.WeekFields;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Service
public class BossRaidService {

    private static final ZoneId IST = ZoneId.of("Asia/Kolkata");

    private record ObjectiveTemplate(String key, String title, String description, int weight) {}
    private record BossTemplate(
            String code,
            String category,
            String cadence,
            String bossName,
            String title,
            String subtitle,
            String description,
            String artUrl,
            String rewardTitle,
            int baseHp,
            long baseXp,
            List<ObjectiveTemplate> objectives
    ) {}

    private static final List<BossTemplate> TEMPLATES = List.of(
            // --- ACADEMIC ---
            new BossTemplate(
                    "ACAD_DAILY", "ACADEMIC", "DAILY",
                    "Astral Archmage", "Academic Citadel Skirmish", "Scholar Trial",
                    "Break through the Archmage's ward using real revision and solved problems.",
                    "/art/bosses/boss-academic.jpg", "Arcane Scholar Seal", 300, 45L,
                    List.of(
                            new ObjectiveTemplate("revise_topic", "Complete Focused Revision", "Revise one core subject unit with written summary notes.", 100),
                            new ObjectiveTemplate("solve_problems", "Solve Practice Problems", "Solve at least 5 textbook or exam-style problems.", 120),
                            new ObjectiveTemplate("self_quiz", "Quick Recall Check", "Close notes and test recall on key formulas or definitions.", 80)
                    )
            ),
            new BossTemplate(
                    "ACAD_WEEKLY", "ACADEMIC", "WEEKLY",
                    "Astral Archmage Sovereign", "Grand Library Raid", "Weekly Academic Boss",
                    "Defeat the Sovereign across a full week of revision, problems, and mock testing.",
                    "/art/bosses/boss-academic.jpg", "Archmage Bane Crest", 600, 110L,
                    List.of(
                            new ObjectiveTemplate("unit_revision", "Complete Subject Unit Revision", "Finish revision notes for a full chapter or syllabus unit.", 180),
                            new ObjectiveTemplate("problem_set", "Solve 20+ Practice Problems", "Document solved questions and correct mistakes.", 200),
                            new ObjectiveTemplate("mock_test", "Complete Timed Mock Test", "Score and review one timed academic or subject mock test.", 220)
                    )
            ),
            // --- PROGRAMMING ---
            new BossTemplate(
                    "PROG_DAILY", "PROGRAMMING", "DAILY",
                    "Shadow Construct", "Logic Core Breach", "Developer Trial",
                    "Dismantle the cybernetic golem through clean code and verified problem solving.",
                    "/art/bosses/boss-programming.jpg", "Circuit Breaker Sigil", 300, 50L,
                    List.of(
                            new ObjectiveTemplate("solve_algo", "Solve Coding Problems", "Solve 1–2 algorithmic or language problems and explain complexity.", 120),
                            new ObjectiveTemplate("build_feature", "Ship Small Code Change", "Implement a working function, component, or bug fix.", 110),
                            new ObjectiveTemplate("review_verify", "Test & Verify Output", "Run tests or verify edge cases before closing.", 70)
                    )
            ),
            new BossTemplate(
                    "PROG_WEEKLY", "PROGRAMMING", "WEEKLY",
                    "Shadow Construct Prime", "Citadel Compiler Raid", "Weekly Programming Boss",
                    "Overcome the Prime Construct by shipping meaningful features and solving hard challenges.",
                    "/art/bosses/boss-programming.jpg", "Master Architect Relic", 600, 120L,
                    List.of(
                            new ObjectiveTemplate("algo_sprint", "Solve 6+ Coding Challenges", "Complete a weekly coding problem sprint across core patterns.", 180),
                            new ObjectiveTemplate("project_feature", "Build Project Feature", "Deliver one verified end-to-end feature in a real repo/project.", 240),
                            new ObjectiveTemplate("refactor_test", "Refactor & Pass Tests", "Clean up code quality and confirm automated/manual tests pass.", 180)
                    )
            ),
            // --- CYBERSECURITY ---
            new BossTemplate(
                    "CYBER_DAILY", "CYBERSECURITY", "DAILY",
                    "Firewall Sovereign", "Zero-Trust Gate Trial", "Security Trial",
                    "Test your defensive mastery through authorized learning, labs, and quizzes only.",
                    "/art/bosses/boss-cybersecurity.jpg", "Phantom Warden Emblem", 300, 50L,
                    List.of(
                            new ObjectiveTemplate("sec_module", "Complete Security Module", "Study one authorized cybersecurity concept or defensive control.", 110),
                            new ObjectiveTemplate("auth_lab", "Authorized Practice Lab", "Complete a sandboxed/authorized lab exercise (no unauthorized targets).", 120),
                            new ObjectiveTemplate("sec_quiz", "Security Concept Quiz", "Record answers & takeaways from a short cybersecurity quiz.", 70)
                    )
            ),
            new BossTemplate(
                    "CYBER_WEEKLY", "CYBERSECURITY", "WEEKLY",
                    "Firewall Sovereign Monarch", "Shadow Vault Raid", "Weekly Cybersecurity Boss",
                    "Breach the Sovereign's defences ethically using structured study, labs, and quizzes.",
                    "/art/bosses/boss-cybersecurity.jpg", "Shadow Sovereign Seal", 600, 125L,
                    List.of(
                            new ObjectiveTemplate("sec_modules", "Complete 3 Security Modules", "Document notes on OWASP, networking, Linux, or defensive hardening.", 200),
                            new ObjectiveTemplate("auth_labs", "Complete 2 Authorized Labs", "Finish hands-on TryHackMe/sandbox/local labs with findings.", 240),
                            new ObjectiveTemplate("sec_quiz_set", "Pass Cybersecurity Quiz", "Complete a comprehensive security quiz and review missed items.", 160)
                    )
            ),
            // --- FITNESS ---
            new BossTemplate(
                    "FIT_DAILY", "FITNESS", "DAILY",
                    "Obsidian Titan", "Iron Arena Clash", "Physical Trial",
                    "Strike the Titan with honest bodyweight training and recovery awareness (rest days are never penalized).",
                    "/art/bosses/boss-fitness.jpg", "Iron Vanguard Mark", 300, 45L,
                    List.of(
                            new ObjectiveTemplate("warmup", "Dynamic Warm-Up", "Complete 5 minutes of safe joint mobility and light warm-up.", 60),
                            new ObjectiveTemplate("main_workout", "Scheduled Workout", "Complete today's bodyweight/home training sets safely.", 180),
                            new ObjectiveTemplate("cooldown", "Cooldown & Hydration", "Stretch worked muscles, hydrate, and record honest effort.", 60)
                    )
            ),
            new BossTemplate(
                    "FIT_WEEKLY", "FITNESS", "WEEKLY",
                    "Obsidian Iron Colossus", "Titan Endurance Raid", "Weekly Fitness Boss",
                    "Claim victory through consistent safe workouts, cardio movement, and recovery across the week.",
                    "/art/bosses/boss-fitness.jpg", "Colossus Breaker Token", 600, 115L,
                    List.of(
                            new ObjectiveTemplate("three_workouts", "Complete 3+ Workouts", "Log at least 3 safe bodyweight or home training sessions.", 260),
                            new ObjectiveTemplate("cardio_target", "Weekly Movement Target", "Hit walking, running, or low-impact cardio goal for the week.", 200),
                            new ObjectiveTemplate("recovery_check", "Recovery & Mobility", "Complete stretching/mobility and confirm proper sleep/rest.", 140)
                    )
            ),
            // --- GOVERNMENT EXAM ---
            new BossTemplate(
                    "GOV_DAILY", "GOV_EXAM", "DAILY",
                    "Citadel Warden", "TNPSC Gate Skirmish", "Exam Prep Trial",
                    "Advance your government career preparation through verified syllabus study and aptitude practice.",
                    "/art/bosses/boss-gov-exam.jpg", "Citadel Aspirant Badge", 300, 45L,
                    List.of(
                            new ObjectiveTemplate("exam_topic", "Exam Prep Topic", "Read and summarize one TNPSC / SSC / Govt exam syllabus topic.", 110),
                            new ObjectiveTemplate("aptitude_set", "Aptitude Practice", "Solve at least 10 quantitative aptitude or reasoning questions.", 120),
                            new ObjectiveTemplate("current_affairs", "Revision / Current Affairs", "Review previous notes or official current affairs highlights.", 70)
                    )
            ),
            new BossTemplate(
                    "GOV_WEEKLY", "GOV_EXAM", "WEEKLY",
                    "Imperial Citadel Warden", "Grand Secretariat Raid", "Weekly Govt Exam Boss",
                    "Conquer the Warden with consistent syllabus progress, aptitude drills, and a full mock examination.",
                    "/art/bosses/boss-gov-exam.jpg", "Imperial Gatekeeper Crest", 600, 120L,
                    List.of(
                            new ObjectiveTemplate("syllabus_targets", "Complete Weekly Prep Targets", "Finish 3+ planned syllabus topics or reading quests.", 200),
                            new ObjectiveTemplate("aptitude_drill", "Aptitude & PYQ Drill", "Solve 40+ aptitude / previous-year questions with error review.", 180),
                            new ObjectiveTemplate("full_mock", "Complete Mock Examination", "Attempt one timed mock test and note weak units.", 220)
                    )
            )
    );

    private final BossRaidRepository raidRepository;
    private final PlayerProfileRepository profileRepository;
    private final XpLedgerService xpLedgerService;
    private final PlayerProfileService playerProfileService;
    private final AchievementService achievementService;
    private final NotificationService notificationService;
    private final AuditLogService auditLogService;
    private final MongoTemplate mongoTemplate;

    public BossRaidService(BossRaidRepository raidRepository,
                           PlayerProfileRepository profileRepository,
                           XpLedgerService xpLedgerService,
                           PlayerProfileService playerProfileService,
                           AchievementService achievementService,
                           NotificationService notificationService,
                           AuditLogService auditLogService,
                           MongoTemplate mongoTemplate) {
        this.raidRepository = raidRepository;
        this.profileRepository = profileRepository;
        this.xpLedgerService = xpLedgerService;
        this.playerProfileService = playerProfileService;
        this.achievementService = achievementService;
        this.notificationService = notificationService;
        this.auditLogService = auditLogService;
        this.mongoTemplate = mongoTemplate;
    }

    public String currentDailyCycle() {
        return LocalDate.now(IST).toString();
    }

    public String currentWeeklyCycle() {
        LocalDate today = LocalDate.now(IST);
        WeekFields wf = WeekFields.ISO;
        int week = today.get(wf.weekOfWeekBasedYear());
        int year = today.get(wf.weekBasedYear());
        return String.format("%d-W%02d", year, week);
    }

    private int getPlayerLevel(String userId) {
        PlayerProfile profile = profileRepository.findByUserId(userId).orElse(null);
        return profile != null ? Math.max(1, profile.getLevel()) : 1;
    }

    private String computeRank(int level) {
        if (level < 3) return "E-Rank";
        if (level < 6) return "D-Rank";
        if (level < 10) return "C-Rank";
        if (level < 15) return "B-Rank";
        if (level < 22) return "A-Rank";
        return "S-Rank";
    }

    private void ensureCycleSeeded(String userId, String cadence, String cycleKey, int level) {
        List<BossRaid> existing = raidRepository.findByUserIdAndCycleKeyOrderByCategoryAsc(userId, cycleKey);
        Set<String> presentCodes = new HashSet<>();
        for (BossRaid r : existing) {
            if (r.getTemplateCode() != null) presentCodes.add(r.getTemplateCode());
        }

        List<BossRaid> toCreate = new ArrayList<>();
        Instant now = Instant.now();
        for (BossTemplate tpl : TEMPLATES) {
            if (!tpl.cadence().equals(cadence) || presentCodes.contains(tpl.code())) continue;
            int scaledHp = tpl.baseHp() + (level - 1) * ("WEEKLY".equals(cadence) ? 100 : 50);
            long cap = "WEEKLY".equals(cadence) ? 240L : 120L;
            long step = "WEEKLY".equals(cadence) ? 10L : 5L;
            long scaledXp = Math.min(cap, tpl.baseXp() + (level - 1) * step);

            int weightSum = tpl.objectives().stream().mapToInt(ObjectiveTemplate::weight).sum();
            List<BossRaid.Objective> objs = new ArrayList<>();
            int assigned = 0;
            for (int i = 0; i < tpl.objectives().size(); i++) {
                ObjectiveTemplate ot = tpl.objectives().get(i);
                int dmg = (i == tpl.objectives().size() - 1)
                        ? Math.max(1, scaledHp - assigned)
                        : Math.max(1, Math.round((scaledHp * (float) ot.weight()) / weightSum));
                assigned += dmg;
                objs.add(new BossRaid.Objective(ot.key(), ot.title(), ot.description(), dmg));
            }

            BossRaid raid = new BossRaid();
            raid.setUserId(userId);
            raid.setTemplateCode(tpl.code());
            raid.setCategory(tpl.category());
            raid.setCadence(cadence);
            raid.setCycleKey(cycleKey);
            raid.setTitle(tpl.title());
            raid.setBossName(tpl.bossName());
            raid.setSubtitle(tpl.subtitle());
            raid.setDescription(tpl.description());
            raid.setRankLabel(computeRank(level));
            raid.setArtUrl(tpl.artUrl());
            raid.setDifficultyLevel(level);
            raid.setMaxHp(scaledHp);
            raid.setCurrentHp(scaledHp);
            raid.setRewardXp(scaledXp);
            raid.setRewardTitle(tpl.rewardTitle());
            raid.setRewardSummary("+" + scaledXp + " Verified XP · " + tpl.rewardTitle());
            raid.setStatus("AVAILABLE");
            raid.setObjectives(objs);
            raid.setCreatedAt(now);
            raid.setUpdatedAt(now);
            toCreate.add(raid);
        }

        if (!toCreate.isEmpty()) {
            try {
                raidRepository.saveAll(toCreate);
            } catch (DuplicateKeyException ignored) {
                // Concurrent page loads stay idempotent
            }
        }
    }

    public Map<String, Object> getDashboard(String userId, String cadenceFilter) {
        int level = getPlayerLevel(userId);
        String dailyCycle = currentDailyCycle();
        String weeklyCycle = currentWeeklyCycle();

        ensureCycleSeeded(userId, "DAILY", dailyCycle, level);
        ensureCycleSeeded(userId, "WEEKLY", weeklyCycle, level);

        List<BossRaid> dailyRaids = raidRepository.findByUserIdAndCycleKeyOrderByCategoryAsc(userId, dailyCycle);
        List<BossRaid> weeklyRaids = raidRepository.findByUserIdAndCycleKeyOrderByCategoryAsc(userId, weeklyCycle);
        List<BossRaid> activeRaids = raidRepository.findByUserIdAndStatusOrderByUpdatedAtDesc(userId, "ACTIVE");
        long totalDefeated = raidRepository.countByUserIdAndStatus(userId, "DEFEATED");

        String normCadence = cadenceFilter == null ? "ALL" : cadenceFilter.trim().toUpperCase(Locale.ROOT);
        List<BossRaid> currentRaids = switch (normCadence) {
            case "DAILY" -> dailyRaids;
            case "WEEKLY" -> weeklyRaids;
            default -> {
                List<BossRaid> merged = new ArrayList<>(dailyRaids);
                merged.addAll(weeklyRaids);
                yield merged;
            }
        };

        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("playerLevel", level);
        summary.put("currentRank", computeRank(level));
        summary.put("dailyCycle", dailyCycle);
        summary.put("weeklyCycle", weeklyCycle);
        summary.put("activeCount", activeRaids.size());
        summary.put("totalDefeated", totalDefeated);
        summary.put("dailyAvailable", dailyRaids.stream().filter(r -> !"DEFEATED".equals(r.getStatus())).count());
        summary.put("weeklyAvailable", weeklyRaids.stream().filter(r -> !"DEFEATED".equals(r.getStatus())).count());

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("raids", currentRaids);
        out.put("dailyRaids", dailyRaids);
        out.put("weeklyRaids", weeklyRaids);
        out.put("activeRaids", activeRaids);
        out.put("summary", summary);
        out.put("stats", playerProfileService.getStats(userId));
        return out;
    }

    /** Explicitly accept a raid after reviewing rewards. Zero XP awarded! */
    public BossRaid acceptRaid(String userId, String raidId) {
        BossRaid existing = raidRepository.findByIdAndUserId(raidId, userId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Boss raid not found"));
        if ("DEFEATED".equals(existing.getStatus())) {
            throw new BusinessException(HttpStatus.CONFLICT, "This boss has already been defeated in this cycle.");
        }
        if ("ACTIVE".equals(existing.getStatus())) {
            return existing;
        }
        Instant now = Instant.now();
        BossRaid updated = mongoTemplate.findAndModify(
                new Query(Criteria.where("_id").is(raidId).and("userId").is(userId).and("status").is("AVAILABLE")),
                new Update().set("status", "ACTIVE").set("acceptedAt", now).set("updatedAt", now),
                FindAndModifyOptions.options().returnNew(true),
                BossRaid.class
        );
        if (updated == null) {
            return raidRepository.findByIdAndUserId(raidId, userId)
                    .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Boss raid not found"));
        }
        auditLogService.record(userId, "BOSS_RAID_ACCEPTED", "boss_raids", raidId,
                "Accepted " + updated.getCadence() + " raid: " + updated.getBossName());
        return updated;
    }

    /**
     * Completes a verified raid objective, recalculates HP strictly server-side from completed objectives,
     * and awards XP once via centralized XpLedgerService when boss HP reaches 0.
     */
    public Map<String, Object> completeObjective(String userId, String raidId, String objectiveKey, String rawEvidence) {
        String evidence = rawEvidence == null ? "" : rawEvidence.trim();
        if (evidence.length() < 8) {
            throw new BusinessException(HttpStatus.BAD_REQUEST,
                    "Provide brief real-world proof (at least 8 characters) to damage this boss.");
        }

        BossRaid existing = raidRepository.findByIdAndUserId(raidId, userId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Boss raid not found"));

        if ("DEFEATED".equals(existing.getStatus())) {
            throw new BusinessException(HttpStatus.CONFLICT, "This boss is already defeated; duplicate rewards blocked.");
        }
        if (!"ACTIVE".equals(existing.getStatus())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "Accept this boss raid before logging completed objectives.");
        }

        BossRaid.Objective target = existing.getObjectives().stream()
                .filter(o -> o.getKey().equals(objectiveKey))
                .findFirst()
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Objective not found on this boss raid."));
        if (target.isCompleted()) {
            throw new BusinessException(HttpStatus.CONFLICT, "This objective is already completed; duplicate boss damage blocked.");
        }

        Instant now = Instant.now();
        // Atomic conditional update ensures each objective can deal damage at most once
        Query objQuery = new Query(Criteria.where("_id").is(raidId)
                .and("userId").is(userId)
                .and("status").is("ACTIVE")
                .and("objectives").elemMatch(Criteria.where("key").is(objectiveKey).and("completed").is(false)));
        Update objUpdate = new Update()
                .set("objectives.$.completed", true)
                .set("objectives.$.completedAt", now)
                .set("objectives.$.evidence", evidence)
                .set("updatedAt", now);

        BossRaid afterHit = mongoTemplate.findAndModify(
                objQuery, objUpdate, FindAndModifyOptions.options().returnNew(true), BossRaid.class);
        if (afterHit == null) {
            throw new BusinessException(HttpStatus.CONFLICT, "This objective was already completed; duplicate boss damage blocked.");
        }

        // Recalculate HP strictly from verified completed objectives (never from arbitrary client values)
        int totalDamage = afterHit.getObjectives().stream()
                .filter(BossRaid.Objective::isCompleted)
                .mapToInt(BossRaid.Objective::getDamage)
                .sum();
        int newHp = Math.max(0, afterHit.getMaxHp() - totalDamage);

        mongoTemplate.updateFirst(
                new Query(Criteria.where("_id").is(raidId).and("userId").is(userId)),
                new Update().set("currentHp", newHp).set("updatedAt", now),
                BossRaid.class
        );
        afterHit.setCurrentHp(newHp);

        boolean bossDefeated = false;
        long xpAwarded = 0L;
        boolean levelUp = false;
        XpTransaction xpTx = null;
        List<com.perumal.lifequest.model.UserAchievement> newlyUnlockedAchievements = List.of();

        int previousLevel = getPlayerLevel(userId);
        if (newHp <= 0) {
            // Atomic defeat transition prevents concurrent double XP or duplicate notifications
            BossRaid defeated = mongoTemplate.findAndModify(
                    new Query(Criteria.where("_id").is(raidId).and("userId").is(userId).and("status").is("ACTIVE")),
                    new Update()
                            .set("status", "DEFEATED")
                            .set("currentHp", 0)
                            .set("defeatedAt", now)
                            .set("xpAwarded", afterHit.getRewardXp())
                            .set("updatedAt", now),
                    FindAndModifyOptions.options().returnNew(true),
                    BossRaid.class
            );
            if (defeated != null) {
                bossDefeated = true;
                afterHit = defeated;
                xpAwarded = defeated.getRewardXp();
                String defeatNote = "Boss Defeated: " + defeated.getBossName() + " (" + defeated.getCadence() + ")";
                String defeatEvidence = "Defeated " + defeated.getBossName() + " (" + defeated.getTitle() + ") — " + evidence;
                xpTx = xpLedgerService.awardVerifiedXp(
                        userId, null, defeated.getId(), Enums.ActivityCategory.BOSS_RAID,
                        xpAwarded, defeatEvidence, "BOSS:" + defeated.getId(), defeatNote
                );
                mongoTemplate.updateFirst(
                        new Query(Criteria.where("_id").is(raidId).and("userId").is(userId)),
                        new Update().set("rewardTransactionUid", xpTx.getTransactionUid()),
                        BossRaid.class
                );
                afterHit.setRewardTransactionUid(xpTx.getTransactionUid());

                notificationService.notifyIfEnabled(
                        userId,
                        Enums.NotificationType.BOSS_DEFEATED,
                        "Boss Defeated: " + defeated.getBossName(),
                        "Victory! Cleared " + defeated.getTitle() + " and earned +" + xpAwarded + " verified XP.",
                        "/boss-raids"
                );
                newlyUnlockedAchievements = achievementService.evaluateAndUnlock(userId);
                auditLogService.record(userId, "BOSS_RAID_DEFEATED", "boss_raids", raidId,
                        "Defeated " + defeated.getBossName() + " for +" + xpAwarded + " XP");
            }
        } else {
            auditLogService.record(userId, "BOSS_OBJECTIVE_HIT", "boss_raids", raidId,
                    "Dealt " + target.getDamage() + " damage to " + afterHit.getBossName() + " (" + objectiveKey + ")");
        }

        Map<String, Object> stats = playerProfileService.getStats(userId);
        int newLevel = ((Number) stats.getOrDefault("level", previousLevel)).intValue();
        levelUp = newLevel > previousLevel;

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("raid", afterHit);
        result.put("damageDealt", target.getDamage());
        result.put("remainingHp", afterHit.getCurrentHp());
        result.put("bossDefeated", bossDefeated);
        result.put("xpAwarded", xpAwarded);
        result.put("xpTransaction", xpTx);
        result.put("levelUp", levelUp);
        result.put("newlyUnlockedAchievements", newlyUnlockedAchievements);
        result.put("stats", stats);
        return result;
    }

    public Page<BossRaid> getHistory(String userId, int page, int size) {
        int safePage = Math.max(0, page);
        int safeSize = Math.max(1, Math.min(50, size));
        return raidRepository.findByUserIdAndStatusOrderByDefeatedAtDesc(
                userId, "DEFEATED", PageRequest.of(safePage, safeSize));
    }
}
