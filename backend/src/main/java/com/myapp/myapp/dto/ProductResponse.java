package com.myapp.myapp.dto;

import java.math.BigDecimal;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.myapp.myapp.model.ProductType;
import lombok.Data;

@Data
public class ProductResponse {
    private Long id;
    private Long categoryId;
    private String categoryName;
    private ProductType productType;
    private String name;
    private String slug;
    private String brand;
    private String description;
    private BigDecimal price;
    private Integer stockQuantity;
    private String imageUrl;
    private List<String> images;
    private BigDecimal rating;
    private Integer numReviews;
    @JsonProperty("isFeatured")
    private boolean isFeatured;
    private String merchant;
    private String affiliateUrl;
    private String highlightTag;
    private boolean active;
}
