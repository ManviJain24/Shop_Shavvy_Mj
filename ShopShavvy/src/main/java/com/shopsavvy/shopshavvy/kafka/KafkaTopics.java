package com.shopsavvy.shopshavvy.kafka;

public final class KafkaTopics {

    public static final String ORDERS_PLACED = "orders.placed.v1";
    public static final String ORDERS_STATUS_CHANGED = "orders.status-changed.v1";
    public static final String INVENTORY_UPDATED = "inventory.updated.v1";

    public static final String SHOPSHAVVY_FULFILLMENT_GROUP = "shopshavvy-fulfillment-group";

    private KafkaTopics() {
    }
}
