package com.shopsavvy.shopshavvy;

import com.shopsavvy.shopshavvy.dto.inventory.InventoryReserveItemRequest;
import com.shopsavvy.shopshavvy.dto.inventory.InventoryReserveRequest;
import com.shopsavvy.shopshavvy.exception.InsufficientStockException;
import com.shopsavvy.shopshavvy.exception.ResourceNotFoundException;
import com.shopsavvy.shopshavvy.model.product.ProductVariation;
import com.shopsavvy.shopshavvy.repository.ProductVariationRepository;
import com.shopsavvy.shopshavvy.service.InventoryService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.MessageSource;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class InventoryServiceTest {

    @Mock
    private ProductVariationRepository productVariationRepository;

    @Mock
    private MessageSource messageSource;

    @InjectMocks
    private InventoryService inventoryService;

    private ProductVariation variation;

    @BeforeEach
    void setUp() {
        variation = new ProductVariation();
        variation.setId("var-1");
        variation.setQuantity(10);
        variation.setActive(true);
    }

    @Test
    void reserveInventoryDecrementsStockWhenAvailable() {
        InventoryReserveRequest request = new InventoryReserveRequest();
        InventoryReserveItemRequest item = new InventoryReserveItemRequest();
        item.setProductVariationId("var-1");
        item.setQuantity(3);
        request.setItems(List.of(item));

        ProductVariation updated = new ProductVariation();
        updated.setId("var-1");
        updated.setQuantity(7);

        when(productVariationRepository.findById("var-1")).thenReturn(Optional.of(variation), Optional.of(updated));
        when(productVariationRepository.decrementQuantity("var-1", 3)).thenReturn(1);

        var response = inventoryService.reserveInventory(request);

        assertThat(response.getReservedItems()).hasSize(1);
        assertThat(response.getReservedItems().get(0).getQuantityReserved()).isEqualTo(3);
        assertThat(response.getReservedItems().get(0).getRemainingQuantity()).isEqualTo(7);
        verify(productVariationRepository).decrementQuantity("var-1", 3);
    }

    @Test
    void reserveInventoryThrowsWhenStockInsufficient() {
        InventoryReserveRequest request = new InventoryReserveRequest();
        InventoryReserveItemRequest item = new InventoryReserveItemRequest();
        item.setProductVariationId("var-1");
        item.setQuantity(20);
        request.setItems(List.of(item));

        when(productVariationRepository.findById("var-1")).thenReturn(Optional.of(variation));
        when(productVariationRepository.decrementQuantity("var-1", 20)).thenReturn(0);
        when(messageSource.getMessage(eq("error.inventory.insufficient.stock"), any(), any()))
                .thenReturn("Insufficient stock");

        assertThatThrownBy(() -> inventoryService.reserveInventory(request))
                .isInstanceOf(InsufficientStockException.class);
    }

    @Test
    void reserveInventoryThrowsWhenVariationNotFound() {
        InventoryReserveRequest request = new InventoryReserveRequest();
        InventoryReserveItemRequest item = new InventoryReserveItemRequest();
        item.setProductVariationId("missing");
        item.setQuantity(1);
        request.setItems(List.of(item));

        when(productVariationRepository.findById("missing")).thenReturn(Optional.empty());
        when(messageSource.getMessage(eq("error.variation.not.found"), any(), any()))
                .thenReturn("Variation not found");

        assertThatThrownBy(() -> inventoryService.reserveInventory(request))
                .isInstanceOf(ResourceNotFoundException.class);

        verify(productVariationRepository, never()).decrementQuantity(any(), eq(1));
    }
}
