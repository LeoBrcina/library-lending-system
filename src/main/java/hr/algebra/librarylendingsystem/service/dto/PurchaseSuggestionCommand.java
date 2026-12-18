package hr.algebra.librarylendingsystem.service.dto;

public record PurchaseSuggestionCommand(
        String suggestedTitle,
        String description
) {
}
