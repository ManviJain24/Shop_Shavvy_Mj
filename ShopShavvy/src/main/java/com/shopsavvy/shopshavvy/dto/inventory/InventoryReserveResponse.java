package com.shopsavvy.shopshavvy.dto.inventory;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class InventoryReserveResponse {

    private List<InventoryReserveItemResponse> reservedItems;
}
