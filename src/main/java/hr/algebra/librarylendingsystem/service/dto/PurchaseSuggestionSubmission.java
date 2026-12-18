package hr.algebra.librarylendingsystem.service.dto;

import hr.algebra.librarylendingsystem.domain.PurchaseSuggestionStatus;

import java.time.OffsetDateTime;

public record PurchaseSuggestionSubmission(
        Long id,
        String suggestedTitle,
        String description,
        PurchaseSuggestionStatus status,
        OffsetDateTime submittedAt
) {
}
