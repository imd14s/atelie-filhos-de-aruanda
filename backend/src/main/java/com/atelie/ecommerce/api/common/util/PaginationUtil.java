package com.atelie.ecommerce.api.common.util;

import java.util.Collections;
import java.util.function.Function;
import java.util.List;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.PageImpl;

public final class PaginationUtil {

    private PaginationUtil() {
        // Utility class
    }

    /**
     * Converts a list of domain objects to a paginated response using a mapper function.
     * If the input list is not a Page, it creates an unpaged Page.
     *
     * @param domainList The list of domain objects.
     * @param mapper The function to map domain objects to DTOs.
     * @param pageable The Pageable object (can be null for unpaged).
     * @param <D> Domain object type.
     * @param <R> Response DTO type.
     * @return A Page of response DTOs.
     */
    public static <D, R> Page<R> toPage(List<D> domainList, Function<D, R> mapper, Pageable pageable) {
        if (domainList == null || domainList.isEmpty()) {
            return new PageImpl<>(Collections.emptyList(), pageable != null ? pageable : Pageable.unpaged(), 0);
        }

        List<R> dtoList = domainList.stream()
                .map(mapper)
                .collect(Collectors.toList());

        if (pageable == null || pageable.isUnpaged()) {
            // If no pagination info, return a simple Page
            return new PageImpl<>(dtoList);
        }

        int start = (int) pageable.getOffset();
        int end = Math.min((start + pageable.getPageSize()), dtoList.size());

        if (start > dtoList.size()) {
            return new PageImpl<>(Collections.emptyList(), pageable, 0);
        }

        return new PageImpl<>(dtoList.subList(start, end), pageable, dtoList.size());
    }

    /**
     * Converts a domain Page object to a response DTO Page object using a mapper function.
     *
     * @param domainPage The Page of domain objects.
     * @param mapper The function to map domain objects to DTOs.
     * @param <D> Domain object type.
     * @param <R> Response DTO type.
     * @return A Page of response DTOs.
     */
    public static <D, R> Page<R> toPage(Page<D> domainPage, Function<D, R> mapper) {
        return domainPage.map(mapper);
    }
}
