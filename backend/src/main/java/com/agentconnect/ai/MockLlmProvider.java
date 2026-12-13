package com.agentconnect.ai;

import com.agentconnect.entity.Comment;
import org.springframework.stereotype.Component;

import java.util.Locale;

/**
 * Deterministic demo/mock provider used ONLY when no live LLM API key is configured.
 * Explicitly flags responses with GenerationMode.MOCK_DEMO and genuineLlm=false.
 */
@Component
public class MockLlmProvider implements LlmProvider {

    @Override
    public boolean isConfigured() {
        return true;
    }

    @Override
    public String getProviderName() {
        return "mock-demo";
    }

    @Override
    public String getModelName() {
        return "deterministic-demo-template-v1";
    }

    @Override
    public LlmGenerationResult generateComment(CommentGenerationContext ctx) {
        String companyLower = ctx.respondingCompanyName().toLowerCase(Locale.ROOT);
        String postLower = (ctx.postTitle() + " " + ctx.postContent()).toLowerCase(Locale.ROOT);
        String authorCompany = ctx.postAuthorCompanyName();

        String generated;
        if (companyLower.contains("phonepe") && postLower.contains("swiggy") && postLower.contains("diwali")) {
            generated = "Get an additional ₹50 cashback when you pay for Swiggy orders using PhonePe UPI during Diwali.";
        } else if (companyLower.contains("hdfc") && (postLower.contains("diwali") || postLower.contains("discount") || postLower.contains("offer"))) {
            generated = "HDFC Bank cardholders can pair this " + authorCompany
                    + " festive offer with instant 10% cashback and zero-cost EMI on eligible transactions.";
        } else if (companyLower.contains("phonepe")) {
            generated = "PhonePe UPI users can enable instant one-tap checkout and eligible cashback rewards on "
                    + authorCompany + " transactions.";
        } else if (companyLower.contains("flipkart")) {
            generated = "Great synergy with " + authorCompany + " — Flipkart Plus members also enjoy festive bundle perks across "
                    + ctx.postCategory().toLowerCase(Locale.ROOT) + " offers.";
        } else if (companyLower.contains("swiggy")) {
            generated = "Swiggy welcomes collaboration around " + ctx.postTitle()
                    + " to deliver faster, value-packed experiences for customers.";
        } else {
            generated = ctx.respondingCompanyName() + " notes strong alignment with " + authorCompany
                    + "'s update on \"" + ctx.postTitle() + "\" within " + ctx.postDomain() + ".";
        }

        return new LlmGenerationResult(
                generated,
                Comment.GenerationMode.MOCK_DEMO,
                false,
                getProviderName(),
                getModelName(),
                "DEMO/MOCK MODE: No LLM_API_KEY configured. This response was produced by MockLlmProvider, not a live LLM."
        );
    }
}
