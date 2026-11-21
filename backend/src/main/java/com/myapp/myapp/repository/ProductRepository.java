package com.myapp.myapp.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.myapp.myapp.model.Product;

@Repository
public interface ProductRepository extends JpaRepository<Product, Long> {

    // Tìm sản phẩm có tên chứa keyword, không phân biệt hoa/thường
    // JPA tự sinh SQL: WHERE LOWER(name) LIKE LOWER('%keyword%')
    Page<Product> findByNameContainingIgnoreCase(String keyword, Pageable pageable);

    // Tìm theo danh mục, có phân trang
    Page<Product> findByCategoryIgnoreCase(String category, Pageable pageable);

    // Tìm theo tên VÀ danh mục cùng lúc
    Page<Product> findByNameContainingIgnoreCaseAndCategoryIgnoreCase(
            String keyword, String category, Pageable pageable);
}
