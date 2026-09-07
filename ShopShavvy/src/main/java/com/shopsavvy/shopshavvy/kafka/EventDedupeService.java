package com.shopsavvy.shopshavvy.kafka;

import org.springframework.stereotype.Component;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class EventDedupeService {

    private final Set<String> processed = ConcurrentHashMap.newKeySet();

    public boolean isProcessed(String eventId) {
        return processed.contains(eventId);
    }

    public void markProcessed(String eventId) {
        processed.add(eventId);
    }
}
