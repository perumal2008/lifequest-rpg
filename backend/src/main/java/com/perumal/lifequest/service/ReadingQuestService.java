package com.perumal.lifequest.service;

import com.perumal.lifequest.common.BusinessException;
import com.perumal.lifequest.model.Enums;
import com.perumal.lifequest.model.PlayerProfile;
import com.perumal.lifequest.model.ReadingQuest;
import com.perumal.lifequest.model.ReadingQuestConfig;
import com.perumal.lifequest.model.XpTransaction;
import com.perumal.lifequest.repository.PlayerProfileRepository;
import com.perumal.lifequest.repository.ReadingQuestConfigRepository;
import com.perumal.lifequest.repository.ReadingQuestRepository;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

@Service
public class ReadingQuestService {

    private static final Map<String, Long> DEFAULT_REWARDS = new LinkedHashMap<>();
    static {
        DEFAULT_REWARDS.put("SHORT_NOTIFICATION", 10L);
        DEFAULT_REWARDS.put("ELIGIBILITY", 10L);
        DEFAULT_REWARDS.put("SYLLABUS", 15L);
        DEFAULT_REWARDS.put("COMPLETE_NOTIFICATION", 25L);
        DEFAULT_REWARDS.put("STUDY_CHAPTER", 30L);
        DEFAULT_REWARDS.put("TOPIC_NOTES", 20L);
        DEFAULT_REWARDS.put("REVISION", 15L);
        DEFAULT_REWARDS.put("EXAM_CHAPTER", 30L);
        DEFAULT_REWARDS.put("COMPREHENSION_QUIZ", 20L);
    }

    private record QuestSeed(String code, String title, String dept, String category, int minutes, String material, String refNote) {}

    private static final List<QuestSeed> SEED_QUESTS = List.of(
            new QuestSeed("TNPSC_NOTIF", "Read a TNPSC Recruitment Notification", "TNPSC", "SHORT_NOTIFICATION", 8,
                    "Review post name, notification number, official apply window, fee exemptions, exam date, and vacancy distribution from tnpsc.gov.in.",
                    "Verify live dates on official TNPSC portal before applying."),
            new QuestSeed("TNPSC_G1_SYLLABUS", "Read TNPSC Group I Syllabus", "TNPSC", "SYLLABUS", 15,
                    "Inspect Prelims (General Studies + Aptitude) and Mains Papers I–IV covering History, Polity, Economy, Geography, Science, and Tamil Nadu Administration.",
                    "Use only the official Group I notification PDF syllabus."),
            new QuestSeed("TNPSC_G2_SYLLABUS", "Read TNPSC Group II / IIA Syllabus", "TNPSC", "SYLLABUS", 15,
                    "Review General Tamil/English, General Studies, Unit-8 (History/Culture of TN), Unit-9 (Development Admin in TN), and Aptitude & Mental Ability.",
                    "Check official TNPSC Group II/IIA notification for latest pattern."),
            new QuestSeed("TNPSC_G4_SYLLABUS", "Read TNPSC Group IV Syllabus", "TNPSC", "SYLLABUS", 12,
                    "Review SSLC-standard General Tamil/English, General Studies, Tamil Nadu History, and Quantitative Aptitude topic weightage.",
                    "Check official TNPSC Group IV notification PDF."),
            new QuestSeed("TNUSRB_NOTIF", "Read TNUSRB Recruitment Notification", "TNUSRB", "COMPLETE_NOTIFICATION", 12,
                    "Inspect SI / Constable written exam scheme, physical measurement/endurance standards, age limits, reservation rules, and official application steps on tnusrb.tn.gov.in.",
                    "Confirm current cycle dates on tnusrb.tn.gov.in."),
            new QuestSeed("TRB_NOTIF", "Read TRB Recruitment Notification", "TRB", "COMPLETE_NOTIFICATION", 12,
                    "Review Teachers Recruitment Board eligibility, academic/teaching qualifications, exam pattern, document verification checklist, and dates on trb.tn.gov.in.",
                    "Confirm official TRB notification before planning deadlines."),
            new QuestSeed("MRB_NOTIF", "Read MRB Recruitment Notification", "MRB", "COMPLETE_NOTIFICATION", 10,
                    "Check Medical Services Recruitment Board post criteria, registration requirements, Tamil eligibility test norms, and selection process on mrb.tn.gov.in.",
                    "Confirm official MRB notification status."),
            new QuestSeed("GOV_ELIGIBILITY", "Read Government Job Eligibility Requirements", "General", "ELIGIBILITY", 10,
                    "Verify nationality, domicile, degree-completion cutoff rules (ongoing degree vs graduated), Tamil language eligibility, and additional typing/computer certificates.",
                    "Cross-check each notification's exact cutoff date."),
            new QuestSeed("GOV_AGE_QUAL", "Read Age Limits & Qualification Requirements", "General", "ELIGIBILITY", 8,
                    "Check minimum/maximum age criteria as of July 1 cutoff, category-wise age relaxations, SSLC/HSC/Diploma/Degree equivalences, and PSTM applicability.",
                    "Never assume uniform age limits across boards."),
            new QuestSeed("GOV_SELECTION", "Read Selection Procedures", "General", "REVISION", 10,
                    "Study multi-stage selection flows: Prelims → Mains → Interview/CV (TNPSC), Written → PET/PMT → Viva (TNUSRB), or Single Written → CV (Group IV).",
                    "Review normalization and negative marking rules if applicable."),
            new QuestSeed("GOV_PREP_MATERIAL", "Read Government Job Preparation Materials", "General", "STUDY_CHAPTER", 25,
                    "Complete one structured chapter from Samacheer Kalvi standard textbooks or official recommended Polity/History/Economy study notes.",
                    "Summarize 5 key takeaways before marking completed."),
            new QuestSeed("GOV_OFFICIAL_NOTIF", "Read Official Government Exam Notifications", "General", "SHORT_NOTIFICATION", 6,
                    "Read a recent official addendum, exam timetable, hall-ticket advisory, or syllabus update circular from TNPSC/SSC/UPSC/RRB.",
                    "Record exact official publication date."),
            new QuestSeed("GOV_CURRENT_AFFAIRS", "Read Current Affairs", "General", "TOPIC_NOTES", 15,
                    "Read verified Tamil Nadu & India national current affairs covering government schemes, budget highlights, science/tech, and constitutional updates with short notes.",
                    "Focus on factual official releases (PIB / TN Govt)."),
            new QuestSeed("GOV_PYQ_EXPLAIN", "Read Previous-Year Question Explanations", "General", "COMPREHENSION_QUIZ", 18,
                    "Analyze explanations for at least 10 previous-year questions (GS, Polity, TN History, or Aptitude) and note recurring mistakes.",
                    "Capture concepts missed for next revision.")
    );

