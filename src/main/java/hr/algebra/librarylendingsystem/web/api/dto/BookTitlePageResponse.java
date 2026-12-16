package hr.algebra.librarylendingsystem.web.api.dto;

import hr.algebra.librarylendingsystem.service.dto.BookCatalogItem;
import org.springframework.data.domain.Page;

import java.util.List;

public record BookTitlePageResponse(
        List<BookTitleSummaryResponse> content,
        int page,
        int size,
        long totalElements,
        int totalPages,
        boolean first,
        boolean last
) {

    public BookTitlePageResponse {
        content = List.copyOf(content);
    }

    public static BookTitlePageResponse from(
            Page<BookCatalogItem> results
    ) {
        List<BookTitleSummaryResponse> content = results
                .getContent()
                .stream()
                .map(BookTitleSummaryResponse::from)
                .toList();

        return new BookTitlePageResponse(
                content,
                results.getNumber(),
                results.getSize(),
                results.getTotalElements(),
                results.getTotalPages(),
                results.isFirst(),
                results.isLast()
        );
    }
}
