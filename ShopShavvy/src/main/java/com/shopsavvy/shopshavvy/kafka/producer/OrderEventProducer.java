package com.shopsavvy.shopshavvy.kafka.producer;

import com.shopsavvy.shopshavvy.kafka.KafkaTopics;
import com.shopsavvy.shopshavvy.kafka.event.InventoryUpdatedEvent;
import com.shopsavvy.shopshavvy.kafka.event.OrderStatusChangedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class OrderEventProducer {

    private final KafkaTemplate<String, Object> kafkaTemplate;

    public void publishOrderStatusChanged(OrderStatusChangedEvent event) {
        kafkaTemplate.send(KafkaTopics.ORDERS_STATUS_CHANGED, event.getOrderId(), event);
        log.info("Published {} for order {} status {}", KafkaTopics.ORDERS_STATUS_CHANGED, event.getOrderId(), event.getNewStatus());
    }

    public void publishInventoryUpdated(InventoryUpdatedEvent event) {
        kafkaTemplate.send(KafkaTopics.INVENTORY_UPDATED, event.getProductVariationId(), event);
        log.info("Published {} for variation {}", KafkaTopics.INVENTORY_UPDATED, event.getProductVariationId());
    }
}
