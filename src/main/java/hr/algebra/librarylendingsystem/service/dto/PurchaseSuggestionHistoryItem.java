package hr.algebra.librarylendingsystem.service.dto;

import hr.algebra.librarylendingsystem.domain.PurchaseSuggestionStatus;

import java.time.OffsetDateTime;

public record PurchaseSuggestionHistoryItem(
        Long id,
        String suggestedTitle,
        String description,
        PurchaseSuggestionStatus status,
        OffsetDateTime submittedAt,
        OffsetDateTime reviewedAt,
        String reviewNotes
) {
}