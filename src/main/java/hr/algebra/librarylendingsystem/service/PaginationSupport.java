package hr.algebra.librarylendingsystem.service;

import hr.algebra.librarylendingsystem.service.dto.PaginationCriteria;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import java.util.Objects;
import java.util.Set;

public final class PaginationSupport {

    public static final int DEFAULT_PAGE = 0;
    public static final int DEFAULT_PAGE_SIZE = 10;
    public static final int MAX_PAGE_SIZE = 100;

    private PaginationSupport() {
    }

    public static PageRequest sortable(
            PaginationCriteria criteria,
            Set<String> allowedSortFields,
            String defaultSortField
    ) {
        if (criteria == null) {
            throw new IllegalArgumentException(
                    "Pagination criteria are required."
            );
        }

        Objects.requireNonNull(allowedSortFields);
        Objects.requireNonNull(defaultSortField);

        if (!allowedSortFields.contains(defaultSortField)) {
            throw new IllegalArgumentException(
                    "Default sort field must be an allowed sort field."
            );
        }

        validatePage(criteria.page(), criteria.size());

        String sortField = criteria.sortBy();

        if (sortField == null || sortField.isBlank()) {
            sortField = defaultSortField;
        }

        if (!allowedSortFields.contains(sortField)) {
            throw new IllegalArgumentException(
                    "Unsupported sort field: " + sortField
            );
        }

        Sort.Direction direction = criteria.ascending()
                ? Sort.Direction.ASC
                : Sort.Direction.DESC;

        Sort sort = Sort.by(direction, sortField);

        if (!"id".equals(sortField)) {
            sort = sort.and(Sort.by("id").ascending());
        }

        return PageRequest.of(
                criteria.page(),
                criteria.size(),
                sort
        );
    }

    public static PageRequest fixed(
            int page,
            int size,
            Sort sort
    ) {
        validatePage(page, size);

        Objects.requireNonNull(sort);

        if (sort.isUnsorted()) {
            throw new IllegalArgumentException(
                    "Fixed pagination requires deterministic sorting."
            );
        }

        if (sort.getOrderFor("id") == null) {
            sort = sort.and(Sort.by("id").ascending());
        }

        return PageRequest.of(page, size, sort);
    }

    private static void validatePage(
            int page,
            int size
    ) {
        if (page < 0) {
            throw new IllegalArgumentException(
                    "Page number cannot be negative."
            );
        }

        if (size < 1 || size > MAX_PAGE_SIZE) {
            throw new IllegalArgumentException(
                    "Page size must be between 1 and "
                            + MAX_PAGE_SIZE + "."
            );
        }

        if ((long) page * size > Integer.MAX_VALUE) {
            throw new IllegalArgumentException(
                    "Page offset exceeds the supported range."
            );
        }
    }
}