    private final ReadingQuestRepository questRepository;
    private final ReadingQuestConfigRepository configRepository;
    private final PlayerProfileRepository profileRepository;
    private final XpLedgerService xpLedgerService;
    private final PlayerProfileService playerProfileService;
    private final AchievementService achievementService;
    private final AuditLogService auditLogService;
    private final MongoTemplate mongoTemplate;

    public ReadingQuestService(ReadingQuestRepository questRepository,
                               ReadingQuestConfigRepository configRepository,
                               PlayerProfileRepository profileRepository,
                               XpLedgerService xpLedgerService,
                               PlayerProfileService playerProfileService,
                               AchievementService achievementService,
                               AuditLogService auditLogService,
                               MongoTemplate mongoTemplate) {
        this.questRepository = questRepository;
        this.configRepository = configRepository;
        this.profileRepository = profileRepository;
        this.xpLedgerService = xpLedgerService;
        this.playerProfileService = playerProfileService;
        this.achievementService = achievementService;
        this.auditLogService = auditLogService;
        this.mongoTemplate = mongoTemplate;
    }

    private static final long REWARD_CACHE_TTL_MS = 300_000L;
    private volatile Map<String, Long> cachedRewards = null;
    private volatile long rewardsCachedAt = 0L;

    public Map<String, Long> getRewardTable() {
        long now = System.currentTimeMillis();
        Map<String, Long> snap = cachedRewards;
        if (snap != null && (now - rewardsCachedAt) <= REWARD_CACHE_TTL_MS) {
            return new LinkedHashMap<>(snap);
        }
        Map<String, Long> loaded = configRepository.findById("global")
                .map(cfg -> {
                    Map<String, Long> merged = new LinkedHashMap<>(DEFAULT_REWARDS);
                    if (cfg.getRewardTable() != null) merged.putAll(cfg.getRewardTable());
                    return merged;
                })
                .orElseGet(() -> new LinkedHashMap<>(DEFAULT_REWARDS));
        cachedRewards = loaded;
        rewardsCachedAt = now;
        return new LinkedHashMap<>(loaded);
    }

