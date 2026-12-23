
package hr.algebra.librarylendingsystem.web.api.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import hr.algebra.librarylendingsystem.domain.AiProcessingStatus;
import hr.algebra.librarylendingsystem.domain.AiProviderType;
import hr.algebra.librarylendingsystem.service.dto.PurchaseSuggestionAnalysisHistoryItem;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.OffsetDateTime;
import java.util.List;

@Schema(
        description = """
                Persisted AI analysis attempt containing advisory
                category recommendations, potential duplicate titles
                and recorded provider provenance.

                Recommendations do not represent a final human decision.

                Historical attempts may have unrecorded provenance.
                """
)
public record AcquisitionAnalysisResponse(
        Long id,
        Long purchaseSuggestionId,
        AiProcessingStatus processingStatus,
        OffsetDateTime createdAt,
        List<CategoryRecommendationResponse> suggestedCategories,
        List<DuplicateRecommendationResponse> duplicateCandidates,

        @JsonInclude(JsonInclude.Include.ALWAYS)
        @Schema(
                description = """
                        Provider recorded when the analysis was created.
                        Null for historical attempts with unrecorded
                        provenance.
                        """,
                nullable = true,
                example = "GEMINI"
        )
        AiProviderType provider,

        @JsonInclude(JsonInclude.Include.ALWAYS)
        @Schema(
                description = """
                        Model configured when the analysis attempt was
                        created. Null for the deterministic stub or
                        historical attempts with unrecorded provenance.
                        """,
                nullable = true,
                example = "gemini-3.5-flash-lite"
        )
        String requestedModel,

        @JsonInclude(JsonInclude.Include.ALWAYS)
        @Schema(
                description = """
                        Model identifier reported by the provider,
                        when available. May differ from the requested
                        model. Null when not applicable or unavailable.
                        """,
                nullable = true,
                example = "gemini-3.5-flash-lite"
        )
        String reportedModel,

        @JsonInclude(JsonInclude.Include.ALWAYS)
        @Schema(
                description = """
                        Version of the system prompt associated with
                        the analysis attempt. Null for the deterministic
                        stub or unrecorded historical provenance.
                        """,
                nullable = true,
                example = "acquisition-v1"
        )
        String promptVersion
) {

    public AcquisitionAnalysisResponse {
        suggestedCategories = List.copyOf(
                suggestedCategories
        );

        duplicateCandidates = List.copyOf(
                duplicateCandidates
        );
    }

    public AcquisitionAnalysisResponse(
            Long id,
            Long purchaseSuggestionId,
            AiProcessingStatus processingStatus,
            OffsetDateTime createdAt,
            List<CategoryRecommendationResponse> suggestedCategories,
            List<DuplicateRecommendationResponse> duplicateCandidates
    ) {
        this(
                id,
                purchaseSuggestionId,
                processingStatus,
                createdAt,
                suggestedCategories,
                duplicateCandidates,
                null,
                null,
                null,
                null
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
                        .toList(),
                item.provider(),
                item.requestedModel(),
                item.reportedModel(),
                item.promptVersion()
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
