package com.perumal.lifequest.controller;

import com.perumal.lifequest.common.ApiResponse;
import com.perumal.lifequest.dto.RpgDtos;
import com.perumal.lifequest.model.DailyLog;
import com.perumal.lifequest.model.MonthlyReport;
import com.perumal.lifequest.model.WeeklyReport;
import com.perumal.lifequest.service.AuditLogService;
import com.perumal.lifequest.service.TrackingAndReportService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.Map;

@RestController
@RequestMapping("/api/reports")
public class ReportController {

    private final TrackingAndReportService trackingAndReportService;
    private final AuditLogService auditLogService;

    public ReportController(TrackingAndReportService trackingAndReportService, AuditLogService auditLogService) {
        this.trackingAndReportService = trackingAndReportService;
        this.auditLogService = auditLogService;
    }

    @PostMapping("/day/start")
    public ResponseEntity<ApiResponse<Map<String, Object>>> startDay() {
        return ResponseEntity.ok(ApiResponse.ok("Day started",
                trackingAndReportService.startDay(auditLogService.currentUserId())));
    }

    @PostMapping("/day/update")
    public ResponseEntity<ApiResponse<Map<String, Object>>> updateDay() {
        return ResponseEntity.ok(ApiResponse.ok(trackingAndReportService.updateDayView(auditLogService.currentUserId())));
    }

    @PostMapping("/day/end")
    public ResponseEntity<ApiResponse<DailyLog>> endDay(@Valid @RequestBody(required = false) RpgDtos.DayEndRequest req) {
        return ResponseEntity.ok(ApiResponse.ok("Daily report finalized",
                trackingAndReportService.endDay(auditLogService.currentUserId(), req)));
    }

    @GetMapping("/daily")
    public ResponseEntity<ApiResponse<DailyLog>> daily(@RequestParam(required = false) LocalDate date) {
        return ResponseEntity.ok(ApiResponse.ok(trackingAndReportService.getDailyLog(auditLogService.currentUserId(), date)));
    }

    @GetMapping("/weekly")
    public ResponseEntity<ApiResponse<WeeklyReport>> weekly() {
        return ResponseEntity.ok(ApiResponse.ok(trackingAndReportService.generateOrGetWeeklyReport(auditLogService.currentUserId())));
    }

    @GetMapping("/monthly")
    public ResponseEntity<ApiResponse<MonthlyReport>> monthly() {
        return ResponseEntity.ok(ApiResponse.ok(trackingAndReportService.generateOrGetMonthlyReport(auditLogService.currentUserId())));
    }

    @GetMapping("/analytics")
    public ResponseEntity<ApiResponse<Map<String, Object>>> analytics() {
        return ResponseEntity.ok(ApiResponse.ok(trackingAndReportService.getAnalytics(auditLogService.currentUserId())));
    }
}
