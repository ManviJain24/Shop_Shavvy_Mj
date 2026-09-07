package com.shopsavvy.shopshavvy.kafka.event;

import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

@Getter
@Setter
public class OrderStatusChangedEvent {

    private String eventId;
    private String orderId;
    private String customerId;
    private String previousStatus;
    private String newStatus;
    private String reason;
    private Instant occurredAt;
}
