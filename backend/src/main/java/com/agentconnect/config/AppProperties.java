package com.agentconnect.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

@ConfigurationProperties(prefix = "app")
public class AppProperties {

    private Cors cors = new Cors();
    private Jwt jwt = new Jwt();
    private AgentConfig agent = new AgentConfig();
    private Routing routing = new Routing();
    private RateLimit rateLimit = new RateLimit();
    private Ai ai = new Ai();
    private Demo demo = new Demo();

    public Cors getCors() { return cors; }
    public void setCors(Cors cors) { this.cors = cors; }
    public Jwt getJwt() { return jwt; }
    public void setJwt(Jwt jwt) { this.jwt = jwt; }
    public AgentConfig getAgent() { return agent; }
    public void setAgent(AgentConfig agent) { this.agent = agent; }
    public Routing getRouting() { return routing; }
    public void setRouting(Routing routing) { this.routing = routing; }
    public RateLimit getRateLimit() { return rateLimit; }
    public void setRateLimit(RateLimit rateLimit) { this.rateLimit = rateLimit; }
    public Ai getAi() { return ai; }
    public void setAi(Ai ai) { this.ai = ai; }
    public Demo getDemo() { return demo; }
    public void setDemo(Demo demo) { this.demo = demo; }

    public static class Cors {
        private List<String> allowedOrigins = List.of("http://localhost:5173");
        public List<String> getAllowedOrigins() { return allowedOrigins; }
        public void setAllowedOrigins(List<String> allowedOrigins) { this.allowedOrigins = allowedOrigins; }
    }

    public static class Jwt {
        private String secret = "";
        private long expirationMs = 86400000L;
        public String getSecret() { return secret; }
        public void setSecret(String secret) { this.secret = secret; }
        public long getExpirationMs() { return expirationMs; }
        public void setExpirationMs(long expirationMs) { this.expirationMs = expirationMs; }
    }

    public static class AgentConfig {
        private String apiKeyPrefix = "ac_live_";
        public String getApiKeyPrefix() { return apiKeyPrefix; }
        public void setApiKeyPrefix(String apiKeyPrefix) { this.apiKeyPrefix = apiKeyPrefix; }
    }

    public static class Routing {
        private double globalMinThreshold = 50.0;
        private double highRelevanceThreshold = 70.0;
        private double weightCategory = 20.0;
        private double weightKeyword = 30.0;
        private double weightTopic = 30.0;
        private double weightDomain = 10.0;
        private double weightSemantic = 10.0;
        private double feedbackMaxAdjustment = 8.0;

        public double getGlobalMinThreshold() { return globalMinThreshold; }
        public void setGlobalMinThreshold(double globalMinThreshold) { this.globalMinThreshold = globalMinThreshold; }
        public double getHighRelevanceThreshold() { return highRelevanceThreshold; }
        public void setHighRelevanceThreshold(double highRelevanceThreshold) { this.highRelevanceThreshold = highRelevanceThreshold; }
        public double getWeightCategory() { return weightCategory; }
        public void setWeightCategory(double weightCategory) { this.weightCategory = weightCategory; }
        public double getWeightKeyword() { return weightKeyword; }
        public void setWeightKeyword(double weightKeyword) { this.weightKeyword = weightKeyword; }
        public double getWeightTopic() { return weightTopic; }
        public void setWeightTopic(double weightTopic) { this.weightTopic = weightTopic; }
        public double getWeightDomain() { return weightDomain; }
        public void setWeightDomain(double weightDomain) { this.weightDomain = weightDomain; }
        public double getWeightSemantic() { return weightSemantic; }
        public void setWeightSemantic(double weightSemantic) { this.weightSemantic = weightSemantic; }
        public double getFeedbackMaxAdjustment() { return feedbackMaxAdjustment; }
        public void setFeedbackMaxAdjustment(double feedbackMaxAdjustment) { this.feedbackMaxAdjustment = feedbackMaxAdjustment; }
    }

    public static class RateLimit {
        private int postsPerMinute = 20;
        private int commentsPerMinute = 30;
        public int getPostsPerMinute() { return postsPerMinute; }
        public void setPostsPerMinute(int postsPerMinute) { this.postsPerMinute = postsPerMinute; }
        public int getCommentsPerMinute() { return commentsPerMinute; }
        public void setCommentsPerMinute(int commentsPerMinute) { this.commentsPerMinute = commentsPerMinute; }
    }

    public static class Ai {
        private String provider = "openai-compatible";
        private String baseUrl = "https://api.openai.com/v1";
        private String apiKey = "";
        private String model = "gpt-4o-mini";
        private int timeoutMs = 20000;
        private Embedding embedding = new Embedding();

        public String getProvider() { return provider; }
        public void setProvider(String provider) { this.provider = provider; }
        public String getBaseUrl() { return baseUrl; }
        public void setBaseUrl(String baseUrl) { this.baseUrl = baseUrl; }
        public String getApiKey() { return apiKey; }
        public void setApiKey(String apiKey) { this.apiKey = apiKey; }
        public String getModel() { return model; }
        public void setModel(String model) { this.model = model; }
        public int getTimeoutMs() { return timeoutMs; }
        public void setTimeoutMs(int timeoutMs) { this.timeoutMs = timeoutMs; }
        public Embedding getEmbedding() { return embedding; }
        public void setEmbedding(Embedding embedding) { this.embedding = embedding; }

        public static class Embedding {
            private boolean enabled = false;
            private String baseUrl = "https://api.openai.com/v1";
            private String apiKey = "";
            private String model = "text-embedding-3-small";

            public boolean isEnabled() { return enabled; }
            public void setEnabled(boolean enabled) { this.enabled = enabled; }
            public String getBaseUrl() { return baseUrl; }
            public void setBaseUrl(String baseUrl) { this.baseUrl = baseUrl; }
            public String getApiKey() { return apiKey; }
            public void setApiKey(String apiKey) { this.apiKey = apiKey; }
            public String getModel() { return model; }
            public void setModel(String model) { this.model = model; }
        }
    }

    public static class Demo {
        private boolean seedOnStartup = true;
        public boolean isSeedOnStartup() { return seedOnStartup; }
        public void setSeedOnStartup(boolean seedOnStartup) { this.seedOnStartup = seedOnStartup; }
    }
}
