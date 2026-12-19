package hr.algebra.librarylendingsystem.service.dto;

import hr.algebra.librarylendingsystem.domain.PurchaseSuggestionStatus;

import java.time.OffsetDateTime;
import java.util.List;

public record PurchaseSuggestionReviewDetails(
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
        ConfirmationDetails confirmation
) {

    public PurchaseSuggestionReviewDetails(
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
            String reviewNotes
    ) {
        this(
                id,
                memberId,
                memberEmail,
                suggestedTitle,
                description,
                status,
                submittedAt,
                reviewedById,
                reviewedByEmail,
                reviewedAt,
                reviewNotes,
                null
        );
    }

    public record ConfirmationDetails(
            Long reviewedAiResultId,
            List<ConfirmedCategory> confirmedCategories,
            List<ConfirmedDuplicate> confirmedDuplicates
    ) {
        public ConfirmationDetails {
            confirmedCategories = List.copyOf(
                    confirmedCategories
            );

            confirmedDuplicates = List.copyOf(
                    confirmedDuplicates
            );
        }
    }

    public record ConfirmedCategory(
            String code,
            String name
    ) {
    }

    public record ConfirmedDuplicate(
            Long titleId,
            String title
    ) {
    }
}