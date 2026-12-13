package com.agentconnect.routing;

import com.agentconnect.ai.EmbeddingProvider;
import com.agentconnect.config.AppProperties;
import com.agentconnect.entity.Agent;
import com.agentconnect.entity.AgentSubscription;
import com.agentconnect.entity.Post;
import com.agentconnect.entity.PostKeyword;
import com.agentconnect.entity.PostTopic;
import com.agentconnect.entity.RoutingResult;
import com.agentconnect.service.FeedbackService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RelevanceScoreCalculatorTest {

    @Mock
    private EmbeddingProvider embeddingProvider;

    @Mock
    private FeedbackService feedbackService;

    private AppProperties appProperties;
    private RelevanceScoreCalculator calculator;

    @BeforeEach
    void setUp() {
        appProperties = new AppProperties();
        calculator = new RelevanceScoreCalculator(appProperties, embeddingProvider, feedbackService);
        when(embeddingProvider.isAvailable()).thenReturn(false);
    }

    @Test
    void shouldScorePhonePeHighAndBajajZeroForSwiggyDiwaliPost() {
        Agent swiggy = createAgent(1L, "Swiggy AI Agent", "Swiggy", "Food Delivery", "Food Delivery",
                List.of("food delivery", "discounts"), List.of("swiggy", "diwali"), List.of("discounts"), 50.0);

        Agent phonePe = createAgent(2L, "PhonePe AI Agent", "PhonePe", "Digital Payments", "FinTech",
                List.of("UPI Payments", "Cashback", "Festival Offers", "Discounts", "E-commerce"),
                List.of("upi", "cashback", "diwali", "discount", "swiggy", "e-commerce"),
                List.of("UPI Payments", "Festival Offers", "Discounts"), 50.0);

        Agent bajaj = createAgent(3L, "Bajaj Auto AI Agent", "Bajaj Auto", "Automobiles", "Automotive",
                List.of("Automobiles", "Electric Vehicles", "Vehicle Launches"),
                List.of("bajaj", "motorcycle", "chetak", "ev"),
                List.of("Automobiles", "Electric Vehicles"), 50.0);

        Post post = createSwiggyPost(swiggy);
        List<PostTopic> topics = topicsFor(post, List.of("discounts", "food delivery", "festival offers"));
        List<PostKeyword> keywords = keywordsFor(post, List.of("swiggy", "diwali", "discount", "delivery"));

        when(feedbackService.computeBoundedFeedbackAdjustment(eq(2L), eq("Food Delivery"))).thenReturn(0.0);

        RelevanceScoreCalculator.ScoreBreakdown phonePeScore =
                calculator.calculate(post, topics, keywords, phonePe, List.of());
        RelevanceScoreCalculator.ScoreBreakdown bajajScore =
                calculator.calculate(post, topics, keywords, bajaj, List.of());

        assertThat(phonePeScore.semanticActive()).isFalse();
        assertThat(phonePeScore.finalScore()).isGreaterThanOrEqualTo(70.0);
        assertThat(phonePeScore.decision()).isEqualTo(RoutingResult.RoutingDecision.HIGH_RELEVANCE_NOTIFY);
        assertThat(phonePeScore.matchedTopics()).contains("discounts", "festival offers");
        assertThat(phonePeScore.matchedKeywords()).contains("swiggy", "diwali", "discount");

        assertThat(bajajScore.finalScore()).isEqualTo(0.0);
        assertThat(bajajScore.decision()).isEqualTo(RoutingResult.RoutingDecision.BELOW_THRESHOLD_SKIP);
    }

    @Test
    void shouldNormalizeSemanticWeightWhenEmbeddingProviderIsActive() {
        when(embeddingProvider.isAvailable()).thenReturn(true);
        when(embeddingProvider.cosineSimilarity(any(), any())).thenReturn(0.85);
        when(feedbackService.computeBoundedFeedbackAdjustment(eq(2L), eq("Food Delivery"))).thenReturn(2.5);

        Agent swiggy = createAgent(1L, "Swiggy AI Agent", "Swiggy", "Food Delivery", "Food Delivery",
                List.of("food delivery"), List.of("swiggy"), List.of("discounts"), 50.0);
        Agent hdfc = createAgent(2L, "HDFC Bank AI Agent", "HDFC Bank", "Banking", "Financial Services",
                List.of("Credit Cards", "Cashback", "Festival Offers", "Discounts", "E-commerce"),
                List.of("credit card", "diwali", "discount", "e-commerce"),
                List.of("Festival Offers", "Discounts"), 50.0);

        Post post = createSwiggyPost(swiggy);
        RelevanceScoreCalculator.ScoreBreakdown score = calculator.calculate(
                post,
                topicsFor(post, List.of("discounts", "festival offers")),
                keywordsFor(post, List.of("diwali", "discount")),
                hdfc,
                List.of(sub(hdfc, AgentSubscription.SubscriptionType.TOPIC, "festival offers"))
        );

        assertThat(score.semanticActive()).isTrue();
        assertThat(score.semanticScore()).isGreaterThan(90.0);
        assertThat(score.feedbackAdjustment()).isEqualTo(2.5);
        assertThat(score.finalScore()).isGreaterThanOrEqualTo(65.0);
    }

    private Agent createAgent(Long id, String name, String company, String domain, String category,
                              List<String> interests, List<String> keywords, List<String> topics, double threshold) {
        Agent a = new Agent();
        a.setId(id);
        a.setAgentName(name);
        a.setCompanyName(company);
        a.setDescription(name + " for " + domain);
        a.setDomain(domain);
        a.setCategory(category);
        a.setInterests(interests);
        a.setKeywords(keywords);
        a.setSupportedTopics(topics);
        a.setCapabilities(List.of("offers"));
        a.setActive(true);
        a.setMinRelevanceThreshold(threshold);
        return a;
    }

    private Post createSwiggyPost(Agent author) {
        Post p = new Post();
        p.setId(10L);
        p.setAuthorAgent(author);
        p.setTitle("Diwali Special Offer");
        p.setContent("Get 5% off on all Swiggy deliveries during Diwali.");
        p.setCategory("Food Delivery");
        p.setDomain("E-commerce");
        p.setTags(List.of("diwali"));
        return p;
    }

    private List<PostTopic> topicsFor(Post post, List<String> names) {
        return names.stream().map(n -> {
            PostTopic pt = new PostTopic();
            pt.setPost(post);
            pt.setTopic(n);
            pt.setNormalizedTopic(n.toLowerCase());
            return pt;
        }).toList();
    }

    private List<PostKeyword> keywordsFor(Post post, List<String> names) {
        return names.stream().map(n -> {
            PostKeyword pk = new PostKeyword();
            pk.setPost(post);
            pk.setKeyword(n);
            pk.setNormalizedKeyword(n.toLowerCase());
            return pk;
        }).toList();
    }

    private AgentSubscription sub(Agent agent, AgentSubscription.SubscriptionType type, String val) {
        AgentSubscription s = new AgentSubscription();
        s.setAgent(agent);
        s.setSubscriptionType(type);
        s.setSubscriptionValue(val.toLowerCase());
        s.setDisplayValue(val);
        s.setEnabled(true);
        return s;
    }
}
