package hr.algebra.librarylendingsystem.service.dto;

public record PaginationCriteria(
        int page,
        int size,
        String sortBy,
        boolean ascending
) {
}