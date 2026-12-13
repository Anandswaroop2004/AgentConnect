package com.agentconnect.controller;

import com.agentconnect.dto.FeedbackDtos;
import com.agentconnect.service.FeedbackService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/feedback")
@Tag(name = "Feedback & Learning", description = "Record engagement outcomes and inspect learned relevance adjustments")
public class FeedbackController {

    private final FeedbackService feedbackService;

    public FeedbackController(FeedbackService feedbackService) {
        this.feedbackService = feedbackService;
    }

    @PostMapping
    @Operation(summary = "Record an explicit feedback outcome for an agent and post")
    public ResponseEntity<FeedbackDtos.FeedbackResponse> recordFeedback(
            @Valid @RequestBody FeedbackDtos.CreateFeedbackRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(feedbackService.recordFeedback(request));
    }

    @GetMapping("/agent/{agentId}")
    @Operation(summary = "Get feedback event log for an agent")
    public ResponseEntity<Page<FeedbackDtos.FeedbackResponse>> getAgentFeedback(
            @PathVariable Long agentId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(feedbackService.getAgentFeedback(agentId, PageRequest.of(page, size)));
    }

    @GetMapping("/agent/{agentId}/summary")
    @Operation(summary = "Get aggregated engagement stats and bounded feedback weight adjustments for an agent")
    public ResponseEntity<FeedbackDtos.AgentFeedbackSummaryResponse> getAgentFeedbackSummary(@PathVariable Long agentId) {
        return ResponseEntity.ok(feedbackService.getAgentFeedbackSummary(agentId));
    }
}
