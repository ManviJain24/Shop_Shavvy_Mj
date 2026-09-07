package com.shopsavvy.shopshavvy.repository;

import com.shopsavvy.shopshavvy.dto.SearchFilters;
import com.shopsavvy.shopshavvy.model.product.Product;
import com.shopsavvy.shopshavvy.model.product.ProductVariation;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface ProductVariationRepository extends JpaRepository<ProductVariation, String> {

    Page<ProductVariation> findAll(Specification<ProductVariation> specification, Pageable pageable);

    @Modifying
    @Query("""
            UPDATE ProductVariation pv
            SET pv.quantity = pv.quantity - :quantity
            WHERE pv.id = :variationId
              AND pv.quantity >= :quantity
              AND pv.isActive = true
              AND pv.isDeleted = false
            """)
    int decrementQuantity(@Param("variationId") String variationId, @Param("quantity") int quantity);
}
