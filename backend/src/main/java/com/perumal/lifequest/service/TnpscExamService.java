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
    private final XpLedgerService xpLedgerService;
    private final TnpscCatalogSeeder catalogSeeder;

    public TnpscExamService(TnpscQuestionRepository questionRepository,
                            TnpscExamPaperRepository paperRepository,
                            TnpscMockTemplateRepository templateRepository,
                            TnpscExamSessionRepository sessionRepository,
                            TnpscUserAnswerRepository answerRepository,
                            TnpscExamResultRepository resultRepository,
                            TnpscQuestionReportRepository reportRepository,
                            XpLedgerService xpLedgerService,
                            TnpscCatalogSeeder catalogSeeder) {
        this.questionRepository = questionRepository;
        this.paperRepository = paperRepository;
        this.templateRepository = templateRepository;
        this.sessionRepository = sessionRepository;
        this.answerRepository = answerRepository;
        this.resultRepository = resultRepository;
        this.reportRepository = reportRepository;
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

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("groups", groups);
        out.put("templates", templates);
        out.put("papers", papers);
        out.put("activeSessions", activeSessions);
        out.put("recentResults", recentResults.stream().limit(10).toList());
        return out;
    }

    public List<TnpscExamPaper> getPapers(String examGroup, Integer year) {
        List<TnpscExamPaper> list = (examGroup != null && !examGroup.isBlank())
                ? paperRepository.findByExamGroupOrderByYearDesc(examGroup.trim().toUpperCase())
                : paperRepository.findAllByOrderByExamGroupAscYearDesc();
        if (year != null) {
            list = list.stream().filter(p -> year.equals(p.getYear())).toList();
        }
        return list;
    }

    public Map<String, Object> getPaper(String id) {
        TnpscExamPaper paper = paperRepository.findById(id)
                .or(() -> paperRepository.findByPaperCode(id))
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Paper not found"));
        return Map.of("paper", paper);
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
            questionIds.addAll(paper.getQuestionIds());
        } else if (templateId != null && !templateId.isBlank()) {
            TnpscMockTemplate tpl = templateRepository.findById(templateId)
                    .or(() -> templateRepository.findByTemplateCode(templateId))
                    .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Mock template not found"));
            examGroup = tpl.getExamGroup();
            title = tpl.getTitle() + (mode.equals("PRACTICE") ? " (Practice)" : "");
            durationMinutes = mode.equals("EXAM") ? tpl.getDurationMinutes() : 0;
            questionIds.addAll(pickQuestionIds(examGroup, tpl.getQuestionCount()));
        } else if (req.get("questionIds") instanceof List<?> customIds && !customIds.isEmpty()) {
            for (Object o : customIds) {
                if (o != null) questionIds.add(o.toString());
            }
            title = req.get("title") != null ? req.get("title").toString() : "TNPSC Custom Practice";
            durationMinutes = mode.equals("EXAM") ? 60 : 0;
        } else {
            int count = req.get("questionCount") instanceof Number n ? Math.max(1, Math.min(200, n.intValue())) : 200;
            title = "TNPSC " + examGroup.replace("_", " ") + (mode.equals("PRACTICE") ? " Practice" : " Full Mock Test");
            durationMinutes = mode.equals("EXAM") ? 180 : 0;
            questionIds.addAll(pickQuestionIds(examGroup, count));
        }

        if (questionIds.isEmpty()) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "No questions available for the selected configuration");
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

        // Pre-initialize answer palette records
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

        // In PRACTICE mode, return immediate verification & explanation
        if ("PRACTICE".equals(session.getMode()) && selectedIdx != null) {
            TnpscQuestion q = loadQuestionWithFallback(questionId, session.getLanguage());
            if (q != null) {
                res.put("practiceFeedback", Map.of(
                        "isCorrect", selectedIdx == q.getCorrectAnswerIndex(),
                        "correctAnswerIndex", q.getCorrectAnswerIndex(),
                        "explanation", q.getExplanation(),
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

            int[] sArr = subjStats.computeIfAbsent(q.getSubject(), k -> new int[3]);
            sArr[0]++;
            if ("CORRECT".equals(status)) sArr[1]++;
            else if ("INCORRECT".equals(status)) sArr[2]++;

            int[] tArr = topicStats.computeIfAbsent(q.getTopic(), k -> new int[3]);
            tArr[0]++;
            if ("CORRECT".equals(status)) tArr[1]++;
            else if ("INCORRECT".equals(status)) tArr[2]++;

            Map<String, Object> rev = new LinkedHashMap<>();
            rev.put("index", i + 1);
            rev.put("questionId", qid);
            rev.put("subject", q.getSubject());
            rev.put("topic", q.getTopic());
            rev.put("questionText", q.getQuestionText());
            rev.put("options", q.getOptions());
            rev.put("selectedOptionIndex", sel);
            rev.put("correctAnswerIndex", q.getCorrectAnswerIndex());
            rev.put("explanation", q.getExplanation());
            rev.put("status", status);
            reviewItems.add(rev);
        }

        int total = session.getTotalQuestions();
        double accuracy = total > 0 ? Math.round((correct * 10000.0) / total) / 100.0 : 0.0;
        double marks = correct * 1.5; // Standard TNPSC 1.5 marks per question (300 marks for 200 Qs)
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
                "TNPSC Mock Exam completed: " + session.getTitle()
        );

        return result;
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
            qDto.put("topic", q.getTopic());
            qDto.put("language", q.getLanguage());
            qDto.put("difficulty", q.getDifficulty());
            qDto.put("source", q.getSource());
            qDto.put("questionText", q.getQuestionText());
            qDto.put("options", q.getOptions());
            if (!hideKeys) {
                qDto.put("correctAnswerIndex", q.getCorrectAnswerIndex());
                qDto.put("explanation", q.getExplanation());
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

    private List<String> pickQuestionIds(String examGroup, int targetCount) {
        List<TnpscQuestion> pool = questionRepository.findByExamGroupAndLanguage(examGroup, "EN");
        if (pool.isEmpty()) {
            pool = questionRepository.findByExamGroupAndLanguage("GROUP_4", "EN");
        }
        return pool.stream().limit(targetCount).map(TnpscQuestion::getQuestionId).toList();
    }
}
