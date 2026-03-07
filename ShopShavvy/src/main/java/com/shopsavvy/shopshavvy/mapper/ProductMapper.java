package com.shopsavvy.shopshavvy.mapper;

import com.shopsavvy.shopshavvy.dto.category.CategoryDTO;
import com.shopsavvy.shopshavvy.dto.product.ProductDTO;
import com.shopsavvy.shopshavvy.dto.product.ProductVariationResponseDTO;
import com.shopsavvy.shopshavvy.dto.seller.SellerResponseDTO;
import com.shopsavvy.shopshavvy.model.category.Category;
import com.shopsavvy.shopshavvy.model.product.Product;
import com.shopsavvy.shopshavvy.model.product.ProductVariation;
import com.shopsavvy.shopshavvy.model.user.Seller;
import com.shopsavvy.shopshavvy.model.user.User;
import com.shopsavvy.shopshavvy.service.FileStorageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.Collections;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
@Slf4j
public class ProductMapper {
    private final FileStorageService fileStorageService;

    public enum ImageMode {
        NONE,              // Seller: No variations and no seller details
        PRIMARY_ONLY,      // Admin: Variations with primary images only
        WITH_SECONDARY     // Customer: Variations with primary + secondary images
    }

    public ProductDTO toDTO(Product product, ImageMode imageMode) {
        var builder =  ProductDTO.builder()
                .productId(product.getId())
                .productName(product.getName())
                .brand(product.getBrand())
                .description(product.getDescription())
                .active(product.isActive())
                .cancellable(product.isCancellable())
                .returnable(product.isReturnable())
                .categoryDetails(maptoCategoryDTO(product.getCategory()))
                .productVariations(mapVariations(product, imageMode));

        if (imageMode != ImageMode.NONE) {
            builder.seller(toSellerDTO(product.getSeller()));
        }
        return builder.build();
    }

    private Set<ProductVariationResponseDTO> mapVariations(Product product, ImageMode imageMode) {
        if (imageMode == ImageMode.NONE) {
            return Collections.emptySet();
        }

        return product.getProductVariations().stream()
                .filter(ProductVariation::isActive)
                .map(v -> mapVariation(v, product.getId(), imageMode))
                .collect(Collectors.toSet());
    }

    private ProductVariationResponseDTO mapVariation(ProductVariation variation, String productId, ImageMode imageMode) {
        var builder = ProductVariationResponseDTO.builder()
                .productVariationId(variation.getId())
                .price(variation.getPrice())
                .quantity(variation.getQuantity())
                .metadata(variation.getMetadata());

        if (imageMode != ImageMode.NONE && variation.getPrimaryImage() != null) {
            builder.primaryImage(fileStorageService.getProductVariationImageUrl(
                    productId, variation.getId(), variation.getPrimaryImage()));

            if (imageMode == ImageMode.WITH_SECONDARY) {
                try {
                    builder.secondaryImages(fileStorageService.getProductVariationSecondaryImageUrls(
                            productId, variation.getId(), variation.getPrimaryImage()));
                } catch (IOException e) {
                    log.warn("Failed to load secondary images for variation {}", variation.getId(), e);
                    builder.secondaryImages(Collections.emptyList());
                }
            }
        }
        return builder.build();
    }

    private SellerResponseDTO toSellerDTO(User seller) {
        Seller s = (Seller) seller;
        return new SellerResponseDTO(
                s.getId(),
                buildFullName(s),
                s.getEmail(),
                s.getIsActive(),
                s.getCompanyName(),
                s.getAddresses(),
                s.getCompanyContact()
        );
    }

    private String buildFullName(Seller seller) {
        return seller.getFirstName() + " " +
                Optional.ofNullable(seller.getMiddleName()).map(m -> m + " ").orElse("") +
                seller.getLastName();
    }

    private CategoryDTO maptoCategoryDTO(Category category) {
        if (category == null) return null;
        return CategoryDTO.builder()
                .id(category.getCategoryId())
                .name(category.getName())
                .build();
    }
}
