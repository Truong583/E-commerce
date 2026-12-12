package com.myapp.myapp.mapper;

import org.springframework.stereotype.Component;

import com.myapp.myapp.dto.ProductRequest;
import com.myapp.myapp.dto.ProductResponse;
import com.myapp.myapp.model.Product;

@Component
public class ProductMapper {

    public void copyFromRequest(Product product, ProductRequest request) {
        product.setName(request.getName());
        product.setDescription(request.getDescription());
        product.setPrice(request.getPrice());
        product.setStockQuantity(request.getStockQuantity());
        product.setCategory(request.getCategory());
        product.setImageUrl(request.getImageUrl());
    }

    public ProductResponse toResponse(Product product) {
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

