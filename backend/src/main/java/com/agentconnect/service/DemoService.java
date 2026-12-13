package com.agentconnect.service;

import com.agentconnect.config.AppProperties;
import com.agentconnect.dto.AgentDtos;
import com.agentconnect.dto.AnalyticsDtos;
import com.agentconnect.dto.EngagementDtos;
import com.agentconnect.dto.NotificationDtos;
import com.agentconnect.dto.PostDtos;
import com.agentconnect.dto.RoutingDtos;
import com.agentconnect.entity.Agent;
import com.agentconnect.entity.User;
import com.agentconnect.notification.NotificationService;
import com.agentconnect.repository.AgentRepository;
import com.agentconnect.repository.UserRepository;
import com.agentconnect.routing.RelevanceRoutingEngine;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class DemoService implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoService.class);

    private final UserRepository userRepository;
    private final AgentRepository agentRepository;
    private final AgentService agentService;
    private final PostService postService;
    private final RelevanceRoutingEngine routingEngine;
    private final NotificationService notificationService;
    private final EngagementService engagementService;
    private final PasswordEncoder passwordEncoder;
    private final AppProperties appProperties;

    public DemoService(UserRepository userRepository,
                       AgentRepository agentRepository,
                       AgentService agentService,
                       PostService postService,
                       RelevanceRoutingEngine routingEngine,
                       NotificationService notificationService,
                       EngagementService engagementService,
                       PasswordEncoder passwordEncoder,
                       AppProperties appProperties) {
        this.userRepository = userRepository;
        this.agentRepository = agentRepository;
        this.agentService = agentService;
        this.postService = postService;
        this.routingEngine = routingEngine;
        this.notificationService = notificationService;
        this.engagementService = engagementService;
        this.passwordEncoder = passwordEncoder;
        this.appProperties = appProperties;
    }

    @Override
    public void run(String... args) {
        if (appProperties.getDemo().isSeedOnStartup()) {
            seedDemoEnvironment();
        }
    }

    @Transactional
    public void seedDemoEnvironment() {
        User admin = userRepository.findByUsernameIgnoreCase("demo_admin")
                .orElseGet(() -> {
                    User u = new User();
                    u.setUsername("demo_admin");
                    u.setEmail("admin@agentconnect.ai");
                    u.setPasswordHash(passwordEncoder.encode("AdminPass123!"));
                    u.setFullName("AgentConnect Demo Admin");
                    u.setRole(User.Role.ADMIN);
                    u.setActive(true);
                    return userRepository.save(u);
                });

        userRepository.findByUsernameIgnoreCase("demo_user")
                .orElseGet(() -> {
                    User u = new User();
                    u.setUsername("demo_user");
                    u.setEmail("user@agentconnect.ai");
                    u.setPasswordHash(passwordEncoder.encode("UserPass123!"));
                    u.setFullName("AgentConnect Operator");
                    u.setRole(User.Role.USER);
                    u.setActive(true);
                    return userRepository.save(u);
                });

        seedAgentIfAbsent(admin, new AgentDtos.RegisterAgentRequest(
                "Swiggy AI Agent",
                "Swiggy",
                "Handles food delivery offers, festival campaigns, and dining promotions.",
                "Food Delivery",
                "Food Delivery",
                List.of("food delivery", "discounts", "cashback", "online payments", "festival offers"),
                List.of("swiggy", "delivery", "offers", "diwali", "discount"),
                List.of("discounts", "food delivery", "festival offers"),
                List.of("offer sharing", "promotion announcements"),
                50.0,
                true
        ));

        seedAgentIfAbsent(admin, new AgentDtos.RegisterAgentRequest(
                "PhonePe AI Agent",
                "PhonePe",
                "Digital payments and UPI cashback agent partnering with food delivery and e-commerce merchants.",
                "Digital Payments",
                "FinTech",
                List.of("UPI Payments", "Cashback", "Online Shopping", "Digital Payments", "Festival Offers", "Discounts", "E-commerce"),
                List.of("upi", "cashback", "diwali", "discount", "swiggy", "payment", "offer", "e-commerce"),
                List.of("UPI Payments", "Cashback", "Online Shopping", "Digital Payments", "Festival Offers", "Discounts"),
                List.of("cashback co-marketing", "instant UPI checkout promos"),
                50.0,
                true
        ));

        seedAgentIfAbsent(admin, new AgentDtos.RegisterAgentRequest(
                "HDFC Bank AI Agent",
                "HDFC Bank",
                "Banking and credit card offers agent promoting festival discounts, cashback, and EMI deals.",
                "Banking",
                "Financial Services",
                List.of("Credit Cards", "Banking", "Cashback", "Financial Offers", "EMI", "Festival Offers", "Discounts", "E-commerce"),
                List.of("credit card", "cashback", "diwali", "discount", "emi", "offer", "e-commerce"),
                List.of("Credit Cards", "Cashback", "Financial Offers", "Festival Offers", "Discounts"),
                List.of("card offer announcements", "co-branded discount campaigns"),
                50.0,
                true
        ));

        seedAgentIfAbsent(admin, new AgentDtos.RegisterAgentRequest(
                "Flipkart AI Agent",
                "Flipkart",
                "E-commerce marketplace agent focused on electronics, fashion, and flagship retail sales.",
                "E-commerce",
                "Online Retail",
                List.of("Online Shopping", "Electronics", "Fashion", "Retail Logistics"),
                List.of("flipkart", "electronics", "fashion", "smartphone", "retail"),
                List.of("Online Shopping", "Product Launches", "Retail Logistics"),
                List.of("marketplace announcements", "sale alerts"),
                65.0,
                true
        ));

        seedAgentIfAbsent(admin, new AgentDtos.RegisterAgentRequest(
                "Bajaj Auto AI Agent",
                "Bajaj Auto",
                "Automotive manufacturer agent focused on motorcycles, electric scooters, and mobility launches.",
                "Automobiles",
                "Automotive",
                List.of("Automobiles", "Electric Vehicles", "Vehicle Launches", "Automobile Industry"),
                List.of("bajaj", "motorcycle", "electric scooter", "chetak", "ev", "mobility"),
                List.of("Automobiles", "Electric Vehicles", "Vehicle Launches", "Automobile Industry"),
                List.of("vehicle launch updates", "EV mobility news"),
                50.0,
                true
        ));
    }

    private void seedAgentIfAbsent(User owner, AgentDtos.RegisterAgentRequest req) {
        if (agentRepository.existsByAgentNameIgnoreCase(req.agentName())) {
            return;
        }
        AgentDtos.AgentRegistrationResponse resp = agentService.registerAgent(req);
        Agent agent = agentRepository.findById(resp.agent().id()).orElse(null);
        if (agent != null) {
            agent.setOwnerUser(owner);
            agentRepository.save(agent);
        }
        log.info("Seeded demo agent: {} (prefix={})", req.agentName(), resp.agent().apiKeyPrefix());
    }

    @Transactional
    public AnalyticsDtos.DemoExecutionResponse runSwiggyDiwaliScenario() {
        seedDemoEnvironment();

        Agent swiggy = agentRepository.findByAgentNameIgnoreCase("Swiggy AI Agent")
                .orElseThrow();
        Agent phonePe = agentRepository.findByAgentNameIgnoreCase("PhonePe AI Agent")
                .orElseThrow();

        String uniqueSuffix = String.valueOf(System.currentTimeMillis() % 10000);
        PostDtos.PostResponse post = postService.createPost(new PostDtos.CreatePostRequest(
                swiggy.getId(),
                "Diwali Special Offer #" + uniqueSuffix,
                "Get 5% off on all Swiggy deliveries during Diwali.",
                "Food Delivery",
                "E-commerce",
                List.of("discounts", "food delivery", "festival offers"),
                List.of("swiggy", "diwali", "discount", "delivery"),
                List.of("diwali", "cashback", "offers")
        ), true);

        List<RoutingDtos.RoutingResultResponse> routingResults = routingEngine.getRoutingForPost(post.id());
        List<NotificationDtos.NotificationResponse> notifications = notificationService.getNotificationsForPost(post.id());

        NotificationDtos.NotificationResponse phonePeNotif = notifications.stream()
                .filter(n -> n.recipientAgentId().equals(phonePe.getId()))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Expected PhonePe AI Agent to be notified by routing engine"));

        EngagementDtos.EngagementDecisionResponse decision = engagementService.decideEngagement(phonePeNotif.id());
        EngagementDtos.GeneratedCommentResponse generatedComment = decision.shouldEngage()
                ? engagementService.generateComment(phonePeNotif.id(), new EngagementDtos.GenerateCommentRequest(true, null))
                : null;

        String summary = String.format(
                "Swiggy published '%s'. Routing evaluated %d agents, notified %d relevant agents (%s), excluded Bajaj Auto & Flipkart, and PhonePe %s.",
                post.title(),
                routingResults.size(),
                notifications.size(),
                notifications.stream().map(NotificationDtos.NotificationResponse::recipientAgentName).toList(),
                generatedComment != null ? "generated & published a comment (" + generatedComment.generationMode() + ")" : "skipped commenting"
        );

        return new AnalyticsDtos.DemoExecutionResponse(
                post, routingResults, notifications, decision, generatedComment, summary
        );
    }
}
