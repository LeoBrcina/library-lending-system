package hr.algebra.librarylendingsystem.web.api.dto;

import hr.algebra.librarylendingsystem.service.dto.PurchaseSuggestionReviewDetails;
import org.springframework.data.domain.Page;

import java.util.List;

public record AcquisitionPageResponse(
        List<AcquisitionDetailsResponse> content,
        int page,
        int size,
        long totalElements,
        int totalPages,
        boolean first,
        boolean last
) {

    public AcquisitionPageResponse {
        content = List.copyOf(content);
    }

    public static AcquisitionPageResponse from(
            Page<PurchaseSuggestionReviewDetails> results
    ) {
        PageResponse<AcquisitionDetailsResponse> response =
                PageResponse.from(
                        results,
                        AcquisitionDetailsResponse::from
                );

        return new AcquisitionPageResponse(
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