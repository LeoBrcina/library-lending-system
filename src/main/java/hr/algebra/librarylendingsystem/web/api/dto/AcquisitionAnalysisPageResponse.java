package hr.algebra.librarylendingsystem.web.api.dto;

import hr.algebra.librarylendingsystem.service.dto.PurchaseSuggestionAnalysisHistoryItem;
import org.springframework.data.domain.Page;

import java.util.List;

public record AcquisitionAnalysisPageResponse(
        List<AcquisitionAnalysisResponse> content,
        int page,
        int size,
        long totalElements,
        int totalPages,
        boolean first,
        boolean last
) {

    public AcquisitionAnalysisPageResponse {
        content = List.copyOf(content);
    }

    public static AcquisitionAnalysisPageResponse from(
            Page<PurchaseSuggestionAnalysisHistoryItem> results
    ) {
        PageResponse<AcquisitionAnalysisResponse> response =
                PageResponse.from(
                        results,
                        AcquisitionAnalysisResponse::from
                );

        return new AcquisitionAnalysisPageResponse(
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