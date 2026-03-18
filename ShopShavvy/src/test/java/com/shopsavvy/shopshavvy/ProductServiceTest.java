package com.shopsavvy.shopshavvy;

import com.shopsavvy.shopshavvy.exception.ResourceNotFoundException;
import com.shopsavvy.shopshavvy.model.product.Product;
import com.shopsavvy.shopshavvy.repository.ProductRepository;
import com.shopsavvy.shopshavvy.service.EmailService;
import com.shopsavvy.shopshavvy.service.ProductService;
import com.shopsavvy.shopshavvy.validator.ProductValidator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;


@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    @Mock ProductRepository productRepository;
    @Mock ProductValidator productValidator;
    @Mock
    EmailService emailService;
    @InjectMocks
    ProductService productService;

    @Test
    void toggleProductStatus_activatesInactiveProduct() throws Exception {
        Product product = new Product();
        product.setActive(false);
        product.setProductVariations(new java.util.HashSet<>());

        when(productValidator.validateProductExists("p1")).thenReturn(product);
        doNothing().when(productValidator).validateNotDeleted(product);
        when(productRepository.save(product)).thenReturn(product);

        productService.toggleProductStatus("p1");

        assertTrue(product.isActive(), "Product should now be active");
    }

    @Test
    void validateProductExists_throwsWhenNotFound() {
        when(productRepository.findById("bad-id")).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> productValidator.validateProductExists("bad-id"));
    }
}