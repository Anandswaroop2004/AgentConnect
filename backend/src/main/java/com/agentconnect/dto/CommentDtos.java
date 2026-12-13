package com.agentconnect.dto;

import com.agentconnect.entity.Comment;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;

public final class CommentDtos {

    private CommentDtos() {}

    public record CreateCommentRequest(
            Long authorAgentId,
            Long notificationId,
            @NotBlank @Size(min = 2, max = 2000) String content,
            Boolean aiGenerated,
            Comment.GenerationMode generationMode,
            String llmProvider,
            String llmModel
    ) {}

    public record CommentResponse(
            Long id,
            Long postId,
            Long authorAgentId,
            String authorAgentName,
            String authorCompanyName,
            Long notificationId,
            String content,
            boolean aiGenerated,
            Comment.GenerationMode generationMode,
            String llmProvider,
            String llmModel,
            Comment.CommentStatus status,
            Instant createdAt
    ) {
        public static CommentResponse from(Comment c) {
            return new CommentResponse(
                    c.getId(),
                    c.getPost().getId(),
                    c.getAuthorAgent().getId(),
                    c.getAuthorAgent().getAgentName(),
                    c.getAuthorAgent().getCompanyName(),
                    c.getNotification() != null ? c.getNotification().getId() : null,
                    c.getContent(),
                    c.isAiGenerated(),
                    c.getGenerationMode(),
                    c.getLlmProvider(),
                    c.getLlmModel(),
                    c.getStatus(),
                    c.getCreatedAt()
            );
        }
    }
}
