package com.shopsavvy.shopshavvy.service;

import com.shopsavvy.shopshavvy.configuration.UserDetailsImpl;
import com.shopsavvy.shopshavvy.dto.SearchFilters;
import com.shopsavvy.shopshavvy.dto.product.*;
import com.shopsavvy.shopshavvy.exception.ResourceNotFoundException;
import com.shopsavvy.shopshavvy.exception.UserNotFoundException;
import com.shopsavvy.shopshavvy.mapper.ProductMapper;
import com.shopsavvy.shopshavvy.model.category.Category;
import com.shopsavvy.shopshavvy.model.product.Product;
import com.shopsavvy.shopshavvy.model.product.ProductVariation;
import com.shopsavvy.shopshavvy.model.user.Seller;
import com.shopsavvy.shopshavvy.repository.*;
import com.shopsavvy.shopshavvy.specification.ProductSpecification;
import com.shopsavvy.shopshavvy.utilities.InputSanitizer;
import com.shopsavvy.shopshavvy.validator.ProductValidator;
import jakarta.mail.SendFailedException;
import org.springframework.transaction.annotation.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.coyote.BadRequestException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
@RequiredArgsConstructor
@Transactional
@Slf4j
public class ProductService {

    private final MessageSource messageSource;
    private final ProductRepository productRepository;
    private final EmailService emailService;
    private final SellerRepository sellerRepository;
    private final CategoryRepository categoryRepository;
    private final ProductValidator productValidator;
    private final ProductMapper productMapper;
    private final InputSanitizer inputSanitizer;
    private final ProductVariationRepository productVariationRepository;

    private Locale getCurrentLocale() {
        return LocaleContextHolder.getLocale();
    }

    @Value("${admin.email}")
    private String adminEmail;

    //admin
    @Transactional(readOnly = true)
    public ProductDTO viewProduct(String productId) throws BadRequestException, ResourceNotFoundException{
        log.info("Admin viewing product: {}", productId);
        Product product = productValidator.validateProductExists(productId);
        productValidator.validateProductActive(product);
        return productMapper.toDTO(product, ProductMapper.ImageMode.PRIMARY_ONLY);
    }

    @Transactional
    public String toggleProductStatus(String productId) throws BadRequestException, SendFailedException, ResourceNotFoundException {
        log.info("Toggling product status: {}", productId);

        Product product = productValidator.validateProductExists(productId);
        productValidator.validateNotDeleted(product);

        boolean currentlyActive = product.isActive();

        product.setActive(!currentlyActive);
        productRepository.save(product);
        if (currentlyActive) {
            product.getProductVariations()
                    .forEach(variation -> variation.setActive(false));
        }

        emailService.sendProductStatusUpdateEmail(
                product.getSeller().getEmail(),
                product.getName(),
                !currentlyActive,
                product.getBrand(),
                product.getDescription());

        return messageSource.getMessage(
                !currentlyActive ? "success.product.activated" : "success.product.deactivated",
                null,
                getCurrentLocale());
    }

    @Transactional(readOnly = true)
    public List<ProductDTO> viewAllProducts(String sort, String order, int max, int offset, Map<String, String> filter) {
        log.info("Admin viewing all products");
        Pageable pageable = PageRequest.of(offset / max, max,
                Sort.by(Sort.Direction.fromString(order.toUpperCase()), sort));

        Specification<Product> specification = ProductSpecification.getAllByFilterMap(filter);

        Page<Product> productsPage = productRepository.findAll(specification, pageable);

        return productsPage.getContent().stream()
                .map(product -> productMapper.toDTO(product, ProductMapper.ImageMode.PRIMARY_ONLY))
                .toList();
    }

