package hr.algebra.librarylendingsystem.web.api.dto;

import hr.algebra.librarylendingsystem.domain.PurchaseSuggestionStatus;
import hr.algebra.librarylendingsystem.service.dto.PurchaseSuggestionHistoryItem;
import hr.algebra.librarylendingsystem.service.dto.PurchaseSuggestionSubmission;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.OffsetDateTime;

@Schema(
        description = "Member-facing purchase suggestion with its current decision and feedback"
)
public record PurchaseSuggestionResponse(
        Long id,
        String suggestedTitle,
        String description,
        PurchaseSuggestionStatus status,
        OffsetDateTime submittedAt,
        OffsetDateTime reviewedAt,
        String reviewNotes
) {

    public static PurchaseSuggestionResponse from(
            PurchaseSuggestionSubmission submission
    ) {
        return new PurchaseSuggestionResponse(
                submission.id(),
                submission.suggestedTitle(),
                submission.description(),
                submission.status(),
                submission.submittedAt(),
                null,
                null
        );
    }

    public static PurchaseSuggestionResponse from(
            PurchaseSuggestionHistoryItem item
    ) {
        return new PurchaseSuggestionResponse(
                item.id(),
                item.suggestedTitle(),
                item.description(),
                item.status(),
                item.submittedAt(),
                item.reviewedAt(),
                item.reviewNotes()
        );
    }
}