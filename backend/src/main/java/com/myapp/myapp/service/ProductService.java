package com.myapp.myapp.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import com.myapp.myapp.dto.ProductRequest;
import com.myapp.myapp.dto.ProductResponse;
import com.myapp.myapp.exception.ResourceNotFoundException;
import com.myapp.myapp.mapper.ProductMapper;
import com.myapp.myapp.model.Product;
import com.myapp.myapp.repository.ProductRepository;

import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ProductService {

    private final ProductRepository productRepository;
    private final ProductMapper productMapper;

    @Transactional(readOnly = true)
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

    @Transactional(readOnly = true)
    public ProductResponse getProduct(Long id) {
        Product product = findProductOrThrow(id);
        return productMapper.toResponse(product);
    }

    @Transactional
    public ProductResponse addProduct(ProductRequest request) {
        Product product = new Product();
        productMapper.copyFromRequest(product, request);
        return productMapper.toResponse(productRepository.save(product));
    }

    @Transactional
    public ProductResponse updateProduct(Long id, ProductRequest request) {
        Product product = findProductOrThrow(id);
        productMapper.copyFromRequest(product, request);
        return productMapper.toResponse(productRepository.save(product));
    }

    @Transactional
    public void deleteProduct(Long id) {
        Product product = findProductOrThrow(id);
        productRepository.delete(product);
    }

    private Product findProductOrThrow(Long id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Sản phẩm không tồn tại"));
    }
}
