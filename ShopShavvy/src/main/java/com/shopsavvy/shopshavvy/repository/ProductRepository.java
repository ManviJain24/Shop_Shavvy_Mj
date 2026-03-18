package com.shopsavvy.shopshavvy.repository;

import com.shopsavvy.shopshavvy.model.category.Category;
import com.shopsavvy.shopshavvy.model.product.Product;
import com.shopsavvy.shopshavvy.model.user.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface ProductRepository extends JpaRepository<Product, String>, JpaSpecificationExecutor<Product> {

    boolean existsByCategory(Category category);

    List<Product> findByCategoryIn(Collection<Category> categories);

    List<Product> findByNameAndCategoryAndBrandAndSeller(String name, Category category, String brand, User seller);

    boolean existsByNameAndBrandAndCategoryAndSellerAndIdNot(
            String name,
            String brand,
            Category category,
            User seller,
            String productId
    );

    @Query("SELECT DISTINCT p FROM Product p " +
            "LEFT JOIN FETCH p.productVariations " +
            "WHERE p.id = :id")
    Optional<Product> findByIdWithVariations(@Param("id") String id);

}
