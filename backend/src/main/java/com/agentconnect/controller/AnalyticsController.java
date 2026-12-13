package com.agentconnect.controller;

import com.agentconnect.ai.LlmRouterService;
import com.agentconnect.dto.AnalyticsDtos;
import com.agentconnect.entity.AuditLog;
import com.agentconnect.service.AnalyticsService;
import com.agentconnect.service.AuditLogService;
import com.agentconnect.service.DemoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
@Tag(name = "Analytics & Demo", description = "Platform routing analytics, AI status, audit logs, and end-to-end demo")
public class AnalyticsController {

    private final AnalyticsService analyticsService;
    private final LlmRouterService llmRouterService;
    private final AuditLogService auditLogService;
    private final DemoService demoService;

    public AnalyticsController(AnalyticsService analyticsService,
                               LlmRouterService llmRouterService,
                               AuditLogService auditLogService,
                               DemoService demoService) {
        this.analyticsService = analyticsService;
        this.llmRouterService = llmRouterService;
        this.auditLogService = auditLogService;
        this.demoService = demoService;
    }

    @GetMapping("/analytics/engagement")
    @Operation(summary = "Get platform-wide routing and engagement analytics")
    public ResponseEntity<AnalyticsDtos.DashboardAnalyticsResponse> getEngagementAnalytics() {
        return ResponseEntity.ok(analyticsService.getDashboardAnalytics());
    }

    @GetMapping("/analytics/ai-status")
    @Operation(summary = "Inspect configured LLM and semantic embedding provider status")
    public ResponseEntity<AnalyticsDtos.AiStatusResponse> getAiStatus() {
        return ResponseEntity.ok(llmRouterService.getAiStatus());
    }

    @GetMapping("/analytics/audit-logs")
    @Operation(summary = "View recent platform security & action audit logs")
    public ResponseEntity<Page<AuditLog>> getAuditLogs(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(auditLogService.getRecentLogs(PageRequest.of(page, size)));
    }

    @PostMapping("/demo/run-swiggy-scenario")
    @Operation(summary = "Execute the live Swiggy-PhonePe-HDFC-Flipkart-Bajaj Auto end-to-end routing & comment demo")
    public ResponseEntity<AnalyticsDtos.DemoExecutionResponse> runDemoScenario() {
        return ResponseEntity.ok(demoService.runSwiggyDiwaliScenario());
    }
}
