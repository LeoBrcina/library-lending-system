package hr.algebra.librarylendingsystem.web.api.dto;

import hr.algebra.librarylendingsystem.domain.AiProcessingStatus;
import hr.algebra.librarylendingsystem.service.dto.PurchaseSuggestionAnalysisHistoryItem;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.OffsetDateTime;
import java.util.List;

@Schema(
        description = """
                Persisted AI analysis attempt containing advisory
                category recommendations and potential duplicate titles.

                Recommendations do not represent a final human decision.
                """
)
public record AcquisitionAnalysisResponse(
        Long id,
        Long purchaseSuggestionId,
        AiProcessingStatus processingStatus,
        OffsetDateTime createdAt,
        List<CategoryRecommendationResponse> suggestedCategories,
        List<DuplicateRecommendationResponse> duplicateCandidates
) {

    public AcquisitionAnalysisResponse {
        suggestedCategories = List.copyOf(
                suggestedCategories
        );

        duplicateCandidates = List.copyOf(
                duplicateCandidates
        );
    }

    public static AcquisitionAnalysisResponse from(
            PurchaseSuggestionAnalysisHistoryItem item
    ) {
        return new AcquisitionAnalysisResponse(
                item.id(),
                item.purchaseSuggestionId(),
                item.processingStatus(),
                item.createdAt(),
                item.suggestedCategories()
                        .stream()
                        .map(CategoryRecommendationResponse::from)
                        .toList(),
                item.duplicateCandidates()
                        .stream()
                        .map(DuplicateRecommendationResponse::from)
                        .toList()
        );
    }

    @Schema(
            description = "Advisory AI category recommendation"
    )
    public record CategoryRecommendationResponse(

            String code,

            String name,

            @Schema(
                    description = """
                            Provider-reported confidence score between
                            zero and one. Not a calibrated probability
                            of correctness.
                            """,
                    minimum = "0",
                    maximum = "1",
                    example = "0.90"
            )
            double confidence
    ) {

        public static CategoryRecommendationResponse from(
                PurchaseSuggestionAnalysisHistoryItem.CategoryRecommendation
                        recommendation
        ) {
            return new CategoryRecommendationResponse(
                    recommendation.code(),
                    recommendation.name(),
                    recommendation.confidence()
            );
        }
    }

    @Schema(
            description = "Advisory potential duplicate catalog title"
    )
    public record DuplicateRecommendationResponse(

            Long titleId,

            String title,

            @Schema(
                    description = """
                            Provider-reported similarity score between
                            zero and one. Human confirmation is required.
                            """,
                    minimum = "0",
                    maximum = "1",
                    example = "0.95"
            )
            double similarity,

            String reason
    ) {

        public static DuplicateRecommendationResponse from(
                PurchaseSuggestionAnalysisHistoryItem.DuplicateRecommendation
                        recommendation
        ) {
            return new DuplicateRecommendationResponse(
                    recommendation.titleId(),
                    recommendation.title(),
                    recommendation.similarity(),
                    recommendation.reason()
            );
        }
    }
}