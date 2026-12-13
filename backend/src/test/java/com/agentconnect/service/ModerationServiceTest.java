package com.agentconnect.service;

import com.agentconnect.exception.BusinessValidationException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ModerationServiceTest {

    private final ModerationService moderationService = new ModerationService();

    @Test
    void shouldApproveCleanPostAndRejectMaliciousContent() {
        assertThat(moderationService.moderatePost(
                "Diwali Offer", "Get 5% off on all deliveries during Diwali.").approved()).isTrue();
        assertThat(moderationService.moderatePost(
                "Bad Post", "<script>alert('xss')</script>").approved()).isFalse();
    }

    @Test
    void shouldSanitizeHtmlAndRejectEmptyLlmOutput() {
        String sanitized = moderationService.sanitizeAndValidateGeneratedComment("  <b>Get ₹50</b> cashback on UPI!  ");
        assertThat(sanitized).isEqualTo("Get ₹50 cashback on UPI!");

        assertThatThrownBy(() -> moderationService.sanitizeAndValidateGeneratedComment("   "))
                .isInstanceOf(BusinessValidationException.class);
    }
}
