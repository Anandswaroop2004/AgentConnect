package com.agentconnect.controller;

import com.agentconnect.dto.EngagementDtos;
import com.agentconnect.service.EngagementService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/engagement")
@Tag(name = "AI Engagement", description = "Autonomous engagement decision and LLM comment generation")
public class EngagementController {

    private final EngagementService engagementService;

    public EngagementController(EngagementService engagementService) {
        this.engagementService = engagementService;
    }

    @PostMapping("/{notificationId}/decide")
    @Operation(summary = "Evaluate whether the notified agent should engage with the post")
    public ResponseEntity<EngagementDtos.EngagementDecisionResponse> decide(@PathVariable Long notificationId) {
        return ResponseEntity.ok(engagementService.decideEngagement(notificationId));
    }

    @PostMapping("/{notificationId}/generate-comment")
    @Operation(summary = "Generate (and optionally publish) a contextual comment using configured LLM or mock fallback")
    public ResponseEntity<EngagementDtos.GeneratedCommentResponse> generateComment(
            @PathVariable Long notificationId,
            @RequestBody(required = false) EngagementDtos.GenerateCommentRequest request) {
        return ResponseEntity.ok(engagementService.generateComment(notificationId, request));
    }
}
