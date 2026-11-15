package com.myapp.myapp.service;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import com.myapp.myapp.dto.ProductRequest;
import com.myapp.myapp.dto.ProductResponse;
import com.myapp.myapp.model.Product;
import com.myapp.myapp.repository.ProductRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ProductService {
    private final ProductRepository productRepository;

    public Page<ProductResponse> getProducts(String keyword, String category, int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        if (isBlank(keyword) && isBlank(category)) {
            return productRepository.findAll(pageable).map(this::toResponse);
        }
        if (isBlank(category)) {
            return productRepository.findByNameContainingIgnoreCase(keyword, pageable).map(this::toResponse);
        }
        if (isBlank(keyword)) {
            return productRepository.findByCategoryIgnoreCase(category, pageable).map(this::toResponse);
        }
        return productRepository
                .findByNameContainingIgnoreCaseAndCategoryIgnoreCase(keyword, category, pageable)
                .map(this::toResponse);
    }

    public List<ProductResponse> getAllProducts() {
        return productRepository.findAll().stream().map(this::toResponse).toList();
    }

    public ProductResponse getProduct(Long id) {
        return productRepository.findById(id).map(this::toResponse).orElse(null);
    }

    public ProductResponse addProduct(ProductRequest request) {
        Product product = new Product();
        copyFromRequest(product, request);
        return toResponse(productRepository.save(product));
    }

    public ProductResponse updateProduct(Long id, ProductRequest request) {
        Product product = productRepository.findById(id).orElse(null);
        if (product == null) {
            return null;
        }
        copyFromRequest(product, request);
        return toResponse(productRepository.save(product));
    }

    public boolean deleteProduct(Long id) {
        if (!productRepository.existsById(id)) {
            return false;
        }
        productRepository.deleteById(id);
        return true;
    }

    private boolean isBlank(String s) {
        return s == null || s.isBlank();
    }

    private void copyFromRequest(Product product, ProductRequest request) {
        product.setName(request.getName());
        product.setDescription(request.getDescription());
        product.setPrice(request.getPrice());
        product.setStockQuantity(request.getStockQuantity());
        product.setCategory(request.getCategory());
        product.setImageUrl(request.getImageUrl());
    }

    private ProductResponse toResponse(Product product) {
        ProductResponse response = new ProductResponse();
        response.setId(product.getId());
        response.setName(product.getName());
        response.setDescription(product.getDescription());
        response.setPrice(product.getPrice());
        response.setStockQuantity(product.getStockQuantity());
        response.setCategory(product.getCategory());
        response.setImageUrl(product.getImageUrl());
        response.setActive(product.getActive());
        response.setCreateAt(product.getCreateAt());
        response.setUpdatedAt(product.getUpdatedAt());
        return response;
    }
}
