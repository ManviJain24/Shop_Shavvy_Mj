package com.shopsavvy.shopshavvy.kafka.event;

import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

@Getter
@Setter
public class InventoryUpdatedEvent {

    private String eventId;
    private String orderId;
    private String productVariationId;
    private int quantityReserved;
    private int remainingQuantity;
    private Instant occurredAt;
}
