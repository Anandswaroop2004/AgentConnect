package com.agentconnect.ai;

public interface EmbeddingProvider {
    boolean isAvailable();
    String getProviderName();
    String getModelName();
    double cosineSimilarity(String textA, String textB);
}
