package com.perumal.lifequest.controller;

import com.perumal.lifequest.common.ApiResponse;
import com.perumal.lifequest.model.DailyReview;
import com.perumal.lifequest.model.FocusSession;
import com.perumal.lifequest.model.NotificationPreference;
import com.perumal.lifequest.model.PersonalSchedule;
import com.perumal.lifequest.model.ScheduleCompletion;
import com.perumal.lifequest.service.AuditLogService;
import com.perumal.lifequest.service.ScheduleService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/schedule")
public class ScheduleController {

    private final ScheduleService scheduleService;
    private final AuditLogService auditLogService;

    public ScheduleController(ScheduleService scheduleService, AuditLogService auditLogService) {
        this.scheduleService = scheduleService;
        this.auditLogService = auditLogService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<Map<String, Object>>> getSchedule(
            @RequestParam(required = false) String date,
            @RequestParam(required = false) String dayGroup) {
        return ResponseEntity.ok(ApiResponse.ok(
                scheduleService.getScheduleView(auditLogService.currentUserId(), date, dayGroup)));
    }

    @PostMapping("/activities")
    public ResponseEntity<ApiResponse<Map<String, Object>>> createActivity(@RequestBody Map<String, Object> req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Activity added to schedule",
                        scheduleService.createActivity(auditLogService.currentUserId(), req)));
    }

    @PutMapping("/activities/{id}")
    public ResponseEntity<ApiResponse<Map<String, Object>>> updateActivity(
            @PathVariable String id,
            @RequestBody Map<String, Object> req) {
        return ResponseEntity.ok(ApiResponse.ok("Activity updated",
                scheduleService.updateActivity(auditLogService.currentUserId(), id, req)));
    }

    @DeleteMapping("/activities/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteActivity(@PathVariable String id) {
        scheduleService.deleteActivity(auditLogService.currentUserId(), id);
        return ResponseEntity.ok(ApiResponse.ok("Activity deleted", null));
    }

    @PostMapping("/activities/{id}/reschedule")
    public ResponseEntity<ApiResponse<Map<String, Object>>> reschedule(
            @PathVariable String id,
            @RequestBody Map<String, Object> req) {
        return ResponseEntity.ok(ApiResponse.ok("Activity rescheduled",
                scheduleService.rescheduleActivity(auditLogService.currentUserId(), id, req)));
    }

    @PostMapping("/activities/{id}/start")
    public ResponseEntity<ApiResponse<ScheduleCompletion>> start(
            @PathVariable String id,
            @RequestBody(required = false) Map<String, String> req) {
        String date = req != null ? req.get("date") : null;
        return ResponseEntity.ok(ApiResponse.ok("Activity started (0 XP until completed)",
                scheduleService.startActivity(auditLogService.currentUserId(), id, date)));
    }

    @PostMapping("/activities/{id}/complete")
    public ResponseEntity<ApiResponse<Map<String, Object>>> complete(
            @PathVariable String id,
            @RequestBody(required = false) Map<String, Object> req) {
        return ResponseEntity.ok(ApiResponse.ok("SCHEDULE QUEST COMPLETED!",
                scheduleService.completeActivity(auditLogService.currentUserId(), id, req)));
    }

    @PostMapping("/activities/{id}/skip")
    public ResponseEntity<ApiResponse<ScheduleCompletion>> skip(
            @PathVariable String id,
            @RequestBody(required = false) Map<String, String> req) {
        String date = req != null ? req.get("date") : null;
        String reason = req != null ? req.get("reason") : null;
        return ResponseEntity.ok(ApiResponse.ok("Activity skipped (0 XP, no penalty)",
                scheduleService.skipActivity(auditLogService.currentUserId(), id, date, reason)));
    }

    @PostMapping("/pause")
    public ResponseEntity<ApiResponse<PersonalSchedule>> setPaused(@RequestBody Map<String, Object> req) {
        boolean paused = Boolean.TRUE.equals(req.get("paused"));
        return ResponseEntity.ok(ApiResponse.ok(paused ? "Schedule paused" : "Schedule resumed",
                scheduleService.setPaused(auditLogService.currentUserId(), paused)));
    }

    @PostMapping("/restore-defaults")
    public ResponseEntity<ApiResponse<Map<String, Object>>> restoreDefaults(
            @RequestBody(required = false) Map<String, Object> req) {
        boolean confirmed = req == null || !req.containsKey("confirmed") || Boolean.TRUE.equals(req.get("confirmed"));
        return ResponseEntity.ok(ApiResponse.ok("Personal default schedule restored",
                scheduleService.restoreDefaults(auditLogService.currentUserId(), confirmed)));
    }

    @PutMapping("/focus-settings")
    public ResponseEntity<ApiResponse<PersonalSchedule>> updateFocusSettings(@RequestBody Map<String, Object> req) {
        return ResponseEntity.ok(ApiResponse.ok("Focus settings saved",
                scheduleService.updateFocusSettings(auditLogService.currentUserId(), req)));
    }

    @GetMapping("/progress/daily")
    public ResponseEntity<ApiResponse<Map<String, Object>>> dailyProgress(@RequestParam(required = false) String date) {
        return ResponseEntity.ok(ApiResponse.ok(
                scheduleService.getDailyProgress(auditLogService.currentUserId(), date)));
    }

    @GetMapping("/progress/weekly")
    public ResponseEntity<ApiResponse<Map<String, Object>>> weeklyProgress(@RequestParam(required = false) String endDate) {
        return ResponseEntity.ok(ApiResponse.ok(
                scheduleService.getWeeklyProgress(auditLogService.currentUserId(), endDate)));
    }

    @GetMapping("/progress/monthly")
    public ResponseEntity<ApiResponse<Map<String, Object>>> monthlyProgress(@RequestParam(required = false) String month) {
        return ResponseEntity.ok(ApiResponse.ok(
                scheduleService.getMonthlyProgress(auditLogService.currentUserId(), month)));
    }

    @GetMapping("/review")
    public ResponseEntity<ApiResponse<DailyReview>> getReview(@RequestParam(required = false) String date) {
        return ResponseEntity.ok(ApiResponse.ok(
                scheduleService.getReview(auditLogService.currentUserId(), date)));
    }

    @PutMapping("/review")
    public ResponseEntity<ApiResponse<DailyReview>> saveReview(@RequestBody Map<String, Object> req) {
        return ResponseEntity.ok(ApiResponse.ok("Daily review saved",
                scheduleService.saveReview(auditLogService.currentUserId(), req)));
    }

    @PostMapping("/review/distraction")
    public ResponseEntity<ApiResponse<DailyReview>> addDistraction(@RequestBody Map<String, Object> req) {
        return ResponseEntity.ok(ApiResponse.ok("Distraction logged (awareness without penalty)",
                scheduleService.addDistraction(auditLogService.currentUserId(), req)));
    }

    @GetMapping("/focus")
    public ResponseEntity<ApiResponse<List<FocusSession>>> listFocus() {
        return ResponseEntity.ok(ApiResponse.ok(
                scheduleService.listFocusSessions(auditLogService.currentUserId())));
    }

    @PostMapping("/focus")
    public ResponseEntity<ApiResponse<Map<String, Object>>> saveFocus(@RequestBody Map<String, Object> req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Focus session recorded",
                        scheduleService.saveFocusSession(auditLogService.currentUserId(), req)));
    }

    @GetMapping("/notifications/preferences")
    public ResponseEntity<ApiResponse<NotificationPreference>> getNotifPrefs() {
        return ResponseEntity.ok(ApiResponse.ok(
                scheduleService.getOrCreateNotifPref(auditLogService.currentUserId())));
    }

    @PutMapping("/notifications/preferences")
    public ResponseEntity<ApiResponse<NotificationPreference>> updateNotifPrefs(@RequestBody Map<String, Object> req) {
        return ResponseEntity.ok(ApiResponse.ok("Notification preferences updated",
                scheduleService.updateNotifPref(auditLogService.currentUserId(), req)));
    }
}
