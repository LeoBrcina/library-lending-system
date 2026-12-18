package hr.algebra.librarylendingsystem.service.dto;

import hr.algebra.librarylendingsystem.domain.PurchaseSuggestionStatus;

public record PurchaseSuggestionReviewCommand(
        PurchaseSuggestionStatus decision,
        String reviewNotes
) {
}
