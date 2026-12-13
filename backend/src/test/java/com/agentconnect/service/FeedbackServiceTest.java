package com.agentconnect.service;

import com.agentconnect.config.AppProperties;
import com.agentconnect.entity.Agent;
import com.agentconnect.entity.Feedback;
import com.agentconnect.repository.AgentRepository;
import com.agentconnect.repository.CommentRepository;
import com.agentconnect.repository.FeedbackRepository;
import com.agentconnect.repository.NotificationRepository;
import com.agentconnect.repository.PostRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FeedbackServiceTest {

    @Mock private FeedbackRepository feedbackRepository;
    @Mock private AgentRepository agentRepository;
    @Mock private PostRepository postRepository;
    @Mock private NotificationRepository notificationRepository;
    @Mock private CommentRepository commentRepository;

    private FeedbackService feedbackService;

    @BeforeEach
    void setUp() {
        AppProperties props = new AppProperties();
        props.getRouting().setFeedbackMaxAdjustment(8.0);
        feedbackService = new FeedbackService(
                feedbackRepository, agentRepository, postRepository,
                notificationRepository, commentRepository, props);
    }

    @Test
    void shouldComputePositiveBoundedAdjustmentAfterEngagements() {
        Agent agent = new Agent();
        agent.setId(1L);

        List<Feedback> events = Collections.nCopies(10, event(Feedback.FeedbackEventType.COMMENT_PUBLISHED));
        when(feedbackRepository.findByAgentIdAndPostCategoryIgnoreCase(1L, "Food Delivery")).thenReturn(events);

        double adj = feedbackService.computeBoundedFeedbackAdjustment(1L, "Food Delivery");
        assertThat(adj).isGreaterThan(0.0).isLessThanOrEqualTo(8.0);
    }

    @Test
    void shouldComputeNegativeBoundedAdjustmentAfterRepeatedIgnores() {
        List<Feedback> events = Collections.nCopies(10, event(Feedback.FeedbackEventType.NOTIFICATION_IGNORED));
        when(feedbackRepository.findByAgentIdAndPostCategoryIgnoreCase(2L, "Automobiles")).thenReturn(events);

        double adj = feedbackService.computeBoundedFeedbackAdjustment(2L, "Automobiles");
        assertThat(adj).isLessThan(0.0).isGreaterThanOrEqualTo(-8.0);
    }

    private Feedback event(Feedback.FeedbackEventType type) {
        Feedback fb = new Feedback();
        fb.setEventType(type);
        return fb;
    }
}
