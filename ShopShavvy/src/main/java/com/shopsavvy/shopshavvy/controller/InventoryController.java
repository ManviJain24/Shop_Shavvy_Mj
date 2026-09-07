package com.shopsavvy.shopshavvy.controller;

import com.shopsavvy.shopshavvy.dto.inventory.InventoryReserveRequest;
import com.shopsavvy.shopshavvy.dto.inventory.InventoryReserveResponse;
import com.shopsavvy.shopshavvy.service.InventoryService;
import com.shopsavvy.shopshavvy.utilities.SuccessMessageResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/inventory")
public class InventoryController {

    private final InventoryService inventoryService;

    @PostMapping("/reserve")
    public ResponseEntity<SuccessMessageResponse<InventoryReserveResponse>> reserveInventory(
            @Valid @RequestBody InventoryReserveRequest request
    ) {
        InventoryReserveResponse response = inventoryService.reserveInventory(request);
        return ResponseEntity.status(HttpStatus.OK).body(SuccessMessageResponse.success(response));
    }
}