    public Map<String, Long> updateRewardTable(String userId, Map<String, Long> updates) {
        ReadingQuestConfig cfg = configRepository.findById("global").orElseGet(ReadingQuestConfig::new);
        Map<String, Long> merged = new LinkedHashMap<>(DEFAULT_REWARDS);
        if (cfg.getRewardTable() != null) merged.putAll(cfg.getRewardTable());

        if (updates != null) {
            for (Map.Entry<String, Long> entry : updates.entrySet()) {
                String key = entry.getKey() == null ? "" : entry.getKey().trim().toUpperCase(Locale.ROOT);
                Long val = entry.getValue();
                if (!DEFAULT_REWARDS.containsKey(key)) continue;
                if (val == null || val < 1 || val > 200) {
                    throw new BusinessException(HttpStatus.BAD_REQUEST, "Reward XP for " + key + " must be between 1 and 200.");
                }
                merged.put(key, val);
            }
        }
        cfg.setRewardTable(merged);
        cfg.setUpdatedAt(Instant.now());
        configRepository.save(cfg);
        cachedRewards = new LinkedHashMap<>(merged);
        rewardsCachedAt = System.currentTimeMillis();

        // Apply updated rewards to this user's NOT_STARTED / IN_PROGRESS quests (never alter completed history)
        List<ReadingQuest> quests = questRepository.findByUserIdOrderByCreatedAtAsc(userId);
        List<ReadingQuest> toSave = new ArrayList<>();
        for (ReadingQuest q : quests) {
            if (!"COMPLETED".equals(q.getStatus()) && merged.containsKey(q.getCategory())) {
                q.setXpReward(merged.get(q.getCategory()));
                toSave.add(q);
            }
        }
        if (!toSave.isEmpty()) {
            questRepository.saveAll(toSave);
        }
        auditLogService.record(userId, "READING_REWARD_CONFIG_UPDATED", "reading_quest_configs", "global",
                "Updated configurable Government Reading Quest XP rewards");
        return merged;
    }

    public List<ReadingQuest> listForUser(String userId) {
        List<ReadingQuest> existing = questRepository.findByUserIdOrderByCreatedAtAsc(userId);
        if (existing.size() < SEED_QUESTS.size()) {
            Map<String, Long> rewards = getRewardTable();
            java.util.Set<String> presentCodes = new java.util.HashSet<>();
            for (ReadingQuest q : existing) {
                if (q.getQuestCode() != null) presentCodes.add(q.getQuestCode());
            }
            List<ReadingQuest> missing = new ArrayList<>();
            Instant now = Instant.now();
            for (QuestSeed s : SEED_QUESTS) {
                if (!presentCodes.contains(s.code())) {
                    ReadingQuest q = new ReadingQuest();
                    q.setUserId(userId);
                    q.setQuestCode(s.code());
                    q.setTitle(s.title());
                    q.setDepartmentOrExam(s.dept());
                    q.setCategory(s.category());
                    q.setReadingMaterial(s.material());
                    q.setOfficialReferenceNote(s.refNote());
                    q.setEstimatedMinutes(s.minutes());
                    q.setXpReward(rewards.getOrDefault(s.category(), 10L));
                    q.setProgressPercent(0);
                    q.setStatus("NOT_STARTED");
                    q.setRepeatable(false);
                    q.setCreatedAt(now);
                    missing.add(q);
                }
            }
            if (!missing.isEmpty()) {
                try {
                    questRepository.saveAll(missing);
                } catch (DuplicateKeyException ignored) {
                    // Safe under concurrent page loads
                }
                existing = questRepository.findByUserIdOrderByCreatedAtAsc(userId);
            }
        }
        return existing;
    }

