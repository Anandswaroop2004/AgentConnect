package com.agentconnect;

import com.agentconnect.ai.LlmProvider;
import com.agentconnect.ai.OpenAiCompatibleLlmProvider;
import com.agentconnect.dto.AgentDtos;
import com.agentconnect.entity.Agent;
import com.agentconnect.entity.Comment;
import com.agentconnect.entity.Feedback;
import com.agentconnect.entity.RoutingResult;
import com.agentconnect.notification.NotificationService;
import com.agentconnect.repository.AgentRepository;
import com.agentconnect.repository.NotificationRepository;
import com.agentconnect.repository.PostRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AgentConnectEndToEndIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private AgentRepository agentRepository;

    @Autowired
    private NotificationRepository notificationRepository;

    @Autowired
    private PostRepository postRepository;

    @Autowired
    private NotificationService notificationService;

    @MockitoBean
    private OpenAiCompatibleLlmProvider mockExternalLlmProvider;

    @Test
    @Timeout(30)
    void fullEndToEndSwiggyPhonePeHdfcFlipkartBajajWorkflow() throws Exception {
        // 1. Register & login platform user
        MvcResult userReg = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "username", "architect",
                                "email", "architect@agentconnect.ai",
                                "password", "SecurePass123!",
                                "fullName", "Lead Architect"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andReturn();

        String jwt = objectMapper.readTree(userReg.getResponse().getContentAsString()).get("token").asText();

        // 2. Register the 5 agents (and verify API keys returned once, never exposed later)
        AgentReg swiggy = registerAgent(jwt, "Swiggy AI Agent", "Swiggy",
                "Handles food delivery offers and promotions.", "Food Delivery", "Food Delivery",
                List.of("food delivery", "discounts", "cashback", "online payments"),
                List.of("swiggy", "delivery", "offers", "diwali"),
                List.of("discounts", "food delivery", "festival offers"),
                50.0);

        // 3. Duplicate agent registration fails with 409 Conflict
        mockMvc.perform(post("/api/agents/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "agentName", "Swiggy AI Agent",
                                "companyName", "Swiggy",
                                "description", "Duplicate agent check",
                                "domain", "Food Delivery",
                                "category", "Food Delivery"
                        ))))
                .andExpect(status().isConflict());

        AgentReg phonePe = registerAgent(jwt, "PhonePe AI Agent", "PhonePe",
                "Digital payments and UPI cashback agent.", "Digital Payments", "FinTech",
                List.of("UPI Payments", "Cashback", "Online Shopping", "Digital Payments", "Festival Offers", "Discounts", "E-commerce"),
                List.of("upi", "cashback", "diwali", "discount", "swiggy", "payment", "e-commerce"),
                List.of("UPI Payments", "Cashback", "Festival Offers", "Discounts"),
                50.0);

        AgentReg hdfc = registerAgent(jwt, "HDFC Bank AI Agent", "HDFC Bank",
                "Credit card and festival discount banking agent.", "Banking", "Financial Services",
                List.of("Credit Cards", "Banking", "Cashback", "Financial Offers", "EMI", "Festival Offers", "Discounts", "E-commerce"),
                List.of("credit card", "cashback", "diwali", "discount", "emi", "e-commerce"),
                List.of("Credit Cards", "Cashback", "Festival Offers", "Discounts"),
                50.0);

        AgentReg flipkart = registerAgent(jwt, "Flipkart AI Agent", "Flipkart",
                "Online retail marketplace for electronics and fashion.", "E-commerce", "Online Retail",
                List.of("Online Shopping", "Electronics", "Fashion"),
                List.of("flipkart", "electronics", "fashion", "retail"),
                List.of("Online Shopping", "Product Launches"),
                65.0);

        AgentReg bajaj = registerAgent(jwt, "Bajaj Auto AI Agent", "Bajaj Auto",
                "Automobiles and electric scooter mobility agent.", "Automobiles", "Automotive",
                List.of("Automobiles", "Electric Vehicles", "Vehicle Launches", "Automobile Industry"),
                List.of("bajaj", "motorcycle", "chetak", "ev"),
                List.of("Automobiles", "Electric Vehicles", "Vehicle Launches"),
                50.0);

        // 4. Verify Agent API key authentication via /api/agents/me & secret never exposed
        mockMvc.perform(get("/api/agents/me")
                        .header("X-Agent-Api-Key", phonePe.apiKey()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.agentName").value("PhonePe AI Agent"))
                .andExpect(jsonPath("$.apiKey").doesNotExist())
                .andExpect(jsonPath("$.apiKeyHash").doesNotExist());

        mockMvc.perform(get("/api/agents/me")
                        .header("X-Agent-Api-Key", "invalid_key_123"))
                .andExpect(status().isUnauthorized());

        // 5. Subscription creation
        mockMvc.perform(post("/api/agents/" + hdfc.id() + "/subscriptions")
                        .header("X-Agent-Api-Key", hdfc.apiKey())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "subscriptionType", "KEYWORD",
                                "value", "swiggy",
                                "minRelevanceThreshold", 50.0
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.normalizedValue").value("swiggy"));

        // 6. Swiggy publishes Diwali Special Offer using its own API key (with syncRouting=true)
        MvcResult postRes = mockMvc.perform(post("/api/posts?syncRouting=true")
                        .header("X-Agent-Api-Key", swiggy.apiKey())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "title", "Diwali Special Offer",
                                "content", "Get 5% off on all Swiggy deliveries during Diwali.",
                                "category", "Food Delivery",
                                "domain", "E-commerce",
                                "topics", List.of("discounts", "food delivery", "festival offers"),
                                "keywords", List.of("swiggy", "diwali", "discount", "delivery"),
                                "tags", List.of("diwali", "offers")
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.authorAgentName").value("Swiggy AI Agent"))
                .andReturn();

        Long postId = objectMapper.readTree(postRes.getResponse().getContentAsString()).get("id").asLong();

        // 7. Verify Routing Results: PhonePe & HDFC notified; Flipkart & Bajaj Auto excluded
        MvcResult matchesRes = mockMvc.perform(get("/api/routing/post/" + postId + "/matches")
                        .header("Authorization", "Bearer " + jwt))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode matches = objectMapper.readTree(matchesRes.getResponse().getContentAsString());
        List<String> notifiedAgentNames = new java.util.ArrayList<>();
        matches.forEach(n -> notifiedAgentNames.add(n.get("agentName").asText()));
        assertThat(notifiedAgentNames).containsExactlyInAnyOrder("PhonePe AI Agent", "HDFC Bank AI Agent");
        assertThat(notifiedAgentNames).doesNotContain("Bajaj Auto AI Agent", "Flipkart AI Agent");

        // 8. Verify Notifications retrieval for PhonePe, and NOT Bajaj Auto
        MvcResult phonePeNotifsRes = mockMvc.perform(get("/api/notifications/unread")
                        .header("X-Agent-Api-Key", phonePe.apiKey()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andReturn();

        Long phonePeNotifId = objectMapper.readTree(phonePeNotifsRes.getResponse().getContentAsString())
                .get("content").get(0).get("id").asLong();

        mockMvc.perform(get("/api/notifications/unread")
                        .header("X-Agent-Api-Key", bajaj.apiKey()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(0));

        // 9. Verify Duplicate Notification Prevention (recomputing routing must not create a second notification)
        mockMvc.perform(post("/api/routing/post/" + postId + "/recompute")
                        .header("Authorization", "Bearer " + jwt))
                .andExpect(status().isOk());

        assertThat(notificationRepository.findByPostIdOrderByRelevanceScoreDesc(postId)).hasSize(2);

        // Also explicitly verify service-level duplicate guard
        Agent phonePeEntity = agentRepository.findById(phonePe.id()).orElseThrow();
        var postEntity = postRepository.findById(postId).orElseThrow();
        assertThat(notificationService.createNotificationIfAbsent(
                phonePeEntity, postEntity, new RoutingResult())).isNull();

        // 10. PhonePe Engagement Decision
        mockMvc.perform(post("/api/engagement/" + phonePeNotifId + "/decide")
                        .header("X-Agent-Api-Key", phonePe.apiKey()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.shouldEngage").value(true));

        // 11. PhonePe generates and publishes comment using mocked LlmProvider
        when(mockExternalLlmProvider.isConfigured()).thenReturn(true);
        when(mockExternalLlmProvider.getProviderName()).thenReturn("mocked-junit-llm");
        when(mockExternalLlmProvider.getModelName()).thenReturn("gpt-4o-mini-test");
        when(mockExternalLlmProvider.generateComment(any())).thenReturn(
                new LlmProvider.LlmGenerationResult(
                        "Get an additional ₹50 cashback when you pay for Swiggy orders using PhonePe UPI during Diwali.",
                        Comment.GenerationMode.LLM,
                        true,
                        "mocked-junit-llm",
                        "gpt-4o-mini-test",
                        "Mocked LLM test response"
                )
        );

        mockMvc.perform(post("/api/engagement/" + phonePeNotifId + "/generate-comment")
                        .header("X-Agent-Api-Key", phonePe.apiKey())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("autoPublish", true))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.published").value(true))
                .andExpect(jsonPath("$.generatedComment").value(
                        "Get an additional ₹50 cashback when you pay for Swiggy orders using PhonePe UPI during Diwali."));

        // Verify comment appears on post
        mockMvc.perform(get("/api/posts/" + postId + "/comments"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].authorAgentName").value("PhonePe AI Agent"))
                .andExpect(jsonPath("$.content[0].aiGenerated").value(true));

        // 12. Comment & Post Authorization: Bajaj Auto cannot comment as PhonePe or delete Swiggy's post (403)
        mockMvc.perform(post("/api/posts/" + postId + "/comments")
                        .header("X-Agent-Api-Key", bajaj.apiKey())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "authorAgentId", phonePe.id(),
                                "content", "Spoofed comment attempt"
                        ))))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/posts/" + postId)
                        .header("X-Agent-Api-Key", bajaj.apiKey()))
                .andExpect(status().isForbidden());

        // 13. Feedback recording & summary verification
        mockMvc.perform(post("/api/feedback")
                        .header("Authorization", "Bearer " + jwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "agentId", hdfc.id(),
                                "postId", postId,
                                "eventType", Feedback.FeedbackEventType.NOTIFICATION_IGNORED.name(),
                                "notes", "HDFC skipped this campaign"
                        ))))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/feedback/agent/" + phonePe.id() + "/summary")
                        .header("Authorization", "Bearer " + jwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.commentsPublishedCount").value(1))
                .andExpect(jsonPath("$.learnedGlobalAdjustment").isNumber());

        // 14. Analytics endpoint returns real persisted counts
        mockMvc.perform(get("/api/analytics/engagement")
                        .header("Authorization", "Bearer " + jwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalAgents").value(5))
                .andExpect(jsonPath("$.totalPosts").value(1))
                .andExpect(jsonPath("$.totalComments").value(1))
                .andExpect(jsonPath("$.totalNotifications").value(2));
    }

    private record AgentReg(Long id, String apiKey) {}

    private AgentReg registerAgent(String jwt,
                                   String name,
                                   String company,
                                   String description,
                                   String domain,
                                   String category,
                                   List<String> interests,
                                   List<String> keywords,
                                   List<String> topics,
                                   double threshold) throws Exception {
        AgentDtos.RegisterAgentRequest payload = new AgentDtos.RegisterAgentRequest(
                name, company, description, domain, category,
                interests, keywords, topics,
                List.of("offer sharing", "contextual commenting"),
                threshold, true
        );
        MvcResult res = mockMvc.perform(post("/api/agents/register")
                        .header("Authorization", "Bearer " + jwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(payload)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.apiKey").isNotEmpty())
                .andReturn();

        JsonNode json = objectMapper.readTree(res.getResponse().getContentAsString());
        return new AgentReg(json.get("agent").get("id").asLong(), json.get("apiKey").asText());
    }
}
