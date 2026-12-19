package hr.algebra.librarylendingsystem.web.form;

import hr.algebra.librarylendingsystem.domain.PurchaseSuggestionStatus;
import hr.algebra.librarylendingsystem.service.dto.PurchaseSuggestionReviewCommand;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.ArrayList;
import java.util.List;

public class PurchaseSuggestionReviewForm {

    @NotNull(message = "Select a final acquisition decision.")
    private PurchaseSuggestionStatus decision;

    @Size(
            max = 2000,
            message = "Review notes must not exceed 2000 characters."
    )
    private String reviewNotes;

    @Positive(message = "The selected AI analysis ID must be positive.")
    private Long reviewedAiResultId;

    @NotNull(message = "Confirmed categories must be provided.")
    private List<String> confirmedCategoryCodes =
            new ArrayList<>();

    @NotNull(message = "Confirmed duplicate titles must be provided.")
    private List<Long> confirmedDuplicateTitleIds =
            new ArrayList<>();

    public PurchaseSuggestionStatus getDecision() {
        return decision;
    }

    public void setDecision(
            PurchaseSuggestionStatus decision
    ) {
        this.decision = decision;
    }

    public String getReviewNotes() {
        return reviewNotes;
    }

    public void setReviewNotes(String reviewNotes) {
        this.reviewNotes = reviewNotes == null
                ? null
                : reviewNotes.trim();
    }

    public Long getReviewedAiResultId() {
        return reviewedAiResultId;
    }

    public void setReviewedAiResultId(
            Long reviewedAiResultId
    ) {
        this.reviewedAiResultId = reviewedAiResultId;
    }

    public List<String> getConfirmedCategoryCodes() {
        return confirmedCategoryCodes;
    }

    public void setConfirmedCategoryCodes(
            List<String> confirmedCategoryCodes
    ) {
        this.confirmedCategoryCodes =
                confirmedCategoryCodes == null
                        ? null
                        : new ArrayList<>(
                        confirmedCategoryCodes
                );
    }

    public List<Long> getConfirmedDuplicateTitleIds() {
        return confirmedDuplicateTitleIds;
    }

    public void setConfirmedDuplicateTitleIds(
            List<Long> confirmedDuplicateTitleIds
    ) {
        this.confirmedDuplicateTitleIds =
                confirmedDuplicateTitleIds == null
                        ? null
                        : new ArrayList<>(
                        confirmedDuplicateTitleIds
                );
    }

    public PurchaseSuggestionReviewCommand toCommand() {
        return new PurchaseSuggestionReviewCommand(
                decision,
                reviewNotes,
                reviewedAiResultId,
                confirmedCategoryCodes,
                confirmedDuplicateTitleIds
        );
    }
}