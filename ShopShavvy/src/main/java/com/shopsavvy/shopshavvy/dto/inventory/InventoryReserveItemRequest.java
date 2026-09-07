package com.shopsavvy.shopshavvy.dto.inventory;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class InventoryReserveItemRequest {

    @NotBlank(message = "{validation.product.variation.id.required}")
    private String productVariationId;

    @NotNull(message = "{validation.quantity.mandatory}")
    @Min(value = 1, message = "{validation.quantity.value}")
    private Integer quantity;
}
