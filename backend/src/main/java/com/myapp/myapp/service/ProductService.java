package com.myapp.myapp.service;

import java.math.BigDecimal;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import com.myapp.myapp.dto.PageResponse;
import com.myapp.myapp.dto.ProductRequest;
import com.myapp.myapp.dto.ProductResponse;
import com.myapp.myapp.exception.BadRequestException;
import com.myapp.myapp.exception.ConflictException;
import com.myapp.myapp.exception.ResourceNotFoundException;
import com.myapp.myapp.mapper.ProductMapper;
import com.myapp.myapp.model.Category;
import com.myapp.myapp.model.Product;
import com.myapp.myapp.model.ProductType;
import com.myapp.myapp.repository.CategoryRepository;
import com.myapp.myapp.repository.OrderItemRepository;
import com.myapp.myapp.repository.ProductRepository;
import com.myapp.myapp.security.AuthenticatedUser;
import com.myapp.myapp.util.PaginationUtils;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class ProductService {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final OrderItemRepository orderItemRepository;
    private final ProductMapper productMapper;
    private final AuditLogService auditLogService;

    @Transactional(readOnly = true)
    public PageResponse<ProductResponse> getProducts(
            String keyword,
            String categorySlug,
            ProductType productType,
            BigDecimal minPrice,
            BigDecimal maxPrice,
            Boolean featured,
            String sortKey,
            int page,
            int size) {
        return getProducts(keyword, categorySlug, productType, minPrice, maxPrice, null, featured, sortKey, page, size);
    }

    @Transactional(readOnly = true)
    public PageResponse<ProductResponse> getProducts(
            String keyword,
            String categorySlug,
            ProductType productType,
            BigDecimal minPrice,
            BigDecimal maxPrice,
            BigDecimal minRating,
            Boolean featured,
            String sortKey,
            int page,
            int size) {
        if (minPrice != null && maxPrice != null && minPrice.compareTo(maxPrice) > 0) {
            throw new BadRequestException("minPrice không được lớn hơn maxPrice");
        }

        Pageable pageable = PaginationUtils.createPageable(page, size, resolveSort(sortKey));

        Specification<Product> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.isTrue(root.get("active")));

            if (StringUtils.hasText(keyword)) {
                String pattern = "%" + keyword.trim().toLowerCase(Locale.ROOT) + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("name")), pattern),
                        cb.like(cb.lower(root.get("slug")), pattern),
                        cb.like(cb.lower(root.get("brand")), pattern),
                        cb.like(cb.lower(root.get("description")), pattern)));
            }
            if (StringUtils.hasText(categorySlug)) {
                String normalizedCategory = categorySlug.trim().toLowerCase(Locale.ROOT);
                predicates.add(cb.or(
                        cb.equal(cb.lower(root.get("category").get("slug")), normalizedCategory),
                        cb.equal(cb.lower(root.get("category").get("name")), normalizedCategory)));
            }
            if (productType != null) {
                predicates.add(cb.equal(root.get("productType"), productType));
            }
            if (minPrice != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("price"), minPrice));
            }
            if (maxPrice != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("price"), maxPrice));
            }
            if (minRating != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("rating"), minRating));
            }
            if (featured != null) {
                predicates.add(cb.equal(root.get("featured"), featured));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };

        Page<ProductResponse> mapped = productRepository.findAll(spec, pageable).map(productMapper::toResponse);
        return PageResponse.from(mapped);
    }

    @Transactional(readOnly = true)
    public ProductResponse getProductById(Long id) {
        return productMapper.toResponse(findProductOrThrow(id));
    }

    @Transactional(readOnly = true)
    public ProductResponse getProductBySlug(String slug) {
        Product product = productRepository.findBySlugIgnoreCase(slug.trim())
                .filter(Product::isActive)
                .orElseThrow(() -> new ResourceNotFoundException("Sản phẩm không tồn tại"));
        return productMapper.toResponse(product);
    }

    @CacheEvict(value = "categories", allEntries = true)
    @Transactional
    public ProductResponse createProduct(AuthenticatedUser admin, ProductRequest request) {
        validateProductBusinessRules(request);
        String normalizedSlug = request.getSlug().trim().toLowerCase(Locale.ROOT);
        if (productRepository.existsBySlugIgnoreCase(normalizedSlug)) {
            throw new ConflictException("Slug sản phẩm đã tồn tại");
        }

        Category category = findCategoryOrThrow(request.getCategoryId());
        Product product = new Product();
        productMapper.copyFromRequest(product, request, category);
        Product saved = productRepository.save(product);

        auditLogService.record(
                admin != null ? admin.getId() : null,
                "PRODUCT_CREATED",
                "PRODUCT",
                saved.getId().toString(),
                Map.of("slug", saved.getSlug(), "productType", saved.getProductType().name()));

        return productMapper.toResponse(saved);
    }

    @CacheEvict(value = "categories", allEntries = true)
    @Transactional
    public ProductResponse updateProduct(AuthenticatedUser admin, Long id, ProductRequest request) {
        validateProductBusinessRules(request);
        Product product = findProductOrThrow(id);

        String normalizedSlug = request.getSlug().trim().toLowerCase(Locale.ROOT);
        if (productRepository.existsBySlugIgnoreCaseAndIdNot(normalizedSlug, id)) {
            throw new ConflictException("Slug sản phẩm đã tồn tại");
        }

        Category category = findCategoryOrThrow(request.getCategoryId());
        productMapper.copyFromRequest(product, request, category);
        Product saved = productRepository.save(product);

        auditLogService.record(
                admin != null ? admin.getId() : null,
                "PRODUCT_UPDATED",
                "PRODUCT",
                saved.getId().toString(),
                Map.of("slug", saved.getSlug(), "stockQuantity", saved.getStockQuantity()));

        return productMapper.toResponse(saved);
    }

    @CacheEvict(value = "categories", allEntries = true)
    @Transactional
    public String deleteProduct(AuthenticatedUser admin, Long id) {
        Product product = findProductOrThrow(id);
        boolean usedInOrders = orderItemRepository.existsByProductId(id);

        String message;
        String action;
        if (usedInOrders) {
            product.setActive(false);
            productRepository.save(product);
            message = "Sản phẩm đã phát sinh đơn hàng nên được chuyển sang trạng thái ngừng kinh doanh";
            action = "PRODUCT_DEACTIVATED";
        } else {
            productRepository.delete(product);
            message = "Xóa sản phẩm thành công";
            action = "PRODUCT_DELETED";
        }

        auditLogService.record(
                admin != null ? admin.getId() : null,
                action,
                "PRODUCT",
                id.toString(),
                Map.of("slug", product.getSlug()));

        return message;
    }

    private void validateProductBusinessRules(ProductRequest request) {
        if (request.getProductType() == ProductType.AFFILIATE) {
            if (!StringUtils.hasText(request.getMerchant())) {
                throw new BadRequestException("Sản phẩm AFFILIATE bắt buộc phải có tên sàn bán (merchant)");
            }
            if (!isValidHttpUrl(request.getAffiliateUrl())) {
                throw new BadRequestException("Sản phẩm AFFILIATE bắt buộc phải có affiliateUrl hợp lệ (http/https)");
            }
        } else if (request.getProductType() == ProductType.DIRECT) {
            if (request.getPrice().compareTo(BigDecimal.ZERO) <= 0) {
                throw new BadRequestException("Sản phẩm DIRECT phải có giá lớn hơn 0");
            }
        }
    }

    private boolean isValidHttpUrl(String rawUrl) {
        if (!StringUtils.hasText(rawUrl)) {
            return false;
        }
        try {
            URI uri = URI.create(rawUrl.trim());
            String scheme = uri.getScheme();
            return ("http".equalsIgnoreCase(scheme) || "https".equalsIgnoreCase(scheme))
                    && StringUtils.hasText(uri.getHost());
        } catch (IllegalArgumentException ex) {
            return false;
        }
    }

    private Sort resolveSort(String sortKey) {
        if (!StringUtils.hasText(sortKey)) {
            return Sort.by(Sort.Direction.DESC, "createdAt");
        }
        return switch (sortKey.trim().toLowerCase(Locale.ROOT)) {
            case "lowest" -> Sort.by(Sort.Direction.ASC, "price");
            case "highest" -> Sort.by(Sort.Direction.DESC, "price");
            case "rating" -> Sort.by(Sort.Direction.DESC, "rating");
            default -> Sort.by(Sort.Direction.DESC, "createdAt");
        };
    }

    private Category findCategoryOrThrow(Long categoryId) {
        return categoryRepository.findById(categoryId)
                .orElseThrow(() -> new ResourceNotFoundException("Danh mục không tồn tại"));
    }

    private Product findProductOrThrow(Long id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Sản phẩm không tồn tại"));
    }
}
