package hr.algebra.librarylendingsystem.service.ai;

import hr.algebra.librarylendingsystem.service.ai
        .PurchaseSuggestionAnalysisInput.CatalogCandidate;
import hr.algebra.librarylendingsystem.service.ai
        .PurchaseSuggestionAnalysisInput.CategoryCandidate;
import hr.algebra.librarylendingsystem.service.ai
        .PurchaseSuggestionAnalysisOutput.CategoryRecommendation;
import hr.algebra.librarylendingsystem.service.ai
        .PurchaseSuggestionAnalysisOutput.DuplicateRecommendation;
import hr.algebra.librarylendingsystem.service.exception.InvalidAiAnalysisOutputException;
import org.springframework.stereotype.Component;

import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Component
public class PurchaseSuggestionAnalysisValidator {

    private static final int MAX_CATEGORY_RECOMMENDATIONS = 3;
    private static final int MAX_DUPLICATE_CANDIDATES = 5;
    private static final int MAX_REASON_LENGTH = 500;

    public void validate(
            PurchaseSuggestionAnalysisInput input,
            PurchaseSuggestionAnalysisOutput output
    ) {
        Objects.requireNonNull(
                input,
                "Analysis input is required."
        );

        if (output == null) {
            throw new InvalidAiAnalysisOutputException(
                    "The AI provider returned no analysis output."
            );
        }

        if (output.suggestedCategories().size()
                > MAX_CATEGORY_RECOMMENDATIONS) {
            throw new InvalidAiAnalysisOutputException(
                    "The AI provider returned too many categories."
            );
        }

        if (output.duplicateCandidates().size()
                > MAX_DUPLICATE_CANDIDATES) {
            throw new InvalidAiAnalysisOutputException(
                    "The AI provider returned too many duplicate candidates."
            );
        }

        validateCategories(input, output);
        validateDuplicates(input, output);
    }

    private void validateCategories(
            PurchaseSuggestionAnalysisInput input,
            PurchaseSuggestionAnalysisOutput output
    ) {
        Set<String> allowedCodes =
                input.allowedCategories()
                        .stream()
                        .map(CategoryCandidate::code)
                        .collect(Collectors.toSet());

        Set<String> returnedCodes = new HashSet<>();

        for (CategoryRecommendation recommendation
                : output.suggestedCategories()) {

            String code = recommendation.code();

            if (code == null
                    || !allowedCodes.contains(code)) {
                throw new InvalidAiAnalysisOutputException(
                        "The AI provider returned an unknown category."
                );
            }

            if (!returnedCodes.add(code)) {
                throw new InvalidAiAnalysisOutputException(
                        "The AI provider returned a repeated category."
                );
            }

            validateScore(
                    recommendation.confidence(),
                    "Category confidence"
            );
        }
    }

    private void validateDuplicates(
            PurchaseSuggestionAnalysisInput input,
            PurchaseSuggestionAnalysisOutput output
    ) {
        Set<Long> allowedTitleIds =
                input.catalogCandidates()
                        .stream()
                        .map(CatalogCandidate::titleId)
                        .collect(Collectors.toSet());

        Set<Long> returnedTitleIds = new HashSet<>();

        for (DuplicateRecommendation recommendation
                : output.duplicateCandidates()) {

            Long titleId = recommendation.titleId();

            if (titleId == null
                    || titleId <= 0
                    || !allowedTitleIds.contains(titleId)) {
                throw new InvalidAiAnalysisOutputException(
                        "The AI provider returned an unknown catalog title."
                );
            }

            if (!returnedTitleIds.add(titleId)) {
                throw new InvalidAiAnalysisOutputException(
                        "The AI provider returned a repeated catalog title."
                );
            }

            validateScore(
                    recommendation.similarity(),
                    "Duplicate similarity"
            );

            validateReason(recommendation.reason());
        }
    }

    private void validateScore(
            Double score,
            String fieldName
    ) {
        if (score == null
                || !Double.isFinite(score)
                || score < 0.0
                || score > 1.0) {
            throw new InvalidAiAnalysisOutputException(
                    fieldName + " must be between 0 and 1."
            );
        }
    }

    private void validateReason(String reason) {
        if (reason == null || reason.isBlank()) {
            throw new InvalidAiAnalysisOutputException(
                    "A duplicate recommendation requires a reason."
            );
        }

        if (reason.length() > MAX_REASON_LENGTH) {
            throw new InvalidAiAnalysisOutputException(
                    "A duplicate explanation must not exceed "
                            + MAX_REASON_LENGTH + " characters."
            );
        }
    }
}
