package hr.algebra.librarylendingsystem.web.api.dto;

import hr.algebra.librarylendingsystem.domain.PurchaseSuggestionStatus;
import hr.algebra.librarylendingsystem.service.dto.PurchaseSuggestionReviewDetails;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.OffsetDateTime;
import java.util.List;

@Schema(
        description = "Staff-facing purchase suggestion details and recorded human confirmation"
)
public record AcquisitionDetailsResponse(
        Long id,
        Long memberId,
        String memberEmail,
        String suggestedTitle,
        String description,
        PurchaseSuggestionStatus status,
        OffsetDateTime submittedAt,
        Long reviewedById,
        String reviewedByEmail,
        OffsetDateTime reviewedAt,
        String reviewNotes,
        ConfirmationResponse confirmation
) {

    public static AcquisitionDetailsResponse from(
            PurchaseSuggestionReviewDetails details
    ) {
        return new AcquisitionDetailsResponse(
                details.id(),
                details.memberId(),
                details.memberEmail(),
                details.suggestedTitle(),
                details.description(),
                details.status(),
                details.submittedAt(),
                details.reviewedById(),
                details.reviewedByEmail(),
                details.reviewedAt(),
                details.reviewNotes(),
                ConfirmationResponse.from(
                        details.confirmation()
                )
        );
    }

    @Schema(
            description = """
                    Explicit human confirmation recorded during final review.

                    Null for pending suggestions and historical reviews
                    without explicit confirmation data.
                    """
    )
    public record ConfirmationResponse(
            Long reviewedAiResultId,
            List<ConfirmedCategoryResponse> confirmedCategories,
            List<ConfirmedDuplicateResponse> confirmedDuplicates
    ) {

        public ConfirmationResponse {
            confirmedCategories = List.copyOf(
                    confirmedCategories
            );

            confirmedDuplicates = List.copyOf(
                    confirmedDuplicates
            );
        }

        public static ConfirmationResponse from(
                PurchaseSuggestionReviewDetails.ConfirmationDetails details
        ) {
            if (details == null) {
                return null;
            }

            return new ConfirmationResponse(
                    details.reviewedAiResultId(),
                    details.confirmedCategories()
                            .stream()
                            .map(ConfirmedCategoryResponse::from)
                            .toList(),
                    details.confirmedDuplicates()
                            .stream()
                            .map(ConfirmedDuplicateResponse::from)
                            .toList()
            );
        }
    }

    @Schema(
            description = "Historical snapshot of a human-confirmed category"
    )
    public record ConfirmedCategoryResponse(
            String code,
            String name
    ) {

        public static ConfirmedCategoryResponse from(
                PurchaseSuggestionReviewDetails.ConfirmedCategory category
        ) {
            return new ConfirmedCategoryResponse(
                    category.code(),
                    category.name()
            );
        }
    }

    @Schema(
            description = "Historical snapshot of a human-confirmed duplicate title"
    )
    public record ConfirmedDuplicateResponse(
            Long titleId,
            String title
    ) {

        public static ConfirmedDuplicateResponse from(
                PurchaseSuggestionReviewDetails.ConfirmedDuplicate duplicate
        ) {
            return new ConfirmedDuplicateResponse(
                    duplicate.titleId(),
                    duplicate.title()
            );
        }
    }
}