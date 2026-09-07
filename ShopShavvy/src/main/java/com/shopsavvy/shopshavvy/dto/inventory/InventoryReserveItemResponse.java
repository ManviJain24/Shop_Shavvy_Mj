package com.shopsavvy.shopshavvy.dto.inventory;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class InventoryReserveItemResponse {

    private String productVariationId;
    private int quantityReserved;
    private int remainingQuantity;
}
