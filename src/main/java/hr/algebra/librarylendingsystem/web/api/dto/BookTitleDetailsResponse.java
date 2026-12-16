package hr.algebra.librarylendingsystem.web.api.dto;

import hr.algebra.librarylendingsystem.service.dto.BookTitleDetails;

import java.util.List;

public record BookTitleDetailsResponse(
        Long id,
        String title,
        String authors,
        String isbn,
        String publisher,
        Integer publicationYear,
        String description,
        boolean active,
        List<Long> categoryIds,
        Long primaryCategoryId
) {

    public BookTitleDetailsResponse {
        categoryIds = List.copyOf(categoryIds);
    }

    public static BookTitleDetailsResponse from(
            BookTitleDetails details
    ) {
        return new BookTitleDetailsResponse(
                details.id(),
                details.title(),
                details.authors(),
                details.isbn(),
                details.publisher(),
                details.publicationYear(),
                details.description(),
                details.active(),
                details.categoryIds(),
                details.primaryCategoryId()
        );
    }
}
