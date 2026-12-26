package com.perumal.lifequest.controller;

import com.perumal.lifequest.model.TnpscExamPaper;
import com.perumal.lifequest.model.TnpscExamResult;
import com.perumal.lifequest.model.TnpscQuestionReport;
import com.perumal.lifequest.service.AuditLogService;
import com.perumal.lifequest.service.GeminiQuestionService;
import com.perumal.lifequest.service.TnpscExamService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/tnpsc")
public class TnpscController {

    private final TnpscExamService examService;
    private final GeminiQuestionService geminiQuestionService;
    private final AuditLogService auditLogService;

    public TnpscController(TnpscExamService examService,
                           GeminiQuestionService geminiQuestionService,
                           AuditLogService auditLogService) {
        this.examService = examService;
        this.geminiQuestionService = geminiQuestionService;
        this.auditLogService = auditLogService;
    }

    @GetMapping("/exams")
    public Map<String, Object> getExams() {
        return examService.getExamsOverview(auditLogService.currentUserId());
    }

    @GetMapping("/papers")
    public List<TnpscExamPaper> getPapers(@RequestParam(required = false) String examGroup,
                                          @RequestParam(required = false) Integer year) {
        return examService.getPapers(examGroup, year);
    }

    @GetMapping("/papers/{id}")
    public Map<String, Object> getPaper(@PathVariable String id) {
        return examService.getPaper(id);
    }

    @PostMapping("/sessions")
    public Map<String, Object> createSession(@RequestBody Map<String, Object> body) {
        return examService.createSession(auditLogService.currentUserId(), body);
    }

    @GetMapping("/sessions/{id}")
    public Map<String, Object> getSession(@PathVariable String id,
                                          @RequestParam(required = false) String language) {
        return examService.getSession(auditLogService.currentUserId(), id, language);
    }

    @PostMapping("/sessions/{id}/answers")
    public Map<String, Object> saveAnswer(@PathVariable String id,
                                          @RequestBody Map<String, Object> body) {
        return examService.saveAnswer(auditLogService.currentUserId(), id, body);
    }

    @PostMapping("/sessions/{id}/review")
    public Map<String, Object> toggleReview(@PathVariable String id,
                                            @RequestBody Map<String, Object> body) {
        return examService.toggleReview(auditLogService.currentUserId(), id, body);
    }

    @PostMapping("/sessions/{id}/submit")
    public TnpscExamResult submitSession(@PathVariable String id) {
        return examService.submitSession(auditLogService.currentUserId(), id);
    }

    @GetMapping("/results/{id}")
    public TnpscExamResult getResult(@PathVariable String id) {
        return examService.getResult(auditLogService.currentUserId(), id);
    }

    @PostMapping("/practice/generate")
    public Map<String, Object> generatePractice(@RequestBody Map<String, Object> body) {
        String examGroup = body.getOrDefault("examGroup", "GROUP_4").toString();
        String subject = body.getOrDefault("subject", "General Studies").toString();
        String topic = body.getOrDefault("topic", "Indian Polity").toString();
        String difficulty = body.getOrDefault("difficulty", "MEDIUM").toString();
        String language = body.getOrDefault("language", "EN").toString();
        int count = body.get("count") instanceof Number n ? n.intValue() : 5;
        return geminiQuestionService.generatePracticeBatch(
                auditLogService.currentUserId(), examGroup, subject, topic, difficulty, language, count);
    }

    @PostMapping("/practice/explain")
    public Map<String, Object> explainQuestion(@RequestBody Map<String, Object> body) {
        String questionId = body.getOrDefault("questionId", "").toString();
        String language = body.getOrDefault("language", "EN").toString();
        Integer selectedIdx = body.get("selectedOptionIndex") instanceof Number n ? n.intValue() : null;
        return geminiQuestionService.explainQuestion(questionId, language, selectedIdx);
    }

    @PostMapping("/reports")
    public TnpscQuestionReport reportQuestion(@RequestBody Map<String, String> body) {
        return examService.reportQuestion(auditLogService.currentUserId(), body);
    }
}
