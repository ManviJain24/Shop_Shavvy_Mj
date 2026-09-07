package com.shopsavvy.shopshavvy.dto.inventory;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
public class InventoryReserveRequest {

    @NotEmpty(message = "{validation.inventory.items.required}")
    @Valid
    private List<InventoryReserveItemRequest> items;
}
