package com.shopsavvy.shopshavvy.validator;

import com.shopsavvy.shopshavvy.exception.ResourceNotFoundException;
import com.shopsavvy.shopshavvy.model.category.Category;
import com.shopsavvy.shopshavvy.model.product.Product;
import com.shopsavvy.shopshavvy.model.user.User;
import com.shopsavvy.shopshavvy.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.apache.coyote.BadRequestException;
import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Locale;

@Component
@RequiredArgsConstructor
public class ProductValidator {
    private final MessageSource messageSource;
    private final ProductRepository productRepository;
    private Locale getCurrentLocale() {
        return LocaleContextHolder.getLocale();
    }

    public Product validateProductExists(String productId) throws ResourceNotFoundException {
        return productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        messageSource.getMessage("error.product.not.found", null, getCurrentLocale())));

    }

    public void validateProductOwnership(Product product, String userEmail) throws BadRequestException {
        if (!product.getSeller().getEmail().equals(userEmail)) {
            throw new BadRequestException(
                    messageSource.getMessage("error.product.not.authorized", null, getCurrentLocale()));
        }
    }

    public void validateProductActive(Product product) throws BadRequestException {
        if (!product.isActive()) {
            throw new BadRequestException(
                    messageSource.getMessage("error.product.deactive", null, getCurrentLocale()));
        }
    }

    public void validateNotDeleted(Product product) throws BadRequestException {
        if (product.isDeleted()) {
            throw new BadRequestException(
                    messageSource.getMessage("error.product.deleted", null, getCurrentLocale()));
        }
    }

    public void validateUniqueProduct(String name, String brand, Category category, User seller, String excludeId)
            throws BadRequestException {
        boolean exists = productRepository.existsByNameAndBrandAndCategoryAndSellerAndIdNot(
                name.trim(), brand, category, seller, excludeId);
        if (exists) {
            throw new BadRequestException(
                    messageSource.getMessage("error.product.name.exists", null, getCurrentLocale()));
        }
    }

    public void validateHasVariations(Product product) throws BadRequestException {
        if (product.getProductVariations().isEmpty()) {
            throw new BadRequestException(
                    messageSource.getMessage("error.product.doesnt.have.variations", null, getCurrentLocale()));
        }
    }

    public void validateLeafCategory(Category category) throws BadRequestException {
        if (category.getSubCategories() != null && !category.getSubCategories().isEmpty()) {
            throw new BadRequestException(
                    messageSource.getMessage("error.category.not.leaf.node", null, getCurrentLocale()));
        }
    }

    public void validateProductDoesNotExist(String name, Category category, String brand, User seller)
            throws BadRequestException {
        List<Product> existingProducts = productRepository.findByNameAndCategoryAndBrandAndSeller(
                name.trim(), category, brand, seller);
        if (!existingProducts.isEmpty()) {
            throw new BadRequestException(
                    messageSource.getMessage("error.product.already.exists", null, getCurrentLocale()));
        }
    }
}