    public ReadingQuest createCustomQuest(String userId, Map<String, Object> req) {
        String title = req.get("title") != null ? req.get("title").toString().trim() : "";
        if (title.length() < 4) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "Quest title must be at least 4 characters.");
        }
        boolean duplicate = questRepository.findByUserIdOrderByCreatedAtAsc(userId).stream()
                .anyMatch(q -> q.getTitle() != null && q.getTitle().trim().equalsIgnoreCase(title));
        if (duplicate) {
            throw new BusinessException(HttpStatus.CONFLICT, "\"" + title + "\" is already added.");
        }
        String category = req.get("category") != null
                ? req.get("category").toString().trim().toUpperCase(Locale.ROOT) : "SHORT_NOTIFICATION";
        if (!DEFAULT_REWARDS.containsKey(category)) category = "SHORT_NOTIFICATION";

        String dept = req.get("departmentOrExam") != null ? req.get("departmentOrExam").toString().trim() : "General";
        String material = req.get("readingMaterial") != null ? req.get("readingMaterial").toString().trim()
                : "Read the official notification/study notes carefully and summarize key points.";
        int minutes = 10;
        if (req.get("estimatedMinutes") != null) {
            try { minutes = Math.max(1, Math.min(240, Integer.parseInt(req.get("estimatedMinutes").toString()))); }
            catch (NumberFormatException ignored) {}
        }

        Map<String, Long> rewards = getRewardTable();
        ReadingQuest q = new ReadingQuest();
        q.setUserId(userId);
        q.setQuestCode("CUSTOM-" + UUID.randomUUID().toString().substring(0, 8));
        q.setTitle(title);
        q.setDepartmentOrExam(dept.isEmpty() ? "General" : dept);
        q.setCategory(category);
        q.setReadingMaterial(material);
        q.setEstimatedMinutes(minutes);
        q.setXpReward(rewards.getOrDefault(category, 10L));
        q.setStatus("NOT_STARTED");
        q.setProgressPercent(0);
        q.setCreatedAt(Instant.now());
        return questRepository.save(q);
    }

    public ReadingQuest startReading(String userId, String questId) {
        ReadingQuest quest = questRepository.findByIdAndUserId(questId, userId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Reading quest not found"));
        if ("COMPLETED".equals(quest.getStatus())) {
            return quest;
        }
        quest.setStatus("IN_PROGRESS");
        if (quest.getProgressPercent() < 50) quest.setProgressPercent(50);
        if (quest.getStartedAt() == null) quest.setStartedAt(Instant.now());
        // ZERO XP awarded on merely opening / starting reading!
        return questRepository.save(quest);
    }

    public Map<String, Object> completeQuest(String userId, String questId, String note) {
        ReadingQuest existing = questRepository.findByIdAndUserId(questId, userId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Reading quest not found"));

        if ("COMPLETED".equals(existing.getStatus()) && !existing.isRepeatable()) {
            throw new BusinessException(HttpStatus.CONFLICT,
                    "This reading quest is already completed; duplicate XP reward blocked.");
        }

        Instant now = Instant.now();
        String effectiveNote = (note != null && note.trim().length() >= 8)
                ? note.trim()
                : "Explicitly completed reading quest: " + existing.getTitle();

        // Atomic conditional state transition prevents concurrent double-reward race conditions
        Query query = new Query(Criteria.where("_id").is(questId)
                .and("userId").is(userId)
                .and("status").ne("COMPLETED"));
        Update update = new Update()
                .set("status", "COMPLETED")
                .set("progressPercent", 100)
                .set("completedAt", now)
                .set("completionNote", effectiveNote);
        if (existing.getStartedAt() == null) {
            update.set("startedAt", now);
        }

        ReadingQuest updated = mongoTemplate.findAndModify(
                query, update, FindAndModifyOptions.options().returnNew(true), ReadingQuest.class);
        if (updated == null) {
            throw new BusinessException(HttpStatus.CONFLICT,
                    "This reading quest is already completed; duplicate XP reward blocked.");
        }

        PlayerProfile before = profileRepository.findByUserId(userId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Player profile not found"));
        long previousTotalXp = before.getTotalXp();
        int previousLevel = before.getLevel();

        XpTransaction tx = xpLedgerService.awardVerifiedXp(
                userId,
                null,
                updated.getId(),
                Enums.ActivityCategory.GOV_READING_QUEST,
                updated.getXpReward(),
                effectiveNote,
                "RQ:" + updated.getId(),
                "Reading Quest: " + updated.getTitle()
        );

        updated.setRewardTransactionUid(tx.getTransactionUid());
        questRepository.save(updated);

        Map<String, Object> stats = playerProfileService.getStats(userId);
        int newLevel = ((Number) stats.getOrDefault("level", previousLevel)).intValue();
        long newTotalXp = ((Number) stats.getOrDefault("totalXp", previousTotalXp + updated.getXpReward())).longValue();
        var unlockedAchievements = achievementService.evaluateAndUnlock(userId);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("quest", updated);
        result.put("xpTransaction", tx);
        result.put("previousTotalXp", previousTotalXp);
        result.put("newTotalXp", newTotalXp);
        result.put("previousLevel", previousLevel);
        result.put("newLevel", newLevel);
        result.put("levelUp", newLevel > previousLevel);
        result.put("stats", stats);
        result.put("newlyUnlockedAchievements", unlockedAchievements);
        return result;
    }

    public List<Map<String, Object>> getXpHistoryRows(String userId, int size) {
        List<XpTransaction> txs = xpLedgerService.getHistory(userId, 0, Math.min(100, size)).getContent();
        List<Map<String, Object>> rows = new ArrayList<>();
        for (XpTransaction tx : txs) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", tx.getId());
            row.put("transactionUid", tx.getTransactionUid());
            row.put("date", tx.getCompletionTimestamp());
            row.put("questName", tx.getNote() != null && !tx.getNote().isBlank() ? tx.getNote() : tx.getCompletionEvidence());
            row.put("category", tx.getActivityCategory() != null ? tx.getActivityCategory().name() : "OTHER");
            row.put("xpEarned", tx.getXpAmount());
            row.put("previousTotalXp", tx.getPreviousTotalXp());
            row.put("newTotalXp", tx.getNewTotalXp());
            rows.add(row);
        }
        return rows;
    }
}
