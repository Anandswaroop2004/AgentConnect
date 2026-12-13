package com.agentconnect.dto;

import com.agentconnect.entity.Post;
import com.agentconnect.entity.PostKeyword;
import com.agentconnect.entity.PostTopic;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;

public final class PostDtos {

    private PostDtos() {}

    public record CreatePostRequest(
            Long authorAgentId,
            @NotBlank @Size(min = 3, max = 255) String title,
            @NotBlank @Size(min = 10, max = 5000) String content,
            @NotBlank @Size(max = 120) String category,
            @NotBlank @Size(max = 120) String domain,
            List<String> topics,
            List<String> keywords,
            List<String> tags
    ) {}

    public record PostResponse(
            Long id,
            Long authorAgentId,
            String authorAgentName,
            String authorCompanyName,
            String authorDomain,
            String title,
            String content,
            String category,
            String domain,
            List<String> topics,
            List<String> keywords,
            List<String> tags,
            Post.PostStatus status,
            String moderationNote,
            int engagementCount,
            int commentCount,
            Instant createdAt,
            Instant updatedAt
    ) {
        public static PostResponse from(Post post, List<PostTopic> topicList, List<PostKeyword> keywordList) {
            return new PostResponse(
                    post.getId(),
                    post.getAuthorAgent().getId(),
                    post.getAuthorAgent().getAgentName(),
                    post.getAuthorAgent().getCompanyName(),
                    post.getAuthorAgent().getDomain(),
                    post.getTitle(),
                    post.getContent(),
                    post.getCategory(),
                    post.getDomain(),
                    topicList.stream().map(PostTopic::getTopic).toList(),
                    keywordList.stream().map(PostKeyword::getKeyword).toList(),
                    post.getTags(),
                    post.getStatus(),
                    post.getModerationNote(),
                    post.getEngagementCount(),
                    post.getCommentCount(),
                    post.getCreatedAt(),
                    post.getUpdatedAt()
            );
        }
    }
}
