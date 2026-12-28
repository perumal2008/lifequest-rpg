package com.perumal.lifequest.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.perumal.lifequest.common.BusinessException;
import com.perumal.lifequest.model.QuestionGenerationJob;
import com.perumal.lifequest.model.TnpscQuestion;
import com.perumal.lifequest.model.UserQuestionHistory;
import com.perumal.lifequest.repository.QuestionGenerationJobRepository;
import com.perumal.lifequest.repository.TnpscQuestionRepository;
import com.perumal.lifequest.repository.UserQuestionHistoryRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.time.Instant;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class GeminiQuestionService {

    private static final Logger log = LoggerFactory.getLogger(GeminiQuestionService.class);
    private static final int MAX_REPAIR_ROUNDS = 2;
    private static final int MAX_REQUESTS_PER_MINUTE = 10;

    private final TnpscQuestionRepository questionRepository;
    private final UserQuestionHistoryRepository historyRepository;
    private final QuestionGenerationJobRepository jobRepository;
    private final TnpscSyllabusService syllabusService;
    private final TnpscQuestionSelectionService selectionService;
    private final ObjectMapper objectMapper;
    private final RestClient restClient;

    private final boolean geminiEnabled;
    private final String geminiApiKey;
    private final String geminiModel;

    private final Map<String, List<Long>> userRateBuckets = new ConcurrentHashMap<>();

    public GeminiQuestionService(
            TnpscQuestionRepository questionRepository,
            UserQuestionHistoryRepository historyRepository,
            QuestionGenerationJobRepository jobRepository,
            TnpscSyllabusService syllabusService,
            TnpscQuestionSelectionService selectionService,
            ObjectMapper objectMapper,
            @Value("${app.gemini.enabled:false}") boolean geminiEnabled,
            @Value("${app.gemini.api-key:}") String geminiApiKey,
            @Value("${app.gemini.model:gemini-2.0-flash}") String geminiModel,
            @Value("${app.gemini.timeout-ms:20000}") int timeoutMs) {
        this.questionRepository = questionRepository;
        this.historyRepository = historyRepository;
        this.jobRepository = jobRepository;
        this.syllabusService = syllabusService;
        this.selectionService = selectionService;
        this.objectMapper = objectMapper;
        this.geminiEnabled = geminiEnabled;
        this.geminiApiKey = geminiApiKey != null ? geminiApiKey.trim() : "";
        this.geminiModel = (geminiModel != null && !geminiModel.isBlank()) ? geminiModel.trim() : "gemini-2.0-flash";

        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        int safeTimeout = Math.max(3000, timeoutMs);
        factory.setConnectTimeout(safeTimeout);
        factory.setReadTimeout(safeTimeout);
        this.restClient = RestClient.builder().requestFactory(factory).build();
    }

    public Map<String, Object> generatePracticeBatch(String userId,
                                                     String examGroup,
                                                     String subject,
                                                     String topic,
                                                     String difficulty,
                                                     String language,
                                                     int count) {
        String normGroup = normalizeGroup(examGroup);
        String normLang = "TA".equalsIgnoreCase(language) ? "TA" : "EN";
        String normDiff = (difficulty != null && !difficulty.isBlank()) ? difficulty.trim().toUpperCase() : "MEDIUM";
        String normSubject = (subject != null && !subject.isBlank()) ? subject.trim() : "General Studies";
        String normTopic = (topic != null && !topic.isBlank()) ? topic.trim() : "Indian Constitution & Governance";
        int safeCount = Math.max(1, Math.min(25, count));

        // Step 1: Try selecting unseen validated questions from MongoDB first (verified reference + cached AI)
        TnpscQuestionSelectionService.SelectionResult existing = selectionService.selectQuestions(
                userId, normGroup, normLang, normSubject, null, normTopic, null, normDiff,
                Set.of("VERIFIED_REFERENCE_QUESTION", "AI_GENERATED", "MANUALLY_CREATED"),
                safeCount, true
        );
        if (existing.questions().size() >= safeCount) {
            return Map.of(
                    "questions", existing.questions(),
                    "source", "VERIFIED_PRACTICE_BANK",
                    "aiGenerated", false,
                    "requestedCount", safeCount,
                    "notice", "Loaded " + safeCount + " unseen syllabus-mapped questions."
            );
        }

        // Step 2: Need fresh AI generation for the missing count (or full count if none unseen)
        int needed = safeCount - existing.questions().size();
        List<TnpscQuestion> combined = new ArrayList<>(existing.questions());

        if (!geminiEnabled || geminiApiKey.isBlank()) {
            // If we have NO Gemini configured, do NOT fake duplicates! Return clear failure or partial shortage error.
            throw new BusinessException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Gemini AI generation is not enabled on this server and only " + existing.questions().size()
                            + " of " + safeCount + " unseen questions exist for '" + normTopic + "'. Enable GEMINI_ENABLED=true or choose a broader topic.");
        }

        if (!allowRate(userId)) {
            throw new BusinessException(HttpStatus.TOO_MANY_REQUESTS,
                    "AI generation rate limit reached. Please wait a minute before generating another batch.");
        }

        String requestId = "GEN-" + UUID.randomUUID().toString().substring(0, 12).toUpperCase();
        QuestionGenerationJob job = new QuestionGenerationJob();
        job.setRequestId(requestId);
        job.setUserId(userId);
        job.setExamGroup(normGroup);
        job.setSubject(normSubject);
        job.setTopic(normTopic);
        job.setLanguage(normLang);
        job.setRequestedCount(needed);
        job.setProvider("gemini:" + geminiModel);
        job = jobRepository.save(job);

        List<String> coveragePlan = syllabusService.buildCoveragePlan(normSubject, normTopic, needed);
        List<TnpscQuestion> userSeenPool = loadUserSeenQuestions(userId);
        List<TnpscQuestion> generated = generateAndRepairWithSupplier(
                normGroup, normSubject, normTopic, normDiff, normLang,
                coveragePlan, combined, userSeenPool, job,
                (objectives, exclusionHints) -> {
                    String prompt = buildCoveragePrompt(normGroup, normSubject, normTopic, normDiff, normLang, objectives, exclusionHints);
                    return callGeminiApi(prompt);
                }
        );

        if (generated.size() < needed) {
            job.setStatus("FAILED");
            job.setGeneratedCount(generated.size());
            job.setCompletedAt(Instant.now());
            job.setErrorMessage("Generated only " + generated.size() + " of " + needed + " distinct validated questions.");
            jobRepository.save(job);
            throw new BusinessException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Could not generate the complete set of " + safeCount + " distinct questions for '" + normTopic + "'. Please retry.");
        }

        List<TnpscQuestion> savedNew = questionRepository.saveAll(generated);
        combined.addAll(savedNew);

        job.setStatus("COMPLETED");
        job.setGeneratedCount(savedNew.size());
        job.setCompletedAt(Instant.now());
        jobRepository.save(job);

        return Map.of(
                "requestId", requestId,
                "questions", combined,
                "source", "GEMINI_AI",
                "aiGenerated", true,
                "requestedCount", safeCount,
                "notice", "Generated " + savedNew.size() + " new AI practice questions (separate from official previous-year papers)."
        );
    }

    @FunctionalInterface
    public interface RawBatchSupplier {
        String generate(List<String> missingObjectives, List<String> exclusionTexts) throws Exception;
    }

    public List<TnpscQuestion> generateAndRepairWithSupplier(
            String examGroup,
            String subject,
            String topic,
            String difficulty,
            String language,
            List<String> coveragePlan,
            List<TnpscQuestion> existingInQuiz,
            List<TnpscQuestion> userSeenPool,
            QuestionGenerationJob job,
            RawBatchSupplier supplier) {

        List<TnpscQuestion> accepted = new ArrayList<>();
        List<String> remainingObjectives = new ArrayList<>(coveragePlan);
        int totalRejected = 0;

        for (int round = 0; round <= MAX_REPAIR_ROUNDS && !remainingObjectives.isEmpty(); round++) {
            if (round > 0 && job != null) {
                job.setRepairAttempts(round);
            }
            try {
                List<TnpscQuestion> allExclusions = new ArrayList<>(existingInQuiz);
                allExclusions.addAll(accepted);
                allExclusions.addAll(userSeenPool);
                List<String> exclusionSnippets = allExclusions.stream()
                        .map(TnpscQuestion::getQuestionText)
                        .filter(Objects::nonNull)
                        .limit(25)
                        .toList();

                String rawJson = supplier.generate(remainingObjectives, exclusionSnippets);
                List<TnpscQuestion> parsed = parseAndValidateBatch(rawJson, examGroup, subject, topic, difficulty, language);

                for (TnpscQuestion candidate : parsed) {
                    if (accepted.size() >= coveragePlan.size()) break;
                    if (selectionService.isNearDuplicateOfAny(candidate, existingInQuiz)
                            || selectionService.isNearDuplicateOfAny(candidate, accepted)
                            || selectionService.isNearDuplicateOfAny(candidate, userSeenPool)) {
                        totalRejected++;
                        continue;
                    }
                    accepted.add(candidate);
                }

                // Recompute remaining uncovered objectives
                remainingObjectives = new ArrayList<>();
                for (int i = accepted.size(); i < coveragePlan.size(); i++) {
                    remainingObjectives.add(coveragePlan.get(i));
                }
            } catch (Exception ex) {
                log.warn("Gemini generation/repair round {} failed: {}", round, ex.getMessage());
            }
        }

        if (job != null) {
            job.setRejectedDuplicates(totalRejected);
        }
        return accepted;
    }

    public List<TnpscQuestion> parseAndValidateBatch(String rawJson,
                                                     String examGroup,
                                                     String subject,
                                                     String topic,
                                                     String difficulty,
                                                     String language) throws Exception {
        if (rawJson == null || rawJson.isBlank()) {
            throw new IllegalArgumentException("Empty AI response");
        }
        String cleaned = stripMarkdownFences(rawJson.trim());
        List<Map<String, Object>> items = objectMapper.readValue(cleaned, new TypeReference<>() {});
        List<TnpscQuestion> valid = new ArrayList<>();

        for (Map<String, Object> item : items) {
            String qText = item.get("questionText") != null ? item.get("questionText").toString().trim() : "";
            String exp = item.get("explanation") != null ? item.get("explanation").toString().trim() : "";
            String obj = item.get("learningObjective") != null ? item.get("learningObjective").toString().trim() : topic;
            String hint = item.get("hint") != null ? item.get("hint").toString().trim() : "Eliminate clearly mismatched options based on syllabus principles.";
            String qType = item.get("questionType") != null ? item.get("questionType").toString().trim().toUpperCase() : "CONCEPTUAL";
            Object optsObj = item.get("options");
            Object idxObj = item.get("correctAnswerIndex");

            if (qText.isEmpty() || exp.isEmpty() || !(optsObj instanceof List<?> rawOpts) || rawOpts.size() != 4) {
                continue;
            }
            if (!(idxObj instanceof Number n)) {
                continue;
            }
            int correctIdx = n.intValue();
            if (correctIdx < 0 || correctIdx > 3) {
                continue;
            }

            List<String> options = new ArrayList<>();
            Set<String> uniqueOpts = new HashSet<>();
            boolean invalidOption = false;
            for (Object o : rawOpts) {
                String s = o != null ? o.toString().trim() : "";
                if (s.isEmpty() || !uniqueOpts.add(s.toLowerCase())) {
                    invalidOption = true;
                    break;
                }
                options.add(s);
            }
            if (invalidOption) {
                continue;
            }

            TnpscQuestion q = new TnpscQuestion();
            q.setQuestionId("AI-" + UUID.randomUUID().toString().substring(0, 12).toUpperCase());
            q.setExamGroup(examGroup);
            q.setSubject(subject);
            q.setTopic(topic);
            q.setSubtopic(topic);
            q.setLearningObjective(obj);
            q.setLanguage(language);
            q.setQuestionText(qText);
            q.setOptions(options);
            q.setCorrectAnswerIndex(correctIdx);
            q.setExplanation(exp);
            q.setHint(hint);
            q.setQuestionType(qType);

            List<String> optExps = new ArrayList<>();
            if (item.get("optionExplanations") instanceof List<?> rawOptExps && rawOptExps.size() == 4) {
                for (Object oe : rawOptExps) {
                    optExps.add(oe != null ? oe.toString().trim() : "");
                }
            } else {
                optExps = buildOptionExplanations(q);
            }
            q.setOptionExplanations(optExps);
            q.setQuestionOrigin("AI_GENERATED");
            q.setSource("AI_GENERATED");
            q.setVerificationStatus("AI_PRACTICE_CACHED");
            q.setDifficulty(difficulty);
            q.setContentFingerprint(selectionService.computeFingerprint(qText));
            q.setSemanticSignature(selectionService.computeSemanticSignature(qText));
            q.setCreatedAt(Instant.now());

            // Check internal batch near-duplicates right away
            if (!selectionService.isNearDuplicateOfAny(q, valid)) {
                valid.add(q);
            }
        }

        if (valid.isEmpty()) {
            throw new IllegalArgumentException("No valid distinct TNPSC questions found in JSON");
        }
        return valid;
    }

    public Map<String, Object> explainQuestion(String questionId, String language, Integer selectedOptionIndex) {
        String normLang = "TA".equalsIgnoreCase(language) ? "TA" : "EN";
        TnpscQuestion q = questionRepository.findByQuestionIdAndLanguage(questionId, normLang)
                .or(() -> questionRepository.findByQuestionIdAndLanguage(questionId, "EN"))
                .orElse(null);
        if (q == null) {
            return Map.of(
                    "explanation", "Question explanation unavailable.",
                    "optionExplanations", List.of(),
                    "revisionTip", "Review the official syllabus topic for this question."
            );
        }

        List<String> optExp = q.getOptionExplanations();
        if (optExp == null || optExp.size() != 4) {
            optExp = buildOptionExplanations(q);
        }

        boolean isCorrect = selectedOptionIndex != null && selectedOptionIndex == q.getCorrectAnswerIndex();
        String revisionTip = isCorrect
                ? "Strong recall! Reinforce " + q.getTopic() + " (" + q.getLearningObjective() + ") in weekly review."
                : "Weak objective detected: " + q.getTopic() + " — " + (q.getLearningObjective() != null ? q.getLearningObjective() : q.getSubject()) + ". Review and practice unseen questions.";

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("questionId", q.getQuestionId());
        res.put("correctAnswerIndex", q.getCorrectAnswerIndex());
        res.put("isCorrect", isCorrect);
        res.put("explanation", q.getExplanation());
        res.put("hint", q.getHint());
        res.put("optionExplanations", optExp);
        res.put("revisionTip", revisionTip);
        res.put("questionOrigin", q.getQuestionOrigin());
        return res;
    }

    @SuppressWarnings("unchecked")
    protected String callGeminiApi(String prompt) {
        String url = "https://generativelanguage.googleapis.com/v1beta/models/" + geminiModel + ":generateContent?key=" + geminiApiKey;
        Map<String, Object> body = Map.of(
                "contents", List.of(Map.of("role", "user", "parts", List.of(Map.of("text", prompt)))),
                "generationConfig", Map.of(
                        "temperature", 0.35,
                        "responseMimeType", "application/json"
                )
        );
        Map<String, Object> response = restClient.post()
                .uri(url)
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(Map.class);
        if (response == null) return "";
        Object candidatesObj = response.get("candidates");
        if (candidatesObj instanceof List<?> candidates && !candidates.isEmpty() && candidates.get(0) instanceof Map<?, ?> first) {
            Object contentObj = first.get("content");
            if (contentObj instanceof Map<?, ?> content && content.get("parts") instanceof List<?> parts && !parts.isEmpty()) {
                Object part0 = parts.get(0);
                if (part0 instanceof Map<?, ?> pMap && pMap.get("text") != null) {
                    return pMap.get("text").toString();
                }
            }
        }
        return "";
    }

    private String buildCoveragePrompt(String examGroup, String subject, String topic, String difficulty, String language,
                                       List<String> objectives, List<String> exclusionSnippets) {
        String langName = "TA".equals(language) ? "Tamil" : "English";
        StringBuilder sb = new StringBuilder();
        sb.append("Generate exactly ").append(objectives.size()).append(" genuinely distinct TNPSC ").append(examGroup)
                .append(" practice MCQs in ").append(langName)
                .append(" for Subject: '").append(subject).append("', Topic: '").append(topic)
                .append("', Difficulty: ").append(difficulty).append(".\n")
                .append("Each question MUST cover a DIFFERENT learning objective from this numbered list:\n");
        for (int i = 0; i < objectives.size(); i++) {
            sb.append(i + 1).append(". ").append(objectives.get(i)).append("\n");
        }
        sb.append("Vary question formats (FACTUAL, CONCEPTUAL, APPLICATION, CHRONOLOGY, CAUSE_EFFECT, NUMERICAL) and vary correctAnswerIndex (0..3).\n");
        if (!exclusionSnippets.isEmpty()) {
            sb.append("DO NOT repeat or paraphrase any of these already-seen questions:\n");
            for (String ex : exclusionSnippets) {
                sb.append("- ").append(ex).append("\n");
            }
        }
        sb.append("Return ONLY a valid JSON array of ").append(objectives.size()).append(" objects with fields: ")
                .append("questionText, options (array of 4 distinct strings), correctAnswerIndex (0..3), ")
                .append("explanation, hint, learningObjective, questionType, optionExplanations (array of 4 strings).");
        return sb.toString();
    }

    private List<TnpscQuestion> loadUserSeenQuestions(String userId) {
        if (userId == null) return List.of();
        List<String> ids = historyRepository.findByUserIdOrderByLastServedAtDesc(userId).stream()
                .limit(60)
                .map(UserQuestionHistory::getQuestionId)
                .toList();
        return ids.isEmpty() ? List.of() : questionRepository.findByQuestionIdIn(ids);
    }

    private List<String> buildOptionExplanations(TnpscQuestion q) {
        List<String> out = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            if (i == q.getCorrectAnswerIndex()) {
                out.add("Correct: " + q.getExplanation());
            } else {
                out.add("Incorrect: Does not satisfy the factual or conceptual criteria of " + q.getTopic() + ".");
            }
        }
        return out;
    }

    private boolean allowRate(String userId) {
        long now = System.currentTimeMillis();
        List<Long> timestamps = userRateBuckets.computeIfAbsent(userId, k -> Collections.synchronizedList(new ArrayList<>()));
        synchronized (timestamps) {
            timestamps.removeIf(ts -> now - ts > 60_000L);
            if (timestamps.size() >= MAX_REQUESTS_PER_MINUTE) {
                return false;
            }
            timestamps.add(now);
            return true;
        }
    }

    private String stripMarkdownFences(String raw) {
        if (raw.startsWith("```")) {
            int firstNewline = raw.indexOf('\n');
            int lastFence = raw.lastIndexOf("```");
            if (firstNewline > 0 && lastFence > firstNewline) {
                return raw.substring(firstNewline + 1, lastFence).trim();
            }
        }
        return raw;
    }

    private String normalizeGroup(String group) {
        if (group == null || group.isBlank()) return "GROUP_4";
        return group.trim().toUpperCase().replace(" ", "_").replace("/", "_");
    }
}
