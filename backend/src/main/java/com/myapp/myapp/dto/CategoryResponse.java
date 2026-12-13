package com.myapp.myapp.dto;

public record CategoryResponse(
        Long id,
        String name,
        String slug,
        String description,
        long productCount
) {
    public CategoryResponse(
            Long id,
            String name,
            String slug,
            String description,
            Long productCount) {
        this(id, name, slug, description, productCount != null ? productCount : 0L);
    }
}

