package com.shopsavvy.shopshavvy.kafka.consumer;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.shopsavvy.shopshavvy.dto.inventory.InventoryReserveItemRequest;
import com.shopsavvy.shopshavvy.dto.inventory.InventoryReserveRequest;
import com.shopsavvy.shopshavvy.dto.inventory.InventoryReserveResponse;
import com.shopsavvy.shopshavvy.exception.InsufficientStockException;
import com.shopsavvy.shopshavvy.kafka.EventDedupeService;
import com.shopsavvy.shopshavvy.kafka.KafkaTopics;
import com.shopsavvy.shopshavvy.kafka.event.InventoryUpdatedEvent;
import com.shopsavvy.shopshavvy.kafka.event.OrderItemEvent;
import com.shopsavvy.shopshavvy.kafka.event.OrderPlacedEvent;
import com.shopsavvy.shopshavvy.kafka.event.OrderStatusChangedEvent;
import com.shopsavvy.shopshavvy.kafka.producer.OrderEventProducer;
import com.shopsavvy.shopshavvy.service.InventoryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Component
@RequiredArgsConstructor
public class OrderPlacedConsumer {

    private final InventoryService inventoryService;
    private final OrderEventProducer orderEventProducer;
    private final EventDedupeService eventDedupeService;
    private final ObjectMapper objectMapper;

    @KafkaListener(topics = KafkaTopics.ORDERS_PLACED, groupId = KafkaTopics.SHOPSHAVVY_FULFILLMENT_GROUP)
    public void onOrderPlaced(ConsumerRecord<String, Object> record, Acknowledgment acknowledgment) {
        OrderPlacedEvent event = convert(record.value(), OrderPlacedEvent.class);
        if (event == null || event.getEventId() == null) {
            acknowledgment.acknowledge();
            return;
        }

        String dedupeKey = "fulfillment:" + event.getEventId();
        if (eventDedupeService.isProcessed(dedupeKey)) {
            acknowledgment.acknowledge();
            return;
        }

        try {
            InventoryReserveRequest request = new InventoryReserveRequest();
            request.setItems(event.getItems().stream()
                    .map(this::toReserveItem)
                    .collect(Collectors.toList()));

            InventoryReserveResponse response = inventoryService.reserveInventory(request);
            publishStatusChanged(event, "PENDING", "CONFIRMED", "INVENTORY_RESERVED");
            publishInventoryUpdates(event, response);
            log.info("Reserved inventory for order {}", event.getOrderId());
        } catch (InsufficientStockException ex) {
            log.warn("Insufficient stock for order {}: {}", event.getOrderId(), ex.getMessage());
            publishStatusChanged(event, "PENDING", "REJECTED", "INSUFFICIENT_STOCK");
        } catch (Exception ex) {
            log.error("Failed to reserve inventory for order {}", event.getOrderId(), ex);
            publishStatusChanged(event, "PENDING", "REJECTED", "INVENTORY_RESERVE_FAILED");
        }

        eventDedupeService.markProcessed(dedupeKey);
        acknowledgment.acknowledge();
    }

    private InventoryReserveItemRequest toReserveItem(OrderItemEvent item) {
        InventoryReserveItemRequest request = new InventoryReserveItemRequest();
        request.setProductVariationId(item.getProductVariationId());
        request.setQuantity(item.getQuantity());
        return request;
    }

    private void publishStatusChanged(
            OrderPlacedEvent placedEvent,
            String previousStatus,
            String newStatus,
            String reason
    ) {
        OrderStatusChangedEvent statusEvent = new OrderStatusChangedEvent();
        statusEvent.setEventId(UUID.randomUUID().toString());
        statusEvent.setOrderId(placedEvent.getOrderId());
        statusEvent.setCustomerId(placedEvent.getCustomerId());
        statusEvent.setPreviousStatus(previousStatus);
        statusEvent.setNewStatus(newStatus);
        statusEvent.setReason(reason);
        statusEvent.setOccurredAt(Instant.now());
        orderEventProducer.publishOrderStatusChanged(statusEvent);
    }

    private void publishInventoryUpdates(OrderPlacedEvent placedEvent, InventoryReserveResponse reserveResponse) {
        if (reserveResponse.getReservedItems() == null) {
            return;
        }
        reserveResponse.getReservedItems().forEach(item -> {
            InventoryUpdatedEvent inventoryEvent = new InventoryUpdatedEvent();
            inventoryEvent.setEventId(UUID.randomUUID().toString());
            inventoryEvent.setOrderId(placedEvent.getOrderId());
            inventoryEvent.setProductVariationId(item.getProductVariationId());
            inventoryEvent.setQuantityReserved(item.getQuantityReserved());
            inventoryEvent.setRemainingQuantity(item.getRemainingQuantity());
            inventoryEvent.setOccurredAt(Instant.now());
            orderEventProducer.publishInventoryUpdated(inventoryEvent);
        });
    }

    private <T> T convert(Object value, Class<T> type) {
        if (value == null) {
            return null;
        }
        if (type.isInstance(value)) {
            return type.cast(value);
        }
        return objectMapper.convertValue(value, type);
    }
}
