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
        PageResponse<BookTitleSummaryResponse> response =
                PageResponse.from(
                        results,
                        BookTitleSummaryResponse::from
                );

        return new BookTitlePageResponse(
                response.content(),
                response.page(),
                response.size(),
                response.totalElements(),
                response.totalPages(),
                response.first(),
                response.last()
        );
    }
}