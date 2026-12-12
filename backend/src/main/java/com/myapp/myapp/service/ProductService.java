package com.myapp.myapp.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import com.myapp.myapp.dto.ProductRequest;
import com.myapp.myapp.dto.ProductResponse;
import com.myapp.myapp.mapper.ProductMapper;
import com.myapp.myapp.model.Product;
import com.myapp.myapp.repository.ProductRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ProductService {

    private final ProductRepository productRepository;
    private final ProductMapper productMapper;

    public Page<ProductResponse> getProducts(String keyword, String category, int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        boolean hasKeyword = StringUtils.hasText(keyword);
        boolean hasCategory = StringUtils.hasText(category);

        if (!hasKeyword && !hasCategory) {
            return productRepository.findAll(pageable).map(productMapper::toResponse);
        }
        if (!hasCategory) {
            return productRepository.findByNameContainingIgnoreCase(keyword, pageable)
                    .map(productMapper::toResponse);
        }
        if (!hasKeyword) {
            return productRepository.findByCategoryIgnoreCase(category, pageable)
                    .map(productMapper::toResponse);
        }
        return productRepository
                .findByNameContainingIgnoreCaseAndCategoryIgnoreCase(keyword, category, pageable)
                .map(productMapper::toResponse);
    }

    public ProductResponse getProduct(Long id) {
        return productRepository.findById(id)
                .map(productMapper::toResponse)
                .orElse(null);
    }

    public ProductResponse addProduct(ProductRequest request) {
        Product product = new Product();
        productMapper.copyFromRequest(product, request);
        return productMapper.toResponse(productRepository.save(product));
    }

    public ProductResponse updateProduct(Long id, ProductRequest request) {
        Product product = productRepository.findById(id).orElse(null);
        if (product == null) {
            return null;
        }
        productMapper.copyFromRequest(product, request);
        return productMapper.toResponse(productRepository.save(product));
    }

    public boolean deleteProduct(Long id) {
        if (!productRepository.existsById(id)) {
            return false;
        }
        productRepository.deleteById(id);
        return true;
    }
}
