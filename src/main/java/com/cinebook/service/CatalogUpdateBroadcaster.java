package com.cinebook.service;

import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;

import java.time.Instant;

@Component
public class CatalogUpdateBroadcaster {
    public static final String TOPIC = "/topic/catalog-updated";

    private final SimpMessagingTemplate messagingTemplate;

    public CatalogUpdateBroadcaster(SimpMessagingTemplate messagingTemplate) {
        this.messagingTemplate = messagingTemplate;
    }

    public void publish(Instant lastUpdated, int movieCount) {
        messagingTemplate.convertAndSend(TOPIC, new CatalogUpdate(lastUpdated, movieCount));
    }

    public record CatalogUpdate(Instant lastUpdated, int movieCount) { }
}
