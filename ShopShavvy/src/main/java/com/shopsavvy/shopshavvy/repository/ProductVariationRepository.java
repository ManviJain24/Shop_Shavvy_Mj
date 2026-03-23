package com.shopsavvy.shopshavvy.repository;

import com.shopsavvy.shopshavvy.dto.SearchFilters;
import com.shopsavvy.shopshavvy.model.product.Product;
import com.shopsavvy.shopshavvy.model.product.ProductVariation;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Repository
public interface ProductVariationRepository extends JpaRepository<ProductVariation, String> {

    Page<ProductVariation> findAll(Specification<ProductVariation> specification, Pageable pageable);
}
