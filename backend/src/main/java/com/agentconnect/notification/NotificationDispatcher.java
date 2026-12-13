package com.agentconnect.notification;

import com.agentconnect.routing.RelevanceRoutingEngine;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Service
public class NotificationDispatcher {

    private static final Logger log = LoggerFactory.getLogger(NotificationDispatcher.class);
    private static final int MAX_RETRIES = 3;

    private final RelevanceRoutingEngine routingEngine;

    public NotificationDispatcher(RelevanceRoutingEngine routingEngine) {
        this.routingEngine = routingEngine;
    }

    @Async("routingExecutor")
    public void dispatchRoutingAsync(Long postId) {
        int attempt = 0;
        while (attempt < MAX_RETRIES) {
            attempt++;
            try {
                routingEngine.routePost(postId);
                return;
            } catch (Exception ex) {
                log.warn("Async routing attempt {}/{} failed for post {}: {}", attempt, MAX_RETRIES, postId, ex.getMessage());
                if (attempt >= MAX_RETRIES) {
                    log.error("Exhausted retries for async routing of post {}", postId, ex);
                } else {
                    try {
                        Thread.sleep(150L * attempt);
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        return;
                    }
                }
            }
        }
    }
}
