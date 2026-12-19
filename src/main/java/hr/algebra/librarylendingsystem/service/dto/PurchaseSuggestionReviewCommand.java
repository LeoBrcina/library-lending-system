package hr.algebra.librarylendingsystem.service.dto;

import hr.algebra.librarylendingsystem.domain.PurchaseSuggestionStatus;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public record PurchaseSuggestionReviewCommand(
        PurchaseSuggestionStatus decision,
        String reviewNotes,
        Long reviewedAiResultId,
        List<String> confirmedCategoryCodes,
        List<Long> confirmedDuplicateTitleIds
) {

    public PurchaseSuggestionReviewCommand {
        confirmedCategoryCodes = immutableCopy(
                confirmedCategoryCodes
        );

        confirmedDuplicateTitleIds = immutableCopy(
                confirmedDuplicateTitleIds
        );
    }

    public PurchaseSuggestionReviewCommand(
            PurchaseSuggestionStatus decision,
            String reviewNotes
    ) {
        this(
                decision,
                reviewNotes,
                null,
                List.of(),
                List.of()
        );
    }

    private static <T> List<T> immutableCopy(List<T> values) {
        if (values == null) {
            return null;
        }

        return Collections.unmodifiableList(
                new ArrayList<>(values)
        );
    }
}