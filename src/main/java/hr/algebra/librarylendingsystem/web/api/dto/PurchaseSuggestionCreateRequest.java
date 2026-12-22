package hr.algebra.librarylendingsystem.web.api.dto;

import hr.algebra.librarylendingsystem.service.dto.PurchaseSuggestionCommand;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(
        description = "Free-text purchase suggestion submitted by an authenticated member"
)
public record PurchaseSuggestionCreateRequest(

        @Schema(
                description = "Title of the requested book",
                example = "Clean Code"
        )
        @NotBlank(message = "Suggested title is required.")
        @Size(
                max = 255,
                message = "Suggested title must not exceed 255 characters."
        )
        String suggestedTitle,

        @Schema(
                description = "Description and reason for requesting the book",
                example = "A useful addition to the library's software development collection."
        )
        @NotBlank(message = "Description is required.")
        @Size(
                max = 4000,
                message = "Description must not exceed 4000 characters."
        )
        String description
) {

    public PurchaseSuggestionCreateRequest {
        suggestedTitle = normalize(suggestedTitle);
        description = normalize(description);
    }

    public PurchaseSuggestionCommand toCommand() {
        return new PurchaseSuggestionCommand(
                suggestedTitle,
                description
        );
    }

    private static String normalize(String value) {
        return value == null
                ? null
                : value.trim();
    }
}