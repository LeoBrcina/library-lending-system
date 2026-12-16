package hr.algebra.librarylendingsystem.web.api.dto;

import hr.algebra.librarylendingsystem.service.dto.BookCatalogItem;

import java.util.List;

public record BookTitleSummaryResponse(
        Long id,
        String title,
        String authors,
        String isbn,
        boolean active,
        List<CategoryResponse> categories,
        long totalCopies,
        long availableCopies
) {

    public BookTitleSummaryResponse {
        categories = List.copyOf(categories);
    }

    public static BookTitleSummaryResponse from(
            BookCatalogItem item
    ) {
        List<CategoryResponse> categories = item.categories()
                .stream()
                .map(category -> new CategoryResponse(
                        category.id(),
                        category.name(),
                        category.primary()
                ))
                .toList();

        return new BookTitleSummaryResponse(
                item.id(),
                item.title(),
                item.authors(),
                item.isbn(),
                item.active(),
                categories,
                item.totalCopies(),
                item.availableCopies()
        );
    }

    public record CategoryResponse(
            Long id,
            String name,
            boolean primary
    ) {
    }
}
