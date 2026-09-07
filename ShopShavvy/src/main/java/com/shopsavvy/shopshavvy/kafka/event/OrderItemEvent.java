package com.shopsavvy.shopshavvy.kafka.event;

import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
public class OrderItemEvent {

    private String productVariationId;
    private int quantity;
    private BigDecimal unitPrice;
}
