package hr.algebra.librarylendingsystem.web.api.dto;

import hr.algebra.librarylendingsystem.service.dto.PurchaseSuggestionHistoryItem;
import org.springframework.data.domain.Page;

import java.util.List;

public record PurchaseSuggestionPageResponse(
        List<PurchaseSuggestionResponse> content,
        int page,
        int size,
        long totalElements,
        int totalPages,
        boolean first,
        boolean last
) {

    public PurchaseSuggestionPageResponse {
        content = List.copyOf(content);
    }

    public static PurchaseSuggestionPageResponse from(
            Page<PurchaseSuggestionHistoryItem> results
    ) {
        PageResponse<PurchaseSuggestionResponse> response =
                PageResponse.from(
                        results,
                        PurchaseSuggestionResponse::from
                );

        return new PurchaseSuggestionPageResponse(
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