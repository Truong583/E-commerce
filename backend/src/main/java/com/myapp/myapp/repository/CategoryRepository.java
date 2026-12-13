package com.myapp.myapp.repository;

import java.util.List;
import java.util.Optional;

import com.myapp.myapp.dto.CategoryResponse;
import com.myapp.myapp.model.Category;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

@Repository
public interface CategoryRepository extends JpaRepository<Category, Long> {
    Optional<Category> findBySlugIgnoreCase(String slug);

    Optional<Category> findByNameIgnoreCase(String name);

    @Query("""
            SELECT new com.myapp.myapp.dto.CategoryResponse(
                c.id,
                c.name,
                c.slug,
                c.description,
                COUNT(p.id)
            )
            FROM Category c
            LEFT JOIN Product p ON p.category = c AND p.active = true
            GROUP BY c.id, c.name, c.slug, c.description
            ORDER BY c.id ASC
            """)
    List<CategoryResponse> findAllWithActiveProductCount();
}

