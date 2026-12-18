package hr.algebra.librarylendingsystem.service.dto;

import hr.algebra.librarylendingsystem.domain.PurchaseSuggestionStatus;

import java.time.OffsetDateTime;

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
        String reviewNotes
) {
}