    //customer
    @Transactional(readOnly = true)
    public ProductDTO viewProductCustomer(String productId) throws BadRequestException, ResourceNotFoundException {
        log.info("Customer viewing product: {}", productId);
        Product product = productRepository.findByIdWithVariations(productId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        messageSource.getMessage("error.product.not.found",null, getCurrentLocale())));
        productValidator.validateNotDeleted(product);
        productValidator.validateProductActive(product);
        productValidator.validateHasVariations(product);

        return productMapper.toDTO(product, ProductMapper.ImageMode.WITH_SECONDARY);
    }

    @Transactional(readOnly = true)
    public List<ProductDTO> viewAllProducts(String categoryId, String sort, String order, int max, int offset, Map<String, String> filter) throws ResourceNotFoundException {
        log.info("Customer viewing products by category: {}", categoryId);
        Category category = categoryRepository.findById(categoryId)
                .orElseThrow(() -> new ResourceNotFoundException(messageSource
                        .getMessage("error.category.not.found", null, getCurrentLocale())));

        Pageable pageable = PageRequest.of(offset / max, max,
                Sort.by(Sort.Direction.fromString(order.toUpperCase()), sort));

        List<Product> products = new ArrayList<>();

        if (category.getSubCategories() == null || category.getSubCategories().isEmpty()) {
            Specification<Product> specification = ProductSpecification.getAllByFilterWithCategory(filter, category);
            Page<Product> page = productRepository.findAll(specification, pageable);
            products.addAll(page.getContent());
        } else {
            for (Category subCategory : category.getSubCategories()) {
                Specification<Product> specification = ProductSpecification.getAllByFilterWithCategory(filter, subCategory);
                Page<Product> page = productRepository.findAll(specification, pageable);
                products.addAll(page.getContent());
            }
        }

        return products.stream()
                .map(product -> productMapper.toDTO(product, ProductMapper.ImageMode.WITH_SECONDARY))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ProductDTO> viewSimilarProducts(String productId, String sort, String order, int max, int offset, Map<String, String> filter) throws ResourceNotFoundException, BadRequestException {
        log.info("Viewing similar products to: {}", productId);
        Product product = productValidator.validateProductExists(productId);

        Pageable pageable = PageRequest.of(offset / max, max,
                Sort.by(Sort.Direction.fromString(order.toUpperCase()), sort));

        Specification<Product> specification = ProductSpecification.getAllByFilterWithCategory(filter, product.getCategory());

        Page<Product> page = productRepository.findAll(specification, pageable);

        return page.getContent().stream()
                .filter(Product::isActive)
                .filter(prod -> !prod.getId().equals(productId))
                .map(p -> productMapper.toDTO(p, ProductMapper.ImageMode.WITH_SECONDARY))
                .toList();

    }

    //seller
    @Transactional
    public String addProduct(UserDetailsImpl userDetailsImpl, ProductDTO dto) throws BadRequestException, ResourceNotFoundException, SendFailedException {
        log.info("Seller adding new product: {}", dto.getProductName());
        Seller seller = sellerRepository.findByEmail(userDetailsImpl.getUsername())
                .orElseThrow(() -> new UserNotFoundException(messageSource
                        .getMessage("error.seller.not.found.token", null, getCurrentLocale())));
        Category category = categoryRepository.findById(dto.getCategoryId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        messageSource.getMessage("error.category.not.found", null, getCurrentLocale())));
        productValidator.validateLeafCategory(category);
        productValidator.validateProductDoesNotExist(
                dto.getProductName().trim(),
                category,
                dto.getBrand(),
                seller
        );

        Product product = Product.builder()
                .seller(seller)
                .name(inputSanitizer.sanitizeName(dto.getProductName()))
                .description(inputSanitizer.sanitizeDescription(dto.getDescription()))
                .category(category)
                .isCancellable(dto.isCancellable())
                .isReturnable(dto.isReturnable())
                .brand(dto.getBrand())
                .isActive(false)
                .isDeleted(false)
                .build();

        productRepository.save(product);

        Set<Product> existingProductsOfSeller = seller.getProducts();
        existingProductsOfSeller.add(product);
        seller.setProducts(existingProductsOfSeller);
        sellerRepository.save(seller);

        emailService.sendAddProductEmail(
                adminEmail,
                product.getName(),
                product.isActive(),
                product.getBrand(),
                product.getDescription());
        return messageSource.getMessage("success.product.added", null, getCurrentLocale());
    }

    @Transactional(readOnly = true)
    public ProductDTO viewProduct(UserDetailsImpl userDetailsImpl, String productId) throws BadRequestException, ResourceNotFoundException {
        log.info("Seller viewing product: {}", productId);
        Product product = getProductAndValidateWithSeller(userDetailsImpl, productId);
        return productMapper.toDTO(product, ProductMapper.ImageMode.NONE);
    }

    @Transactional(readOnly = true)
    public List<ProductDTO> viewAllProducts(UserDetailsImpl userDetails, String sort, String order, int max, int offset, Map<String, String> filter ){
        log.info("Seller viewing all products");
        Seller seller = sellerRepository.findByEmail(userDetails.getUsername())
                .orElseThrow(() -> new UserNotFoundException(messageSource
                        .getMessage("user.not.found", null, getCurrentLocale())));

        Pageable pageable = PageRequest.of(offset / max, max,
                Sort.by(Sort.Direction.fromString(order.toUpperCase()), sort));

        Specification<Product> specification = ProductSpecification.getAllByFilterWithSeller(filter, seller);
        Page<Product> productsPage = productRepository.findAll(specification, pageable);

        return productsPage.getContent()
                .stream()
                .map(product -> productMapper.toDTO(product, ProductMapper.ImageMode.NONE))
                .toList();
    }

    @Transactional
    public String deleteProduct(UserDetailsImpl userDetails, String productId) throws BadRequestException {
        log.info("Seller deleting product: {}", productId);
        Product product = getProductAndValidateWithSeller(userDetails, productId);
        product.getProductVariations()
                        .forEach(productVariation -> productVariation.setIsDeleted(true));
        product.setDeleted(true);
        productRepository.save(product);
        return messageSource.getMessage("success.product.deleted", null, getCurrentLocale());
    }

    @Transactional
    public String updateProduct(UserDetailsImpl userDetails, String productId, ProductUpdateDTO updateDTO) throws BadRequestException {
        log.info("Seller updating product: {}", productId);
        Product product = getProductAndValidateWithSeller(userDetails, productId);
        if (updateDTO.getName() != null && !updateDTO.getName().trim().equals(product.getName())) {
            productValidator.validateUniqueProduct(updateDTO.getName().trim(),
                    product.getBrand(),
                    product.getCategory(),
                    product.getSeller(),
                    productId);
            product.setName(inputSanitizer.sanitizeName(updateDTO.getName()));
        }

        if (updateDTO.getDescription() != null) {
            product.setDescription(inputSanitizer.sanitizeDescription(updateDTO.getDescription()));
        }
        if (updateDTO.getCancellable() != null) {
            product.setCancellable(updateDTO.getCancellable());
        }
        if (updateDTO.getReturnable() != null) {
            product.setReturnable(updateDTO.getReturnable());
        }

        productRepository.save(product);
        return messageSource.getMessage("success.product.updated", null, getCurrentLocale());
    }

    private Product getProductAndValidateWithSeller(UserDetailsImpl userDetails, String productId) throws BadRequestException, ResourceNotFoundException {
        Product product = productValidator.validateProductExists(productId);
        productValidator.validateProductOwnership(product, userDetails.getUsername());
        return product;
    }

    @Transactional(readOnly = true)
    public List<ProductVariation> searchByFilters(SearchFilters filters) {

        return productVariationRepository.findAll().stream()
                .filter(ProductVariation::isActive)
                .filter(p -> !p.getIsDeleted())
                .filter(p -> p.getProduct().isActive())
                .toList();
    }
}