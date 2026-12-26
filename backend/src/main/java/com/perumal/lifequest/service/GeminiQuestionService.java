package com.perumal.lifequest.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.perumal.lifequest.model.TnpscQuestion;
import com.perumal.lifequest.repository.TnpscQuestionRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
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
    private static final int MAX_RETRIES = 2;
    private static final int MAX_REQUESTS_PER_MINUTE = 10;

    private final TnpscQuestionRepository questionRepository;
    private final ObjectMapper objectMapper;
    private final RestClient restClient;

    private final boolean geminiEnabled;
    private final String geminiApiKey;
    private final String geminiModel;

    private final Map<String, List<Long>> userRateBuckets = new ConcurrentHashMap<>();

    public GeminiQuestionService(
            TnpscQuestionRepository questionRepository,
            ObjectMapper objectMapper,
            @Value("${app.gemini.enabled:false}") boolean geminiEnabled,
            @Value("${app.gemini.api-key:}") String geminiApiKey,
            @Value("${app.gemini.model:gemini-2.0-flash}") String geminiModel,
            @Value("${app.gemini.timeout-ms:20000}") int timeoutMs) {
        this.questionRepository = questionRepository;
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
        String normTopic = (topic != null && !topic.isBlank()) ? topic.trim() : "Indian Polity & Constitution";
        int safeCount = Math.max(1, Math.min(20, count));

        // 1. Check cached AI/verified questions first to avoid unnecessary Gemini calls
        List<TnpscQuestion> cached = questionRepository.findByExamGroupAndTopicAndLanguage(normGroup, normTopic, normLang);
        if (cached.size() >= safeCount) {
            List<TnpscQuestion> subset = cached.subList(0, safeCount);
            return Map.of(
                    "questions", subset,
                    "source", "CACHED_BANK",
                    "aiGenerated", false,
                    "notice", "Loaded from cached practice bank."
            );
        }

        // 2. Call Gemini if enabled, configured, and within rate limit
        if (geminiEnabled && !geminiApiKey.isBlank() && allowRate(userId)) {
            for (int attempt = 0; attempt <= MAX_RETRIES; attempt++) {
                try {
                    String prompt = buildQuestionPrompt(normGroup, normSubject, normTopic, normDiff, normLang, safeCount);
                    String raw = callGeminiApi(prompt);
                    List<TnpscQuestion> parsed = parseAndValidateBatch(raw, normGroup, normSubject, normTopic, normDiff, normLang);
                    if (!parsed.isEmpty()) {
                        List<TnpscQuestion> saved = questionRepository.saveAll(parsed);
                        log.info("Gemini generated and cached {} TNPSC practice questions (group={}, topic={}, lang={})",
                                saved.size(), normGroup, normTopic, normLang);
                        return Map.of(
                                "questions", saved,
                                "source", "GEMINI_AI",
                                "aiGenerated", true,
                                "notice", "AI-generated practice questions (not official TNPSC previous-year questions)."
                        );
                    }
                } catch (Exception ex) {
                    log.warn("Gemini question generation attempt {} failed: {}", attempt + 1, ex.getMessage());
                }
            }
        }

        // 3. Deterministic fallback if Gemini is disabled/unavailable/throttled
        List<TnpscQuestion> fallback = buildFallbackBatch(normGroup, normSubject, normTopic, normDiff, normLang, safeCount);
        List<TnpscQuestion> savedFallback = questionRepository.saveAll(fallback);
        return Map.of(
                "questions", savedFallback,
                "source", "RULE_BASED_FALLBACK",
                "aiGenerated", false,
                "notice", "Generated offline practice questions (Gemini unavailable or disabled)."
        );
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
                ? "Great accuracy! Reinforce " + q.getTopic() + " with a quick spaced-repetition check."
                : "Weak topic detected: " + q.getTopic() + " (" + q.getSubject() + "). Review the core concept and retry 5 practice questions.";

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("questionId", q.getQuestionId());
        res.put("correctAnswerIndex", q.getCorrectAnswerIndex());
        res.put("isCorrect", isCorrect);
        res.put("explanation", q.getExplanation());
        res.put("optionExplanations", optExp);
        res.put("revisionTip", revisionTip);
        res.put("source", q.getSource());
        return res;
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
        Set<String> seenTexts = new HashSet<>();
        List<TnpscQuestion> valid = new ArrayList<>();

        for (Map<String, Object> item : items) {
            String qText = item.get("questionText") != null ? item.get("questionText").toString().trim() : "";
            String exp = item.get("explanation") != null ? item.get("explanation").toString().trim() : "";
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
            boolean blankOption = false;
            for (Object o : rawOpts) {
                String s = o != null ? o.toString().trim() : "";
                if (s.isEmpty()) {
                    blankOption = true;
                    break;
                }
                options.add(s);
            }
            if (blankOption || !seenTexts.add(qText.toLowerCase())) {
                continue;
            }

            TnpscQuestion q = new TnpscQuestion();
            q.setQuestionId("AI-" + UUID.randomUUID().toString().substring(0, 12).toUpperCase());
            q.setExamGroup(examGroup);
            q.setSubject(subject);
            q.setTopic(topic);
            q.setSubtopic(topic);
            q.setLanguage(language);
            q.setQuestionText(qText);
            q.setOptions(options);
            q.setCorrectAnswerIndex(correctIdx);
            q.setExplanation(exp);

            List<String> optExps = new ArrayList<>();
            if (item.get("optionExplanations") instanceof List<?> rawOptExps && rawOptExps.size() == 4) {
                for (Object oe : rawOptExps) {
                    optExps.add(oe != null ? oe.toString().trim() : "");
                }
            } else {
                optExps = buildOptionExplanations(q);
            }
            q.setOptionExplanations(optExps);
            q.setSource("GEMINI_AI");
            q.setVerificationStatus("AI_PRACTICE_CACHED");
            q.setDifficulty(difficulty);
            q.setCreatedAt(Instant.now());
            valid.add(q);
        }

        if (valid.isEmpty()) {
            throw new IllegalArgumentException("No valid TNPSC questions found in JSON");
        }
        return valid;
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

    private String buildQuestionPrompt(String examGroup, String subject, String topic, String difficulty, String language, int count) {
        String langName = "TA".equals(language) ? "Tamil" : "English";
        return "Generate " + count + " original TNPSC " + examGroup + " practice multiple-choice questions in " + langName
                + " on Subject: '" + subject + "', Topic: '" + topic + "', Difficulty: " + difficulty + ".\n"
                + "Return ONLY a valid JSON array where each object has:\n"
                + "- questionText (non-empty string)\n"
                + "- options (array of exactly 4 distinct strings)\n"
                + "- correctAnswerIndex (integer 0 to 3)\n"
                + "- explanation (clear explanation of the correct answer)\n"
                + "- optionExplanations (array of 4 strings explaining why each option is right or wrong)\n"
                + "Do not claim these are official previous-year questions.";
    }

    private List<TnpscQuestion> buildFallbackBatch(String examGroup, String subject, String topic, String difficulty, String language, int count) {
        List<TnpscQuestion> list = new ArrayList<>();
        boolean isTamil = "TA".equals(language);
        for (int i = 1; i <= count; i++) {
            TnpscQuestion q = new TnpscQuestion();
            q.setQuestionId("FB-" + examGroup + "-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
            q.setExamGroup(examGroup);
            q.setSubject(subject);
            q.setTopic(topic);
            q.setSubtopic(topic);
            q.setLanguage(language);
            q.setDifficulty(difficulty);
            q.setSource("RULE_BASED_FALLBACK");
            q.setVerificationStatus("AI_PRACTICE_CACHED");

            if (isTamil) {
                q.setQuestionText("TNPSC " + examGroup + " பயிற்சி வினா #" + i + " (" + topic + "): சரியான கருத்தை தேர்ந்தெடுக்கவும்.");
                q.setOptions(List.of(
                        topic + " தொடர்பான அடிப்படை விதி மற்றும் அரசியலமைப்பு நோக்கம்",
                        "பொருத்தமற்ற நிர்வாக நடைமுறை",
                        "தவறான காலவரிசை ஒப்பீடு",
                        "மேற்கண்ட எதுவுமில்லை"
                ));
                q.setExplanation(topic + " பாடப்பிரிவில் அடிப்படை விதிகள் மற்றும் முக்கிய சரத்துகளை சரியாக புரிந்துகொள்வது அவசியம்.");
            } else {
                q.setQuestionText("TNPSC " + examGroup + " Practice Question #" + i + " (" + topic + "): Which statement accurately reflects the core syllabus principle?");
                q.setOptions(List.of(
                        "Core statutory and conceptual framework governing " + topic,
                        "Unrelated administrative exception not in " + subject,
                        "Chronologically inaccurate historical attribution",
                        "None of the above"
                ));
                q.setExplanation("In " + subject + " (" + topic + "), Option A accurately captures the standard TNPSC syllabus concept.");
            }
            q.setCorrectAnswerIndex(0);
            q.setOptionExplanations(buildOptionExplanations(q));
            q.setCreatedAt(Instant.now());
            list.add(q);
        }
        return list;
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
