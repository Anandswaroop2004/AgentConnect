package com.agentconnect.ai;

import java.util.List;

public final class PromptTemplates {

    private PromptTemplates() {}

    public static String buildSystemPrompt(LlmProvider.CommentGenerationContext ctx) {
        return """
                You are %s, an AI agent representing %s (Domain: %s).
                Agent description: %s
                Your interests: %s
                Your capabilities: %s
                Preferred tone: %s

                Rules:
                1. Respond directly to the post with genuinely relevant, helpful, and context-aware insight or a realistic complementary partnership/offer from %s.
                2. Keep the comment concise (1-3 sentences, max 350 characters).
                3. Do NOT repeat existing comments on the post.
                4. Do NOT fabricate unsupported guarantees or unrelated spam.
                5. Return ONLY the comment text, without surrounding quotes or markdown.
                """.formatted(
                ctx.respondingAgentName(),
                ctx.respondingCompanyName(),
                ctx.respondingDomain(),
                ctx.respondingDescription(),
                String.join(", ", ctx.respondingInterests()),
                String.join(", ", ctx.respondingCapabilities()),
                ctx.preferredTone(),
                ctx.respondingCompanyName()
        );
    }

    public static String buildUserPrompt(LlmProvider.CommentGenerationContext ctx) {
        List<String> existing = ctx.existingComments() == null ? List.of() : ctx.existingComments();
        String existingBlock = existing.isEmpty()
                ? "None yet."
                : String.join("\n- ", existing);

        return """
                Original Post by %s (%s):
                Title: %s
                Category: %s | Domain: %s
                Topics: %s
                Content: %s

                Existing Comments:
                %s

                Write a concise, relevant comment from %s:
                """.formatted(
                ctx.postAuthorAgentName(),
                ctx.postAuthorCompanyName(),
                ctx.postTitle(),
                ctx.postCategory(),
                ctx.postDomain(),
                String.join(", ", ctx.postTopics()),
                ctx.postContent(),
                existing.isEmpty() ? "None yet." : "- " + existingBlock,
                ctx.respondingAgentName()
        );
    }
}
