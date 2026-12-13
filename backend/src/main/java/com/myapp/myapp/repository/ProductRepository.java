package com.myapp.myapp.repository;

import java.util.Optional;

import com.myapp.myapp.model.Product;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface ProductRepository extends JpaRepository<Product, Long>, JpaSpecificationExecutor<Product> {

    @Override
    @EntityGraph(attributePaths = {"category"})
    Page<Product> findAll(Specification<Product> spec, Pageable pageable);

    Optional<Product> findBySlugIgnoreCase(String slug);

    boolean existsBySlugIgnoreCase(String slug);

    boolean existsBySlugIgnoreCaseAndIdNot(String slug, Long id);

    long countByCategoryIdAndActiveTrue(Long categoryId);

    @Modifying(flushAutomatically = true, clearAutomatically = false)
    @Query("""
            UPDATE Product p
            SET p.stockQuantity = p.stockQuantity - :quantity,
                p.updatedAt = CURRENT_TIMESTAMP
            WHERE p.id = :productId
              AND p.active = true
              AND p.productType = com.myapp.myapp.model.ProductType.DIRECT
              AND p.stockQuantity >= :quantity
            """)
    int deductStockIfAvailable(@Param("productId") Long productId, @Param("quantity") int quantity);

    @Modifying(flushAutomatically = true, clearAutomatically = false)
    @Query("""
            UPDATE Product p
            SET p.stockQuantity = p.stockQuantity + :quantity,
                p.updatedAt = CURRENT_TIMESTAMP
            WHERE p.id = :productId
            """)
    int restoreStock(@Param("productId") Long productId, @Param("quantity") int quantity);
}
