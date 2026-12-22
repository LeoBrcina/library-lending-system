package hr.algebra.librarylendingsystem.web.api.dto;

import hr.algebra.librarylendingsystem.domain.PurchaseSuggestionStatus;
import hr.algebra.librarylendingsystem.service.dto.PurchaseSuggestionReviewCommand;
import hr.algebra.librarylendingsystem.web.api.json.StrictLongDeserializer;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import tools.jackson.databind.annotation.JsonDeserialize;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Schema(
        description = "Final human acquisition decision and explicit confirmation selections"
)
public record PurchaseSuggestionReviewRequest(

        @Schema(
                description = "Final acquisition decision",
                allowableValues = {
                        "APPROVED",
                        "REJECTED"
                },
                example = "APPROVED"
        )
        @NotBlank(message = "Select a final acquisition decision.")
        @Pattern(
                regexp = "APPROVED|REJECTED",
                message = "Review decision must be APPROVED or REJECTED."
        )
        String decision,

        @Schema(
                description = "Optional member-visible review notes",
                example = "Additional copies would be useful."
        )
        @Size(
                max = 2000,
                message = "Review notes must not exceed 2000 characters."
        )
        String reviewNotes,

        @Schema(
                description = """
                        Optional identifier of the completed AI analysis
                        considered by the librarian.

                        Omit or provide null for an independent manual review.

                        When provided, the identifier must be a positive
                        JSON integer, not a quoted string or decimal.
                        """,
                example = "629"
        )
        @JsonDeserialize(
                using = StrictLongDeserializer.class
        )
        @Positive(
                message = "The selected AI analysis ID must be positive."
        )
        Long reviewedAiResultId,

        @Schema(
                description = """
                        Explicitly confirmed existing library category codes.
                        Alternative categories may be selected.

                        Provide an empty array if no categories are confirmed.
                        """,
                example = "[\"TECHNOLOGY_COMPUTING\"]"
        )
        @NotNull(
                message = "Confirmed categories must be provided."
        )
        List<
                @NotBlank(
                        message = "Confirmed category code must not be blank."
                )
                @Size(
                        max = 50,
                        message = "Confirmed category code must not exceed 50 characters."
                )
                        String
                > confirmedCategoryCodes,

        @Schema(
                description = """
                        Explicitly confirmed existing catalog title IDs.

                        When an AI analysis is selected, confirmed duplicates
                        must belong to that analysis.

                        Each identifier must be a positive JSON integer,
                        not a quoted string or decimal.

                        Provide an empty array if no duplicates are confirmed.
                        """,
                example = "[42]"
        )
        @JsonDeserialize(
                contentUsing = StrictLongDeserializer.class
        )
        @NotNull(
                message = "Confirmed duplicate titles must be provided."
        )
        List<
                @NotNull(
                        message = "Confirmed duplicate title ID is required."
                )
                @Positive(
                        message = "Confirmed duplicate title ID must be positive."
                )
                        Long
                > confirmedDuplicateTitleIds
) {

    public PurchaseSuggestionReviewRequest {
        reviewNotes = reviewNotes == null
                ? null
                : reviewNotes.trim();

        confirmedCategoryCodes =
                normalizeCategoryCodes(
                        confirmedCategoryCodes
                );

        confirmedDuplicateTitleIds =
                immutableCopy(
                        confirmedDuplicateTitleIds
                );
    }

    public PurchaseSuggestionReviewCommand toCommand() {
        return new PurchaseSuggestionReviewCommand(
                PurchaseSuggestionStatus.valueOf(decision),
                reviewNotes,
                reviewedAiResultId,
                confirmedCategoryCodes,
                confirmedDuplicateTitleIds
        );
    }

    private static List<String> normalizeCategoryCodes(
            List<String> values
    ) {
        if (values == null) {
            return null;
        }

        return values.stream()
                .map(value ->
                        value == null
                                ? null
                                : value.trim()
                )
                .toList();
    }

    private static <T> List<T> immutableCopy(
            List<T> values
    ) {
        if (values == null) {
            return null;
        }

        return Collections.unmodifiableList(
                new ArrayList<>(values)
        );
    }
}