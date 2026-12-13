package com.myapp.myapp.util;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

public final class PaginationUtils {

    public static final int MAX_PAGE_SIZE = 50;

    private PaginationUtils() {
    }

    public static int clampPage(int page) {
        return Math.max(page, 0);
    }

    public static int clampSize(int size) {
        return Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
    }

    public static Sort withIdTieBreaker(Sort primarySort) {
        if (primarySort == null || primarySort.isUnsorted()) {
            return Sort.by(Sort.Direction.DESC, "id");
        }
        if (primarySort.getOrderFor("id") != null) {
            return primarySort;
        }
        Sort.Direction tieBreakerDirection = primarySort.stream()
                .findFirst()
                .map(Sort.Order::getDirection)
                .orElse(Sort.Direction.DESC);
        return primarySort.and(Sort.by(tieBreakerDirection, "id"));
    }

    public static Pageable createPageable(int page, int size, Sort primarySort) {
        return PageRequest.of(clampPage(page), clampSize(size), withIdTieBreaker(primarySort));
    }
}

