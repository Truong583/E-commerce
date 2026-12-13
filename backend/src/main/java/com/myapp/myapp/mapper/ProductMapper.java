package com.myapp.myapp.mapper;

import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

import com.myapp.myapp.dto.ProductRequest;
import com.myapp.myapp.dto.ProductResponse;
import com.myapp.myapp.model.Category;
import com.myapp.myapp.model.Product;
import com.myapp.myapp.model.ProductType;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Component
public class ProductMapper {

    public void copyFromRequest(Product product, ProductRequest request, Category category) {
        product.setCategory(category);
        product.setProductType(request.getProductType());
        product.setName(request.getName().trim());
        product.setSlug(request.getSlug().trim().toLowerCase());
        product.setBrand(request.getBrand().trim());
        product.setDescription(request.getDescription().trim());
        product.setPrice(request.getPrice().setScale(2, RoundingMode.HALF_UP));

        String trimmedImageUrl = request.getImageUrl().trim();
        product.setImageUrl(trimmedImageUrl);

        List<String> images = new ArrayList<>();
        if (request.getImages() != null && !request.getImages().isEmpty()) {
            for (String img : request.getImages()) {
                if (StringUtils.hasText(img)) {
                    images.add(img.trim());
                }
            }
        }
        if (images.isEmpty()) {
            images.add(trimmedImageUrl);
        }
        product.setImages(images);

        product.setFeatured(Boolean.TRUE.equals(request.getIsFeatured()));
        product.setHighlightTag(StringUtils.hasText(request.getHighlightTag()) ? request.getHighlightTag().trim() : null);
        product.setActive(request.getActive() == null || request.getActive());

        if (request.getProductType() == ProductType.AFFILIATE) {
            product.setStockQuantity(0);
            product.setMerchant(request.getMerchant().trim());
            product.setAffiliateUrl(request.getAffiliateUrl().trim());
        } else {
            product.setStockQuantity(request.getStockQuantity());
            product.setMerchant(null);
            product.setAffiliateUrl(null);
        }
    }

    public ProductResponse toResponse(Product product) {
        ProductResponse response = new ProductResponse();
        response.setId(product.getId());
        response.setCategoryId(product.getCategory() != null ? product.getCategory().getId() : null);
        response.setCategoryName(product.getCategory() != null ? product.getCategory().getName() : null);
        response.setProductType(product.getProductType());
        response.setName(product.getName());
        response.setSlug(product.getSlug());
        response.setBrand(product.getBrand());
        response.setDescription(product.getDescription());
        response.setPrice(product.getPrice());
        response.setStockQuantity(product.getStockQuantity());
        response.setImageUrl(product.getImageUrl());
        response.setImages(product.getImages());
        response.setRating(product.getRating());
        response.setNumReviews(product.getNumReviews());
        response.setFeatured(product.isFeatured());
        response.setMerchant(product.getMerchant());
        response.setAffiliateUrl(product.getAffiliateUrl());
        response.setHighlightTag(product.getHighlightTag());
        response.setActive(product.isActive());
        return response;
    }
}
