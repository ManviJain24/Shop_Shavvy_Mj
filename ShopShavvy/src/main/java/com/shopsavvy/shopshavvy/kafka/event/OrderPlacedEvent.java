package com.shopsavvy.shopshavvy.kafka.event;

import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

@Getter
@Setter
public class OrderPlacedEvent {

    private String eventId;
    private String orderId;
    private String customerId;
    private BigDecimal amountTotal;
    private List<OrderItemEvent> items;
    private Instant occurredAt;
}
