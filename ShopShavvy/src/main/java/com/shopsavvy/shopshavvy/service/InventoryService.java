package com.shopsavvy.shopshavvy.service;

import com.shopsavvy.shopshavvy.dto.inventory.InventoryReserveItemRequest;
import com.shopsavvy.shopshavvy.dto.inventory.InventoryReserveItemResponse;
import com.shopsavvy.shopshavvy.dto.inventory.InventoryReserveRequest;
import com.shopsavvy.shopshavvy.dto.inventory.InventoryReserveResponse;
import com.shopsavvy.shopshavvy.exception.InsufficientStockException;
import com.shopsavvy.shopshavvy.exception.ResourceNotFoundException;
import com.shopsavvy.shopshavvy.model.product.ProductVariation;
import com.shopsavvy.shopshavvy.repository.ProductVariationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class InventoryService {

    private final ProductVariationRepository productVariationRepository;
    private final MessageSource messageSource;

    @Transactional
    public InventoryReserveResponse reserveInventory(InventoryReserveRequest request) {
        List<InventoryReserveItemResponse> reservedItems = new ArrayList<>();

        for (InventoryReserveItemRequest item : request.getItems()) {
            ProductVariation variation = productVariationRepository.findById(item.getProductVariationId())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            messageSource.getMessage("error.variation.not.found", null, LocaleContextHolder.getLocale())
                    ));

            int updatedRows = productVariationRepository.decrementQuantity(
                    item.getProductVariationId(),
                    item.getQuantity()
            );

            if (updatedRows == 0) {
                throw new InsufficientStockException(
                        messageSource.getMessage(
                                "error.inventory.insufficient.stock",
                                new Object[]{item.getProductVariationId()},
                                LocaleContextHolder.getLocale()
                        )
                );
            }

            productVariationRepository.flush();
            ProductVariation refreshed = productVariationRepository.findById(variation.getId())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            messageSource.getMessage("error.variation.not.found", null, LocaleContextHolder.getLocale())
                    ));

            reservedItems.add(new InventoryReserveItemResponse(
                    refreshed.getId(),
                    item.getQuantity(),
                    refreshed.getQuantity()
            ));
        }

        return new InventoryReserveResponse(reservedItems);
    }
}
