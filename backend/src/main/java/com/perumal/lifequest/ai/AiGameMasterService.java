package com.perumal.lifequest.ai;

import com.perumal.lifequest.common.BusinessException;
import com.perumal.lifequest.dto.RpgDtos;
import com.perumal.lifequest.model.AiConversation;
import com.perumal.lifequest.model.AiMessage;
import com.perumal.lifequest.model.CharacterAttribute;
import com.perumal.lifequest.model.Enums;
import com.perumal.lifequest.model.Mission;
import com.perumal.lifequest.model.PlayerProfile;
import com.perumal.lifequest.model.SkillBranch;
import com.perumal.lifequest.model.SkillNode;
import com.perumal.lifequest.model.SkillTree;
import com.perumal.lifequest.repository.AiConversationRepository;
import com.perumal.lifequest.repository.AiMessageRepository;
import com.perumal.lifequest.repository.SkillTreeRepository;
import com.perumal.lifequest.service.AttributeService;
import com.perumal.lifequest.service.AuditLogService;
import com.perumal.lifequest.service.MissionEngineService;
import com.perumal.lifequest.service.PlayerProfileService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class AiGameMasterService {

    private static final String SYSTEM_GUARDRAILS = """
            You are LIFEQUEST AI — PERSONAL GAME MASTER.
            Rules you must strictly follow:
            1. Use ONLY the verified user data provided in PLAYER CONTEXT. Never invent completed missions, skills, or XP.
            2. If an attribute or field is UNKNOWN, explicitly state it is UNKNOWN.
            3. Never claim you modified the database or awarded XP directly; XP requires player-submitted completion evidence validated by the backend.
            4. In Programming hints-first mode, provide hints and guiding steps before full solutions.
            5. In Cybersecurity mode, keep all exercises defensive and strictly within authorized local sandboxes.
            """;

    private final AiConversationRepository conversationRepository;
    private final AiMessageRepository messageRepository;
    private final PlayerProfileService playerProfileService;
    private final AttributeService attributeService;
    private final MissionEngineService missionEngineService;
    private final CommandExecutorService commandExecutorService;
    private final LlmRouterService llmRouterService;
    private final SkillTreeRepository skillTreeRepository;
    private final AuditLogService auditLogService;

    public AiGameMasterService(AiConversationRepository conversationRepository,
                               AiMessageRepository messageRepository,
                               PlayerProfileService playerProfileService,
                               AttributeService attributeService,
                               MissionEngineService missionEngineService,
                               CommandExecutorService commandExecutorService,
                               LlmRouterService llmRouterService,
                               SkillTreeRepository skillTreeRepository,
                               AuditLogService auditLogService) {
        this.conversationRepository = conversationRepository;
        this.messageRepository = messageRepository;
        this.playerProfileService = playerProfileService;
        this.attributeService = attributeService;
        this.missionEngineService = missionEngineService;
        this.commandExecutorService = commandExecutorService;
        this.llmRouterService = llmRouterService;
        this.skillTreeRepository = skillTreeRepository;
        this.auditLogService = auditLogService;
    }

    public List<AiConversation> listConversations(String userId) {
        return conversationRepository.findByUserIdOrderByUpdatedAtDesc(userId);
    }

    public AiConversation createConversation(String userId, String title, Enums.AiLearningMode mode) {
        Instant now = Instant.now();
        AiConversation conv = new AiConversation();
        conv.setUserId(userId);
        conv.setTitle(title != null && !title.isBlank() ? title.trim() : "Game Master Session");
        conv.setLearningMode(mode != null ? mode : Enums.AiLearningMode.GENERAL_GM);
        conv.setCreatedAt(now);
        conv.setUpdatedAt(now);
        return conversationRepository.save(conv);
    }

    public List<AiMessage> getMessages(String userId, String conversationId) {
        conversationRepository.findByIdAndUserId(conversationId, userId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Conversation not found"));
        return messageRepository.findByConversationIdAndUserIdOrderByCreatedAtAsc(conversationId, userId);
    }

    public void deleteConversation(String userId, String conversationId) {
        AiConversation conv = conversationRepository.findByIdAndUserId(conversationId, userId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Conversation not found"));
        messageRepository.deleteByConversationIdAndUserId(conversationId, userId);
        conversationRepository.delete(conv);
    }

    public Map<String, Object> chat(String userId, RpgDtos.AiChatRequest req) {
        Enums.AiLearningMode mode = req.learningMode() != null ? req.learningMode() : Enums.AiLearningMode.GENERAL_GM;

        AiConversation conv;
        if (req.conversationId() != null && !req.conversationId().isBlank()) {
            conv = conversationRepository.findByIdAndUserId(req.conversationId(), userId)
                    .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Conversation not found"));
        } else {
            String autoTitle = req.message().length() > 42 ? req.message().substring(0, 42) + "..." : req.message();
            conv = createConversation(userId, autoTitle, mode);
        }

        if (!req.regenerate()) {
            AiMessage userMsg = new AiMessage();
            userMsg.setConversationId(conv.getId());
            userMsg.setUserId(userId);
            userMsg.setRole("USER");
            userMsg.setContent(req.message().trim());
            userMsg.setCreatedAt(Instant.now());
            messageRepository.save(userMsg);
        }

        String detectedCommand = commandExecutorService.detectCommand(req.message());
        AiMessage assistantMsg = new AiMessage();
        assistantMsg.setConversationId(conv.getId());
        assistantMsg.setUserId(userId);
        assistantMsg.setRole("ASSISTANT");
        assistantMsg.setCreatedAt(Instant.now());

        if (detectedCommand != null) {
            CommandExecutorService.CommandExecutionResult cmdRes = commandExecutorService.execute(userId, detectedCommand);
            assistantMsg.setContent(cmdRes.responseText());
            assistantMsg.setCommandExecuted(cmdRes.command());
            assistantMsg.setProviderUsed("command-engine");
            assistantMsg.setStructuredPayload(cmdRes.payload());
        } else {
            String context = buildPlayerContext(userId);
            String prompt = req.hintsOnly()
                    ? req.message().trim() + "\n[USER REQUESTED HINTS-FIRST LEARNING: Do NOT give the full final code solution immediately.]"
                    : req.message().trim();

            AiProvider.AiResult aiRes = llmRouterService.generateResponse(SYSTEM_GUARDRAILS, context, prompt, mode, req.hintsOnly());
            assistantMsg.setContent(aiRes.content());
            assistantMsg.setProviderUsed(aiRes.providerUsed());
            assistantMsg.setStructuredPayload(Map.of("fallbackUsed", aiRes.fallbackUsed(), "learningMode", mode.name()));
        }

        AiMessage savedAssistant = messageRepository.save(assistantMsg);
        conv.setLearningMode(mode);
        conv.setUpdatedAt(Instant.now());
        conversationRepository.save(conv);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("conversation", conv);
        result.put("assistantMessage", savedAssistant);
        result.put("messages", messageRepository.findByConversationIdAndUserIdOrderByCreatedAtAsc(conv.getId(), userId));
        return result;
    }

    public Map<String, Object> generateMissions(String userId, RpgDtos.AiGenerateMissionsRequest req) {
        List<Mission> savedMissions = req.saveToBoard()
                ? missionEngineService.generateSelectedQuests(userId)
                : List.of();
        auditLogService.record(userId, "AI_MISSIONS_GENERATED", "missions", userId,
                "Generated " + savedMissions.size() + " skill-linked mission(s), savedToBoard="
                        + req.saveToBoard());

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("rationale", "Missions are derived only from the user's saved Skill Tree preferences and existing skill catalog.");
        res.put("drafts", List.of());
        res.put("savedMissions", savedMissions);
        return res;
    }

    private RpgDtos.CreateMissionRequest buildTailoredDraft(Enums.AiLearningMode mode, String topic, Enums.AttributeKey attr, int index) {
        return switch (mode) {
            case CYBERSECURITY -> new RpgDtos.CreateMissionRequest(
                    "Defensive Security Lab #" + (index + 1) + ": " + topic,
                    index == 0 ? Enums.MissionCategory.DAILY : Enums.MissionCategory.SIDE_QUEST,
                    "Execute a safe, authorized local lab reviewing authentication, OWASP input validation, or network logs.",
                    Enums.MissionDifficulty.MEDIUM,
                    "Identify and document defensive mitigations in an isolated local environment",
                    List.of("Verify authorized local scope", "Reproduce or inspect safe test case", "Write remediation notes"),
                    45,
                    Enums.ActivityCategory.CYBERSECURITY,
                    Enums.AttributeKey.CYBERSECURITY,
                    "Written vulnerability & mitigation report from local sandbox",
                    "Submit remediation summary and commands/checks verified locally",
                    Instant.now().plus(3, ChronoUnit.DAYS),
                    30L
            );
            case PROGRAMMING -> new RpgDtos.CreateMissionRequest(
                    "Algorithmic Practice #" + (index + 1) + ": " + topic,
                    Enums.MissionCategory.DAILY,
                    "Solve a practical coding task with edge-case tests and Big-O complexity analysis.",
                    index == 0 ? Enums.MissionDifficulty.EASY : Enums.MissionDifficulty.MEDIUM,
                    "Write clean working code verified by test cases",
                    List.of("Analyze constraints", "Implement solution", "Verify 3+ test cases"),
                    40,
                    Enums.ActivityCategory.PROGRAMMING,
                    Enums.AttributeKey.PROGRAMMING_SKILLS,
                    "Passing tests and complexity note",
                    "Submit code summary, test results, and time/space complexity",
                    Instant.now().plus(2, ChronoUnit.DAYS),
                    index == 0 ? 15L : 30L
            );
            case AI_ML -> new RpgDtos.CreateMissionRequest(
                    "AI Engineering Sprint #" + (index + 1) + ": " + topic,
                    Enums.MissionCategory.WEEKLY,
                    "Build and evaluate a small reproducible ML/LLM prototype with baseline metrics.",
                    Enums.MissionDifficulty.MEDIUM,
                    "Produce verifiable metrics and failure-mode notes",
                    List.of("Prepare clean dataset/prompts", "Run baseline evaluation", "Document edge failures"),
                    60,
                    Enums.ActivityCategory.PROJECT,
                    Enums.AttributeKey.AI_AND_MACHINE_LEARNING,
                    "Measured benchmark output + reflection",
                    "Submit evaluation scores and key error insights",
                    Instant.now().plus(5, ChronoUnit.DAYS),
                    40L
            );
            case CAREER -> new RpgDtos.CreateMissionRequest(
                    "Career Readiness Quest #" + (index + 1) + ": " + topic,
                    Enums.MissionCategory.SIDE_QUEST,
                    "Conduct a mock interview, refine project architecture bullets, or polish technical portfolio.",
                    Enums.MissionDifficulty.MEDIUM,
                    "Improve measurable placement & interview readiness",
                    List.of("Draft STAR stories or resume metrics", "Practice aloud / simulate Q&A", "Review weak responses"),
                    45,
                    Enums.ActivityCategory.INTERVIEW,
                    Enums.AttributeKey.CAREER_READINESS,
                    "Updated artifact or mock interview feedback log",
                    "Submit answered questions and identified improvement points",
                    Instant.now().plus(4, ChronoUnit.DAYS),
                    40L
            );
            default -> new RpgDtos.CreateMissionRequest(
                    "Focused Mastery Quest #" + (index + 1) + ": " + topic,
                    Enums.MissionCategory.DAILY,
                    "Execute a structured study/application session producing concrete written notes or working code.",
                    Enums.MissionDifficulty.EASY,
                    "Achieve measurable learning output (never passive watching alone)",
                    List.of("Focus 35-45 min", "Produce written synthesis or artifact", "Self-test understanding"),
                    40,
                    Enums.ActivityCategory.STUDY,
                    attr,
                    "Summary notes or solved problem log",
                    "Submit key takeaways and verified deliverable summary",
                    Instant.now().plus(2, ChronoUnit.DAYS),
                    20L
            );
        };
    }

    public Map<String, Object> analyseProgress(String userId) {
        String context = buildPlayerContext(userId);
        AiProvider.AiResult result = llmRouterService.generateResponse(
                SYSTEM_GUARDRAILS,
                context,
                "Analyse my current verified progress, attribute unknowns/weaknesses, and recommend my highest-leverage next steps.",
                Enums.AiLearningMode.GENERAL_GM,
                false
        );

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("analysis", result.content());
        res.put("providerUsed", result.providerUsed());
        res.put("fallbackUsed", result.fallbackUsed());
        res.put("statsSnapshot", playerProfileService.getStats(userId));
        return res;
    }

    public Map<String, Object> generateChallenge(String userId, RpgDtos.AiChallengeRequest req) {
        String context = buildPlayerContext(userId);
        String prompt = "Generate a practical challenge in mode " + req.learningMode()
                + (req.topic() != null ? " focused on " + req.topic() : "")
                + (req.difficulty() != null ? " at difficulty " + req.difficulty() : "")
                + (req.hintsOnly() ? ". Provide problem statement + progressive hints only (no full solution)." : ".");
        AiProvider.AiResult res = llmRouterService.generateResponse(SYSTEM_GUARDRAILS, context, prompt, req.learningMode(), req.hintsOnly());
        return Map.of(
                "challenge", res.content(),
                "learningMode", req.learningMode(),
                "hintsOnly", req.hintsOnly(),
                "providerUsed", res.providerUsed()
        );
    }

    public Map<String, Object> evaluateAnswer(String userId, RpgDtos.AiEvaluateRequest req) {
        String context = buildPlayerContext(userId);
        String prompt = "Evaluate the player's submission honestly without inventing scores or awarding XP.\n"
                + "Problem/Question: " + req.promptOrProblem() + "\n"
                + "Player Submission:\n" + req.userSubmission() + "\n"
                + (req.hintsOnly() ? "Provide constructive critique and hints for improvement rather than giving away everything." : "Give structured feedback, correctness check, and next improvement.");

        AiProvider.AiResult res = llmRouterService.generateResponse(SYSTEM_GUARDRAILS, context, prompt, req.learningMode(), req.hintsOnly());
        return Map.of(
                "evaluation", res.content(),
                "providerUsed", res.providerUsed(),
                "xpAwarded", 0,
                "note", "AI evaluations never directly award XP; attach verified work to a Mission or Skill Assessment."
        );
    }

    private String buildPlayerContext(String userId) {
        Map<String, Object> stats = playerProfileService.getStats(userId);
        PlayerProfile profile = (PlayerProfile) playerProfileService.getProfileView(userId).get("profile");
        List<CharacterAttribute> attrs = attributeService.getAllForUser(userId);

        long unknownAttrs = attrs.stream().filter(a -> a.getCurrentScore() == null).count();
        String assessedSummary = attrs.stream()
                .filter(a -> a.getCurrentScore() != null)
                .map(a -> a.getDisplayName() + "=" + a.getCurrentScore() + "/100")
                .reduce((a, b) -> a + ", " + b)
                .orElse("None assessed yet (all " + attrs.size() + " UNKNOWN)");

        List<SkillTree> customTrees = skillTreeRepository.findByUserIdAndArchivedOrderByUpdatedAtDesc(userId, false);
        StringBuilder treeContext = new StringBuilder();
        for (SkillTree t : customTrees) {
            int total = 0, done = 0, avail = 0, locked = 0;
            List<String> nextNodes = new ArrayList<>();
            for (SkillBranch b : t.getBranches()) {
                for (SkillNode n : b.getNodes()) {
                    total++;
                    if ("COMPLETED".equals(n.getStatus()) || "MASTERED".equals(n.getStatus())) done++;
                    else if ("LOCKED".equals(n.getStatus())) locked++;
                    else {
                        avail++;
                        if (nextNodes.size() < 3) nextNodes.add(n.getSkillName());
                    }
                }
            }
            treeContext.append(t.getName()).append(" (").append(done).append("/").append(total)
                    .append(" done, ").append(avail).append(" ready, ").append(locked).append(" locked; next: ")
                    .append(nextNodes).append("); ");
        }

        return "Player: " + profile.getPlayerName()
                + " | Class: " + profile.getPrimaryClass().getDisplayName()
                + " | Level: " + stats.get("level") + " (" + stats.get("rank") + ")"
                + " | Total XP: " + stats.get("totalXp")
                + " | Streak: " + stats.get("currentStreak")
                + " | Completed Missions: " + stats.get("completedMissions")
                + " | Pending Missions: " + stats.get("pendingMissions")
                + "\nInterests: " + profile.getTechnicalInterests()
                + "\nAcademic Goals: " + profile.getAcademicGoals()
                + "\nCareer Goals: " + profile.getCareerGoals()
                + "\nCustom Skill Trees: " + (!treeContext.isEmpty() ? treeContext : "None created yet")
                + "\nAssessed Attributes: " + assessedSummary
                + " | UNKNOWN Attributes: " + unknownAttrs + "/" + attrs.size();
    }
}
