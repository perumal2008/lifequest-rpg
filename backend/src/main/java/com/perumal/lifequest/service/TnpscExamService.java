package com.perumal.lifequest.service;

import com.perumal.lifequest.common.BusinessException;
import com.perumal.lifequest.model.*;
import com.perumal.lifequest.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class TnpscExamService {

    private final TnpscQuestionRepository questionRepository;
    private final TnpscExamPaperRepository paperRepository;
    private final TnpscMockTemplateRepository templateRepository;
    private final TnpscExamSessionRepository sessionRepository;
    private final TnpscUserAnswerRepository answerRepository;
    private final TnpscExamResultRepository resultRepository;
    private final TnpscQuestionReportRepository reportRepository;
    private final UserQuestionHistoryRepository historyRepository;
    private final TopicPerformanceRepository topicPerformanceRepository;
    private final UserAccountRepository userAccountRepository;
    private final TnpscQuestionSelectionService selectionService;
    private final GeminiQuestionService geminiQuestionService;
    private final XpLedgerService xpLedgerService;
    private final TnpscCatalogSeeder catalogSeeder;

    public TnpscExamService(TnpscQuestionRepository questionRepository,
                            TnpscExamPaperRepository paperRepository,
                            TnpscMockTemplateRepository templateRepository,
                            TnpscExamSessionRepository sessionRepository,
                            TnpscUserAnswerRepository answerRepository,
                            TnpscExamResultRepository resultRepository,
                            TnpscQuestionReportRepository reportRepository,
                            UserQuestionHistoryRepository historyRepository,
                            TopicPerformanceRepository topicPerformanceRepository,
                            UserAccountRepository userAccountRepository,
                            TnpscQuestionSelectionService selectionService,
                            GeminiQuestionService geminiQuestionService,
                            XpLedgerService xpLedgerService,
                            TnpscCatalogSeeder catalogSeeder) {
        this.questionRepository = questionRepository;
        this.paperRepository = paperRepository;
        this.templateRepository = templateRepository;
        this.sessionRepository = sessionRepository;
        this.answerRepository = answerRepository;
        this.resultRepository = resultRepository;
        this.reportRepository = reportRepository;
        this.historyRepository = historyRepository;
        this.topicPerformanceRepository = topicPerformanceRepository;
        this.userAccountRepository = userAccountRepository;
        this.selectionService = selectionService;
        this.geminiQuestionService = geminiQuestionService;
        this.xpLedgerService = xpLedgerService;
        this.catalogSeeder = catalogSeeder;
    }

    private void ensureCatalogReady() {
        if (templateRepository.count() == 0 || paperRepository.count() == 0) {
            catalogSeeder.ensureSeeded();
        }
    }

    public Map<String, Object> getExamsOverview(String userId) {
        ensureCatalogReady();
        List<Map<String, Object>> groups = List.of(
                Map.of("code", "GROUP_4", "label", "Group 4", "tamilLabel", "குரூப் 4", "questionCount", 200, "durationMinutes", 180),
                Map.of("code", "GROUP_1", "label", "Group 1", "tamilLabel", "குரூப் 1", "questionCount", 200, "durationMinutes", 180),
                Map.of("code", "GROUP_2", "label", "Group 2", "tamilLabel", "குரூப் 2", "questionCount", 200, "durationMinutes", 180),
                Map.of("code", "GROUP_2A", "label", "Group 2A", "tamilLabel", "குரூப் 2A", "questionCount", 200, "durationMinutes", 180),
                Map.of("code", "OTHERS", "label", "Others", "tamilLabel", "மற்ற தேர்வுகள்", "questionCount", 100, "durationMinutes", 90)
        );
        List<TnpscMockTemplate> templates = templateRepository.findAll();
        List<TnpscExamPaper> papers = paperRepository.findAllByOrderByExamGroupAscYearDesc();
        List<TnpscExamSession> activeSessions = sessionRepository.findByUserIdAndStatusOrderByStartedAtDesc(userId, "IN_PROGRESS");
        List<TnpscExamResult> recentResults = resultRepository.findByUserIdOrderByCreatedAtDesc(userId);
        long verifiedPyqCount = questionRepository.countByExamGroupAndQuestionOriginAndLanguage("GROUP_4", "OFFICIAL_PREVIOUS_YEAR", "EN");
        long verifiedPracticeCount = questionRepository.countByExamGroupAndQuestionOriginAndLanguage("GROUP_4", "VERIFIED_REFERENCE_QUESTION", "EN");

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("groups", groups);
        out.put("templates", templates);
        out.put("papers", papers);
        out.put("activeSessions", activeSessions);
        out.put("recentResults", recentResults.stream().limit(10).toList());
        out.put("verifiedPyqCount", verifiedPyqCount);
        out.put("verifiedPracticeCount", verifiedPracticeCount);
        return out;
    }

    public List<TnpscExamPaper> getPapers(String examGroup, Integer year) {
        ensureCatalogReady();
        List<TnpscExamPaper> list = (examGroup != null && !examGroup.isBlank())
                ? paperRepository.findByExamGroupOrderByYearDesc(examGroup.trim().toUpperCase())
                : paperRepository.findAllByOrderByExamGroupAscYearDesc();
        if (year != null) {
            list = list.stream().filter(p -> year.equals(p.getYear())).toList();
        }
        return list;
    }

    public Map<String, Object> getPaper(String id) {
        ensureCatalogReady();
        TnpscExamPaper paper = paperRepository.findById(id)
                .or(() -> paperRepository.findByPaperCode(id))
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Paper not found"));
        return Map.of("paper", paper);
    }

    public Map<String, Object> getPreviousYearQuestions(String userId, String examGroup, Integer year, String subject, String topic, String language, int limit) {
        ensureCatalogReady();
        String normGroup = (examGroup != null && !examGroup.isBlank()) ? examGroup.trim().toUpperCase() : "GROUP_4";
        String normLang = "TA".equalsIgnoreCase(language) ? "TA" : "EN";

        List<TnpscQuestion> pyqs = questionRepository.findByExamGroupAndQuestionOriginAndLanguage(normGroup, "OFFICIAL_PREVIOUS_YEAR", normLang)
                .stream()
                .filter(q -> "SOURCE_VERIFIED".equals(q.getVerificationStatus()) || "ANSWER_KEY_VERIFIED".equals(q.getVerificationStatus()))
                .filter(q -> year == null || year.equals(q.getYear()))
                .filter(q -> subject == null || subject.isBlank() || subject.equalsIgnoreCase(q.getSubject()))
                .filter(q -> topic == null || topic.isBlank() || (q.getTopic() != null && q.getTopic().toLowerCase().contains(topic.toLowerCase())))
                .sorted(Comparator.comparing(TnpscQuestion::getYear, Comparator.nullsLast(Comparator.reverseOrder()))
                        .thenComparing(TnpscQuestion::getOriginalQuestionNumber, Comparator.nullsLast(Comparator.naturalOrder())))
                .limit(Math.max(1, Math.min(200, limit)))
                .toList();

        return Map.of(
                "questions", pyqs,
                "total", pyqs.size(),
                "origin", "OFFICIAL_PREVIOUS_YEAR",
                "notice", pyqs.isEmpty()
                        ? "No verified official previous-year questions are imported for this filter yet. AI or practice questions are never disguised as official PYQs."
                        : "Showing verified official previous-year questions with primary source provenance."
        );
    }

    public Map<String, Object> getPracticeQuestions(String userId, String examGroup, String subject, String unit, String topic, String difficulty, String language, int count) {
        ensureCatalogReady();
        TnpscQuestionSelectionService.SelectionResult sel = selectionService.selectQuestions(
                userId, examGroup, language, subject, unit, topic, null, difficulty,
                Set.of("VERIFIED_REFERENCE_QUESTION", "AI_GENERATED", "MANUALLY_CREATED"),
                Math.max(1, Math.min(50, count)), true
        );
        return Map.of(
                "questions", sel.questions(),
                "requestedCount", sel.requestedCount(),
                "shortageCount", sel.shortageCount(),
                "shortageMessage", sel.shortageMessage() != null ? sel.shortageMessage() : ""
        );
    }

    @SuppressWarnings("unchecked")
    public Map<String, Object> generateQuizSession(String userId, Map<String, Object> req) {
        ensureCatalogReady();
        String quizMode = req.get("quizMode") != null ? req.get("quizMode").toString().toUpperCase() : "TOPIC_PRACTICE";
        String examGroup = req.get("examGroup") != null ? req.get("examGroup").toString().toUpperCase() : "GROUP_4";
        String language = req.get("language") != null && "TA".equalsIgnoreCase(req.get("language").toString()) ? "TA" : "EN";
        String subject = req.get("subject") != null ? req.get("subject").toString() : null;
        String unit = req.get("unit") != null ? req.get("unit").toString() : null;
        String topic = req.get("topic") != null ? req.get("topic").toString() : null;
        String difficulty = req.get("difficulty") != null ? req.get("difficulty").toString() : "MEDIUM";
        int count = req.get("count") instanceof Number n ? Math.max(1, Math.min(200, n.intValue())) : 10;

        List<TnpscQuestion> chosen;
        String sessionMode = "PRACTICE";
        String title;
        int durationMinutes = 0;

        if ("AI_QUIZ".equals(quizMode)) {
            Map<String, Object> aiRes = geminiQuestionService.generatePracticeBatch(
                    userId, examGroup, subject != null ? subject : "General Studies",
                    topic != null ? topic : "Indian Constitution & Governance",
                    difficulty, language, Math.min(25, count)
            );
            chosen = (List<TnpscQuestion>) aiRes.get("questions");
            title = "AI Topic Quiz: " + (topic != null ? topic : subject);
        } else if ("PREVIOUS_YEAR".equals(quizMode)) {
            Integer year = req.get("year") instanceof Number yn ? yn.intValue() : null;
            List<TnpscQuestion> pyqs = (List<TnpscQuestion>) getPreviousYearQuestions(userId, examGroup, year, subject, topic, language, count).get("questions");
            if (pyqs.isEmpty()) {
                throw new BusinessException(HttpStatus.NOT_FOUND, "No verified official previous-year questions available for this filter.");
            }
            chosen = pyqs;
            sessionMode = "EXAM".equalsIgnoreCase(String.valueOf(req.get("deliveryMode"))) ? "EXAM" : "PRACTICE";
            durationMinutes = "EXAM".equals(sessionMode) ? Math.max(15, chosen.size()) : 0;
            title = "Official PYQ" + (year != null ? " (" + year + ")" : "");
        } else if ("WEAK_TOPICS".equals(quizMode)) {
            List<TopicPerformance> weak = topicPerformanceRepository.findByUserIdOrderByWeaknessScoreDesc(userId);
            String targetTopic = !weak.isEmpty() ? weak.get(0).getTopic() : topic;
            TnpscQuestionSelectionService.SelectionResult sel = selectionService.selectQuestions(
                    userId, examGroup, language, null, null, targetTopic, null, null,
                    Set.of("VERIFIED_REFERENCE_QUESTION", "AI_GENERATED", "MANUALLY_CREATED"),
                    count, true
            );
            chosen = sel.questions();
            if (chosen.isEmpty()) {
                throw new BusinessException(HttpStatus.NOT_FOUND, sel.shortageMessage() != null ? sel.shortageMessage() : "No unseen weak-topic questions found.");
            }
            title = "Weak Topic Practice" + (targetTopic != null ? ": " + targetTopic : "");
        } else {
            TnpscQuestionSelectionService.SelectionResult sel = selectionService.selectQuestions(
                    userId, examGroup, language, subject, unit, topic, null, "ALL".equalsIgnoreCase(difficulty) ? null : difficulty,
                    Set.of("VERIFIED_REFERENCE_QUESTION", "AI_GENERATED", "MANUALLY_CREATED"),
                    count, true
            );
            chosen = sel.questions();
            if (chosen.isEmpty()) {
                throw new BusinessException(HttpStatus.NOT_FOUND, sel.shortageMessage() != null ? sel.shortageMessage() : "No unseen questions match this filter.");
            }
            title = "Topic Practice" + (topic != null ? ": " + topic : (subject != null ? ": " + subject : ""));
        }

        List<String> qIds = chosen.stream().map(TnpscQuestion::getQuestionId).toList();
        Map<String, Object> sessionReq = new LinkedHashMap<>();
        sessionReq.put("mode", sessionMode);
        sessionReq.put("examGroup", examGroup);
        sessionReq.put("language", language);
        sessionReq.put("title", title);
        sessionReq.put("durationMinutes", durationMinutes);
        sessionReq.put("questionIds", qIds);
        return createSession(userId, sessionReq);
    }

    public Map<String, Object> createSession(String userId, Map<String, Object> req) {
        ensureCatalogReady();
        String mode = req.get("mode") != null && "PRACTICE".equalsIgnoreCase(req.get("mode").toString()) ? "PRACTICE" : "EXAM";
        String language = req.get("language") != null && "TA".equalsIgnoreCase(req.get("language").toString()) ? "TA" : "EN";
        String paperId = req.get("paperId") != null ? req.get("paperId").toString() : null;
        String templateId = req.get("templateId") != null ? req.get("templateId").toString() : null;
        String examGroup = req.get("examGroup") != null ? req.get("examGroup").toString().toUpperCase() : "GROUP_4";

        List<String> questionIds = new ArrayList<>();
        String title;
        int durationMinutes;

        if (paperId != null && !paperId.isBlank()) {
            TnpscExamPaper paper = paperRepository.findById(paperId)
                    .or(() -> paperRepository.findByPaperCode(paperId))
                    .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Paper not found"));
            examGroup = paper.getExamGroup();
            title = paper.getTitle() + (mode.equals("PRACTICE") ? " (Practice)" : " (Mock Exam)");
            durationMinutes = mode.equals("EXAM") ? paper.getDurationMinutes() : 0;
            if (!paper.getQuestionIds().isEmpty()) {
                questionIds.addAll(paper.getQuestionIds());
            } else {
                // Only load verified OFFICIAL_PREVIOUS_YEAR questions for this year!
                List<TnpscQuestion> pyqs = questionRepository.findByExamGroupAndQuestionOriginAndLanguage(examGroup, "OFFICIAL_PREVIOUS_YEAR", language)
                        .stream()
                        .filter(q -> paper.getYear() != null && paper.getYear().equals(q.getYear()))
                        .filter(q -> "SOURCE_VERIFIED".equals(q.getVerificationStatus()) || "ANSWER_KEY_VERIFIED".equals(q.getVerificationStatus()))
                        .toList();
                if (pyqs.isEmpty()) {
                    throw new BusinessException(HttpStatus.NOT_FOUND,
                            "No verified official previous-year questions are imported for " + paper.getTitle() + " yet.");
                }
                questionIds.addAll(pyqs.stream().map(TnpscQuestion::getQuestionId).toList());
            }
        } else if (templateId != null && !templateId.isBlank()) {
            TnpscMockTemplate tpl = templateRepository.findById(templateId)
                    .or(() -> templateRepository.findByTemplateCode(templateId))
                    .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Mock template not found"));
            examGroup = tpl.getExamGroup();
            title = tpl.getTitle() + (mode.equals("PRACTICE") ? " (Practice)" : "");
            durationMinutes = mode.equals("EXAM") ? tpl.getDurationMinutes() : 0;
            questionIds.addAll(pickDistinctQuestionIds(userId, examGroup, language, tpl.getQuestionCount()));
        } else if (req.get("questionIds") instanceof List<?> customIds && !customIds.isEmpty()) {
            for (Object o : customIds) {
                if (o != null) questionIds.add(o.toString());
            }
            title = req.get("title") != null ? req.get("title").toString() : "TNPSC Custom Practice";
            durationMinutes = req.get("durationMinutes") instanceof Number dm ? dm.intValue() : (mode.equals("EXAM") ? 60 : 0);
        } else {
            int count = req.get("questionCount") instanceof Number n ? Math.max(1, Math.min(200, n.intValue())) : 25;
            title = "TNPSC " + examGroup.replace("_", " ") + (mode.equals("PRACTICE") ? " Practice" : " Mock Test");
            durationMinutes = mode.equals("EXAM") ? Math.max(15, count) : 0;
            questionIds.addAll(pickDistinctQuestionIds(userId, examGroup, language, count));
        }

        if (questionIds.isEmpty()) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "No distinct unseen questions available for the selected configuration.");
        }

        Instant now = Instant.now();
        TnpscExamSession session = new TnpscExamSession();
        session.setUserId(userId);
        session.setMode(mode);
        session.setExamGroup(examGroup);
        session.setPaperId(paperId);
        session.setTemplateId(templateId);
        session.setTitle(title);
        session.setLanguage(language);
        session.setQuestionIds(questionIds);
        session.setTotalQuestions(questionIds.size());
        session.setDurationMinutes(durationMinutes);
        session.setStartedAt(now);
        session.setExpiresAt("EXAM".equals(mode) && durationMinutes > 0 ? now.plusSeconds(durationMinutes * 60L) : null);
        session.setStatus("IN_PROGRESS");
        session = sessionRepository.save(session);

        List<TnpscUserAnswer> answers = new ArrayList<>(questionIds.size());
        for (int i = 0; i < questionIds.size(); i++) {
            TnpscUserAnswer ans = new TnpscUserAnswer();
            ans.setSessionId(session.getId());
            ans.setUserId(userId);
            ans.setQuestionId(questionIds.get(i));
            ans.setVisited(i == 0);
            ans.setPaletteStatus(i == 0 ? "NOT_ANSWERED" : "NOT_VISITED");
            ans.setUpdatedAt(now);
            answers.add(ans);
        }
        answerRepository.saveAll(answers);

        return buildSessionPayload(session, language);
    }

    public Map<String, Object> getSession(String userId, String sessionId, String requestedLang) {
        TnpscExamSession session = requireOwnedSession(userId, sessionId);
        checkAndAutoSubmitIfExpired(session);
        if (requestedLang != null && ("EN".equalsIgnoreCase(requestedLang) || "TA".equalsIgnoreCase(requestedLang))) {
            String normLang = requestedLang.toUpperCase();
            if (!normLang.equals(session.getLanguage()) && "IN_PROGRESS".equals(session.getStatus())) {
                session.setLanguage(normLang);
                session = sessionRepository.save(session);
            }
        }
        return buildSessionPayload(session, session.getLanguage());
    }

    public Map<String, Object> saveAnswer(String userId, String sessionId, Map<String, Object> req) {
        TnpscExamSession session = requireOwnedSession(userId, sessionId);
        if (checkAndAutoSubmitIfExpired(session)) {
            throw new BusinessException(HttpStatus.CONFLICT, "Examination time expired and session was auto-submitted.");
        }
        if (!"IN_PROGRESS".equals(session.getStatus())) {
            throw new BusinessException(HttpStatus.CONFLICT, "Examination is already submitted and locked.");
        }

        String questionId = req.get("questionId") != null ? req.get("questionId").toString() : null;
        if (questionId == null || !session.getQuestionIds().contains(questionId)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "Invalid questionId for this session");
        }

        Integer selectedIdx = req.get("selectedOptionIndex") instanceof Number n ? n.intValue() : null;
        if (selectedIdx != null && (selectedIdx < 0 || selectedIdx > 3)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "selectedOptionIndex must be between 0 and 3");
        }

        TnpscUserAnswer ans = answerRepository.findBySessionIdAndQuestionId(sessionId, questionId)
                .orElseGet(() -> {
                    TnpscUserAnswer created = new TnpscUserAnswer();
                    created.setSessionId(sessionId);
                    created.setUserId(userId);
                    created.setQuestionId(questionId);
                    return created;
                });

        ans.setVisited(true);
        ans.setSelectedOptionIndex(selectedIdx);
        ans.setPaletteStatus(computePaletteStatus(true, selectedIdx, ans.isMarkedForReview()));
        ans.setUpdatedAt(Instant.now());
        answerRepository.save(ans);

        if (req.get("currentQuestionIndex") instanceof Number idxNum) {
            int idx = Math.max(0, Math.min(session.getTotalQuestions() - 1, idxNum.intValue()));
            session.setCurrentQuestionIndex(idx);
            sessionRepository.save(session);
        }

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("answer", ans);
        res.put("remainingSeconds", computeRemainingSeconds(session));

        if ("PRACTICE".equals(session.getMode()) && selectedIdx != null) {
            TnpscQuestion q = loadQuestionWithFallback(questionId, session.getLanguage());
            if (q != null) {
                res.put("practiceFeedback", Map.of(
                        "isCorrect", selectedIdx == q.getCorrectAnswerIndex(),
                        "correctAnswerIndex", q.getCorrectAnswerIndex(),
                        "explanation", q.getExplanation(),
                        "hint", q.getHint() != null ? q.getHint() : "",
                        "optionExplanations", q.getOptionExplanations()
                ));
            }
        }
        return res;
    }

    public Map<String, Object> toggleReview(String userId, String sessionId, Map<String, Object> req) {
        TnpscExamSession session = requireOwnedSession(userId, sessionId);
        if (checkAndAutoSubmitIfExpired(session)) {
            throw new BusinessException(HttpStatus.CONFLICT, "Examination time expired and session was auto-submitted.");
        }
        if (!"IN_PROGRESS".equals(session.getStatus())) {
            throw new BusinessException(HttpStatus.CONFLICT, "Examination is already submitted and locked.");
        }

        String questionId = req.get("questionId") != null ? req.get("questionId").toString() : null;
        if (questionId == null || !session.getQuestionIds().contains(questionId)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "Invalid questionId");
        }
        boolean marked = req.get("markedForReview") instanceof Boolean b ? b : true;

        TnpscUserAnswer ans = answerRepository.findBySessionIdAndQuestionId(sessionId, questionId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Answer state not found"));
        ans.setVisited(true);
        ans.setMarkedForReview(marked);
        ans.setPaletteStatus(computePaletteStatus(true, ans.getSelectedOptionIndex(), marked));
        ans.setUpdatedAt(Instant.now());
        answerRepository.save(ans);

        return Map.of("answer", ans);
    }

    public TnpscExamResult submitSession(String userId, String sessionId) {
        TnpscExamSession session = requireOwnedSession(userId, sessionId);
        if (!"IN_PROGRESS".equals(session.getStatus())) {
            return resultRepository.findBySessionIdAndUserId(sessionId, userId)
                    .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Result not found"));
        }
        boolean expired = "EXAM".equals(session.getMode()) && session.getExpiresAt() != null
                && Instant.now().isAfter(session.getExpiresAt());
        return finalizeSession(session, expired ? "AUTO_SUBMITTED" : "SUBMITTED");
    }

    public TnpscExamResult getResult(String userId, String idOrSessionId) {
        return resultRepository.findBySessionIdAndUserId(idOrSessionId, userId)
                .or(() -> resultRepository.findByIdAndUserId(idOrSessionId, userId))
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "TNPSC result not found"));
    }

    public Map<String, Object> getPerformanceAnalytics(String userId) {
        List<TopicPerformance> topics = topicPerformanceRepository.findByUserIdOrderByWeaknessScoreDesc(userId);
        List<TnpscExamResult> results = resultRepository.findByUserIdOrderByCreatedAtDesc(userId);
        List<UserQuestionHistory> history = historyRepository.findByUserIdOrderByLastServedAtDesc(userId);

        List<TopicPerformance> weakTopics = topics.stream()
                .filter(t -> t.getAccuracyPercent() < 70.0 || t.getIncorrectCount() > 0)
                .limit(8)
                .toList();

        return Map.of(
                "topicPerformance", topics,
                "weakTopics", weakTopics,
                "totalQuestionsPracticed", history.size(),
                "totalQuizzesCompleted", results.size(),
                "recentResults", results.stream().limit(10).toList()
        );
    }

    public List<UserQuestionHistory> getQuestionHistory(String userId) {
        return historyRepository.findByUserIdOrderByLastServedAtDesc(userId);
    }

    public Map<String, Object> adminImportQuestions(String userId, List<Map<String, Object>> items) {
        requireAdmin(userId);
        if (items == null || items.isEmpty()) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "Import batch cannot be empty");
        }

        int imported = 0;
        int duplicatesSkipped = 0;
        List<String> errors = new ArrayList<>();

        for (int i = 0; i < items.size(); i++) {
            Map<String, Object> item = items.get(i);
            String origin = item.get("questionOrigin") != null ? item.get("questionOrigin").toString().toUpperCase() : "MANUALLY_CREATED";
            String lang = item.get("language") != null && "TA".equalsIgnoreCase(item.get("language").toString()) ? "TA" : "EN";
            String qText = item.get("questionText") != null ? item.get("questionText").toString().trim() : "";
            String exp = item.get("explanation") != null ? item.get("explanation").toString().trim() : "";

            if (qText.isEmpty() || exp.isEmpty()) {
                errors.add("Row " + i + ": missing questionText or explanation");
                continue;
            }
            if ("OFFICIAL_PREVIOUS_YEAR".equals(origin)) {
                if (!(item.get("year") instanceof Number) || item.get("sourceReference") == null || item.get("sourceReference").toString().isBlank()) {
                    errors.add("Row " + i + ": OFFICIAL_PREVIOUS_YEAR requires verifiable year and sourceReference");
                    continue;
                }
            }

            String fp = selectionService.computeFingerprint(qText);
            if (questionRepository.findFirstByContentFingerprintAndLanguage(fp, lang).isPresent()) {
                duplicatesSkipped++;
                continue;
            }

            @SuppressWarnings("unchecked")
            List<String> opts = item.get("options") instanceof List<?> raw ? raw.stream().map(Object::toString).toList() : List.of();
            if (opts.size() != 4) {
                errors.add("Row " + i + ": must have exactly 4 options");
                continue;
            }
            int correctIdx = item.get("correctAnswerIndex") instanceof Number n ? n.intValue() : -1;
            if (correctIdx < 0 || correctIdx > 3) {
                errors.add("Row " + i + ": invalid correctAnswerIndex");
                continue;
            }

            TnpscQuestion q = new TnpscQuestion();
            q.setQuestionId(item.get("questionId") != null ? item.get("questionId").toString()
                    : ("IMP-" + UUID.randomUUID().toString().substring(0, 10).toUpperCase()));
            q.setExamGroup(item.getOrDefault("examGroup", "GROUP_4").toString().toUpperCase());
            q.setSubject(item.getOrDefault("subject", "General Studies").toString());
            q.setUnit(item.getOrDefault("unit", "General").toString());
            q.setTopic(item.getOrDefault("topic", "General").toString());
            q.setSubtopic(item.getOrDefault("subtopic", "General").toString());
            q.setLearningObjective(item.getOrDefault("learningObjective", q.getTopic()).toString());
            q.setLanguage(lang);
            q.setQuestionText(qText);
            q.setOptions(opts);
            q.setCorrectAnswerIndex(correctIdx);
            q.setExplanation(exp);
            q.setQuestionOrigin(origin);
            q.setSource(origin);
            q.setVerificationStatus("OFFICIAL_PREVIOUS_YEAR".equals(origin) ? "SOURCE_VERIFIED" : "UNVERIFIED");
            if (item.get("year") instanceof Number yr) q.setYear(yr.intValue());
            if (item.get("paperCode") != null) q.setPaperCode(item.get("paperCode").toString());
            if (item.get("originalQuestionNumber") instanceof Number qn) q.setOriginalQuestionNumber(qn.intValue());
            if (item.get("sourceReference") != null) q.setSourceReference(item.get("sourceReference").toString());
            if (item.get("pageNumber") instanceof Number pg) q.setPageNumber(pg.intValue());
            q.setContentFingerprint(fp);
            q.setSemanticSignature(selectionService.computeSemanticSignature(qText));
            q.setCreatedAt(Instant.now());
            questionRepository.save(q);
            imported++;
        }

        return Map.of("imported", imported, "duplicatesSkipped", duplicatesSkipped, "errors", errors);
    }

    public TnpscQuestion adminVerifyQuestion(String userId, Map<String, Object> req) {
        requireAdmin(userId);
        String qid = req.get("questionId") != null ? req.get("questionId").toString() : "";
        String lang = req.get("language") != null ? req.get("language").toString().toUpperCase() : "EN";
        String status = req.get("verificationStatus") != null ? req.get("verificationStatus").toString().toUpperCase() : "ANSWER_KEY_VERIFIED";
        TnpscQuestion q = questionRepository.findByQuestionIdAndLanguage(qid, lang)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Question not found"));
        q.setVerificationStatus(status);
        q.setVersion(q.getVersion() + 1);
        return questionRepository.save(q);
    }

    private void requireAdmin(String userId) {
        UserAccount acc = userAccountRepository.findById(userId)
                .orElseThrow(() -> new BusinessException(HttpStatus.UNAUTHORIZED, "User not found"));
        if (!"ADMIN".equalsIgnoreCase(acc.getRole()) && !"ROLE_ADMIN".equalsIgnoreCase(acc.getRole())) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "Administrator privileges required for question bank import/verification");
        }
    }

    public TnpscQuestionReport reportQuestion(String userId, Map<String, String> req) {
        TnpscQuestionReport report = new TnpscQuestionReport();
        report.setUserId(userId);
        report.setQuestionId(req.get("questionId"));
        report.setSessionId(req.get("sessionId"));
        report.setReason(req.getOrDefault("reason", "INCORRECT_ANSWER_OR_TYPO"));
        report.setDetails(req.getOrDefault("details", ""));
        report.setStatus("OPEN");
        report.setCreatedAt(Instant.now());
        return reportRepository.save(report);
    }

    private boolean checkAndAutoSubmitIfExpired(TnpscExamSession session) {
        if ("IN_PROGRESS".equals(session.getStatus())
                && "EXAM".equals(session.getMode())
                && session.getExpiresAt() != null
                && Instant.now().isAfter(session.getExpiresAt())) {
            finalizeSession(session, "AUTO_SUBMITTED");
            return true;
        }
        return false;
    }

    private TnpscExamResult finalizeSession(TnpscExamSession session, String finalStatus) {
        Instant now = Instant.now();
        session.setStatus(finalStatus);
        session.setSubmittedAt(now);
        sessionRepository.save(session);

        Optional<TnpscExamResult> existing = resultRepository.findBySessionIdAndUserId(session.getId(), session.getUserId());
        if (existing.isPresent()) {
            return existing.get();
        }

        List<TnpscUserAnswer> userAnswers = answerRepository.findBySessionIdAndUserId(session.getId(), session.getUserId());
        Map<String, TnpscUserAnswer> ansByQid = userAnswers.stream()
                .collect(Collectors.toMap(TnpscUserAnswer::getQuestionId, a -> a, (a, b) -> a));

        Map<String, TnpscQuestion> qMap = loadQuestionsMap(session.getQuestionIds(), session.getLanguage());

        int correct = 0;
        int incorrect = 0;
        int unanswered = 0;

        Map<String, int[]> subjStats = new LinkedHashMap<>();
        Map<String, int[]> topicStats = new LinkedHashMap<>();
        Map<String, String> topicToSubj = new HashMap<>();
        Map<String, String> topicToUnit = new HashMap<>();
        List<Map<String, Object>> reviewItems = new ArrayList<>();

        for (int i = 0; i < session.getQuestionIds().size(); i++) {
            String qid = session.getQuestionIds().get(i);
            TnpscQuestion q = qMap.get(qid);
            if (q == null) continue;

            TnpscUserAnswer ua = ansByQid.get(qid);
            Integer sel = ua != null ? ua.getSelectedOptionIndex() : null;
            String status;
            if (sel == null) {
                unanswered++;
                status = "UNANSWERED";
            } else if (sel == q.getCorrectAnswerIndex()) {
                correct++;
                status = "CORRECT";
            } else {
                incorrect++;
                status = "INCORRECT";
            }

            // Record user question history & topic performance
            recordQuestionHistory(session.getUserId(), q, status, now);

            String subj = q.getSubject() != null ? q.getSubject() : "General Studies";
            String topic = q.getTopic() != null ? q.getTopic() : "General";
            topicToSubj.putIfAbsent(topic, subj);
            topicToUnit.putIfAbsent(topic, q.getUnit());

            int[] sArr = subjStats.computeIfAbsent(subj, k -> new int[3]);
            sArr[0]++;
            if ("CORRECT".equals(status)) sArr[1]++;
            else if ("INCORRECT".equals(status)) sArr[2]++;

            int[] tArr = topicStats.computeIfAbsent(topic, k -> new int[3]);
            tArr[0]++;
            if ("CORRECT".equals(status)) tArr[1]++;
            else if ("INCORRECT".equals(status)) tArr[2]++;

            Map<String, Object> rev = new LinkedHashMap<>();
            rev.put("index", i + 1);
            rev.put("questionId", qid);
            rev.put("subject", subj);
            rev.put("topic", topic);
            rev.put("learningObjective", q.getLearningObjective());
            rev.put("questionOrigin", q.getQuestionOrigin());
            rev.put("questionText", q.getQuestionText());
            rev.put("options", q.getOptions());
            rev.put("selectedOptionIndex", sel);
            rev.put("correctAnswerIndex", q.getCorrectAnswerIndex());
            rev.put("explanation", q.getExplanation());
            rev.put("optionExplanations", q.getOptionExplanations());
            rev.put("status", status);
            reviewItems.add(rev);
        }

        // Persist TopicPerformance updates
        for (Map.Entry<String, int[]> e : topicStats.entrySet()) {
            String topic = e.getKey();
            int[] arr = e.getValue();
            updateTopicPerformance(session.getUserId(), session.getExamGroup(),
                    topicToSubj.getOrDefault(topic, "General Studies"),
                    topicToUnit.get(topic), topic, arr[0], arr[1], arr[2], now);
        }

        int total = session.getTotalQuestions();
        double accuracy = total > 0 ? Math.round((correct * 10000.0) / total) / 100.0 : 0.0;
        double marks = correct * 1.5;
        long spentSec = session.getStartedAt() != null ? Math.max(1L, Duration.between(session.getStartedAt(), now).getSeconds()) : 0L;

        TnpscExamResult result = new TnpscExamResult();
        result.setSessionId(session.getId());
        result.setUserId(session.getUserId());
        result.setExamGroup(session.getExamGroup());
        result.setTitle(session.getTitle());
        result.setMode(session.getMode());
        result.setTotalQuestions(total);
        result.setCorrectCount(correct);
        result.setIncorrectCount(incorrect);
        result.setUnansweredCount(unanswered);
        result.setTotalMarks(marks);
        result.setAccuracyPercent(accuracy);
        result.setTimeSpentSeconds(spentSec);
        result.setSubjectBreakdown(toBreakdownMap(subjStats));
        result.setTopicBreakdown(toBreakdownMap(topicStats));
        result.setReviewItems(reviewItems);
        result.setCreatedAt(now);
        result = resultRepository.save(result);

        long xp = Math.max(10L, Math.min(120L, Math.round(accuracy)));
        xpLedgerService.awardVerifiedXp(
                session.getUserId(),
                session.getId(),
                session.getExamGroup(),
                Enums.ActivityCategory.STUDY,
                xp,
                "Completed TNPSC " + session.getTitle() + " (" + correct + "/" + total + " correct)",
                "TNPSC:" + session.getId(),
                "TNPSC Quiz completed: " + session.getTitle()
        );

        return result;
    }

    private void recordQuestionHistory(String userId, TnpscQuestion q, String status, Instant now) {
        UserQuestionHistory hist = historyRepository.findByUserIdAndQuestionId(userId, q.getQuestionId())
                .orElseGet(UserQuestionHistory::new);
        hist.setUserId(userId);
        hist.setQuestionId(q.getQuestionId());
        hist.setContentFingerprint(selectionService.ensureFingerprint(q));
        hist.setSemanticSignature(selectionService.ensureSemanticSignature(q));
        hist.setSubject(q.getSubject());
        hist.setTopic(q.getTopic());
        hist.setLearningObjective(q.getLearningObjective());
        hist.setLastServedAt(now);
        if (!"UNANSWERED".equals(status)) {
            hist.setAttempts(hist.getAttempts() + 1);
            boolean ok = "CORRECT".equals(status);
            if (ok) hist.setCorrectAttempts(hist.getCorrectAttempts() + 1);
            hist.setLastCorrect(ok);
        }
        historyRepository.save(hist);
    }

    private void updateTopicPerformance(String userId, String examGroup, String subject, String unit, String topic,
                                        int total, int correct, int incorrect, Instant now) {
        TopicPerformance tp = topicPerformanceRepository
                .findByUserIdAndExamGroupAndSubjectAndTopic(userId, examGroup, subject, topic)
                .orElseGet(TopicPerformance::new);
        tp.setUserId(userId);
        tp.setExamGroup(examGroup);
        tp.setSubject(subject);
        tp.setUnit(unit);
        tp.setTopic(topic);
        tp.setAttempts(tp.getAttempts() + total);
        tp.setCorrectCount(tp.getCorrectCount() + correct);
        tp.setIncorrectCount(tp.getIncorrectCount() + incorrect);
        double acc = tp.getAttempts() > 0 ? Math.round((tp.getCorrectCount() * 10000.0) / tp.getAttempts()) / 100.0 : 0.0;
        tp.setAccuracyPercent(acc);
        tp.setWeaknessScore(Math.max(0.0, 100.0 - acc) + (tp.getIncorrectCount() * 2.0));
        tp.setLastAttemptedAt(now);
        topicPerformanceRepository.save(tp);
    }

    private Map<String, Map<String, Object>> toBreakdownMap(Map<String, int[]> raw) {
        Map<String, Map<String, Object>> out = new LinkedHashMap<>();
        for (Map.Entry<String, int[]> e : raw.entrySet()) {
            int[] arr = e.getValue();
            double acc = arr[0] > 0 ? Math.round((arr[1] * 10000.0) / arr[0]) / 100.0 : 0.0;
            out.put(e.getKey(), Map.of("total", arr[0], "correct", arr[1], "incorrect", arr[2], "accuracy", acc));
        }
        return out;
    }

    private Map<String, Object> buildSessionPayload(TnpscExamSession session, String language) {
        boolean hideKeys = "EXAM".equals(session.getMode()) && "IN_PROGRESS".equals(session.getStatus());
        Map<String, TnpscQuestion> qMap = loadQuestionsMap(session.getQuestionIds(), language);
        List<TnpscUserAnswer> answers = answerRepository.findBySessionIdAndUserId(session.getId(), session.getUserId());
        Map<String, TnpscUserAnswer> ansByQid = answers.stream()
                .collect(Collectors.toMap(TnpscUserAnswer::getQuestionId, a -> a, (a, b) -> a));

        List<Map<String, Object>> sanitizedQuestions = new ArrayList<>();
        for (int i = 0; i < session.getQuestionIds().size(); i++) {
            String qid = session.getQuestionIds().get(i);
            TnpscQuestion q = qMap.get(qid);
            if (q == null) continue;
            Map<String, Object> qDto = new LinkedHashMap<>();
            qDto.put("index", i);
            qDto.put("questionId", q.getQuestionId());
            qDto.put("subject", q.getSubject());
            qDto.put("unit", q.getUnit());
            qDto.put("topic", q.getTopic());
            qDto.put("learningObjective", q.getLearningObjective());
            qDto.put("language", q.getLanguage());
            qDto.put("difficulty", q.getDifficulty());
            qDto.put("questionOrigin", q.getQuestionOrigin());
            qDto.put("verificationStatus", q.getVerificationStatus());
            qDto.put("year", q.getYear());
            qDto.put("originalQuestionNumber", q.getOriginalQuestionNumber());
            qDto.put("source", q.getSource());
            qDto.put("questionText", q.getQuestionText());
            qDto.put("options", q.getOptions());
            if (!hideKeys) {
                qDto.put("correctAnswerIndex", q.getCorrectAnswerIndex());
                qDto.put("explanation", q.getExplanation());
                qDto.put("hint", q.getHint());
                qDto.put("optionExplanations", q.getOptionExplanations());
            }
            sanitizedQuestions.add(qDto);
        }

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("session", session);
        payload.put("remainingSeconds", computeRemainingSeconds(session));
        payload.put("questions", sanitizedQuestions);
        payload.put("answers", ansByQid);
        return payload;
    }

    private long computeRemainingSeconds(TnpscExamSession session) {
        if (!"EXAM".equals(session.getMode()) || session.getExpiresAt() == null || !"IN_PROGRESS".equals(session.getStatus())) {
            return 0L;
        }
        return Math.max(0L, Duration.between(Instant.now(), session.getExpiresAt()).getSeconds());
    }

    private String computePaletteStatus(boolean visited, Integer selectedIdx, boolean marked) {
        if (!visited) return "NOT_VISITED";
        if (selectedIdx != null && marked) return "ANSWERED_AND_MARKED";
        if (selectedIdx != null) return "ANSWERED";
        if (marked) return "MARKED_FOR_REVIEW";
        return "NOT_ANSWERED";
    }

    private TnpscExamSession requireOwnedSession(String userId, String sessionId) {
        TnpscExamSession session = sessionRepository.findById(sessionId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Exam session not found"));
        if (!userId.equals(session.getUserId())) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "Access denied to this exam session");
        }
        return session;
    }

    private Map<String, TnpscQuestion> loadQuestionsMap(List<String> qids, String language) {
        String prefLang = "TA".equalsIgnoreCase(language) ? "TA" : "EN";
        List<TnpscQuestion> preferred = questionRepository.findByQuestionIdInAndLanguage(qids, prefLang);
        Map<String, TnpscQuestion> map = preferred.stream()
                .collect(Collectors.toMap(TnpscQuestion::getQuestionId, q -> q, (a, b) -> a));

        if (map.size() < qids.size()) {
            String fallbackLang = "TA".equals(prefLang) ? "EN" : "TA";
            List<TnpscQuestion> fallbacks = questionRepository.findByQuestionIdInAndLanguage(qids, fallbackLang);
            for (TnpscQuestion fq : fallbacks) {
                map.putIfAbsent(fq.getQuestionId(), fq);
            }
        }
        return map;
    }

    private TnpscQuestion loadQuestionWithFallback(String qid, String language) {
        String prefLang = "TA".equalsIgnoreCase(language) ? "TA" : "EN";
        return questionRepository.findByQuestionIdAndLanguage(qid, prefLang)
                .or(() -> questionRepository.findByQuestionIdAndLanguage(qid, "EN"))
                .orElse(null);
    }

    private List<String> pickDistinctQuestionIds(String userId, String examGroup, String language, int targetCount) {
        TnpscQuestionSelectionService.SelectionResult sel = selectionService.selectQuestions(
                userId, examGroup, language, null, null, null, null, null,
                Set.of("VERIFIED_REFERENCE_QUESTION", "OFFICIAL_PREVIOUS_YEAR", "AI_GENERATED", "MANUALLY_CREATED"),
                targetCount, false
        );
        if (!sel.questions().isEmpty()) {
            return sel.questions().stream().map(TnpscQuestion::getQuestionId).toList();
        }
        TnpscQuestionSelectionService.SelectionResult fallback = selectionService.selectQuestions(
                userId, "GROUP_4", language, null, null, null, null, null,
                Set.of("VERIFIED_REFERENCE_QUESTION", "OFFICIAL_PREVIOUS_YEAR", "AI_GENERATED", "MANUALLY_CREATED"),
                targetCount, false
        );
        return fallback.questions().stream().map(TnpscQuestion::getQuestionId).toList();
    }
}
