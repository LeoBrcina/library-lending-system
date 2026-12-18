package hr.algebra.librarylendingsystem.service.ai;

import java.util.List;

public record PurchaseSuggestionAnalysisOutput(
        List<CategoryRecommendation> suggestedCategories,
        List<DuplicateRecommendation> duplicateCandidates
) {
    public PurchaseSuggestionAnalysisOutput {
        suggestedCategories = List.copyOf(suggestedCategories);
        duplicateCandidates = List.copyOf(duplicateCandidates);
    }

    public record CategoryRecommendation(
            String code,
            Double confidence
    ) {
    }

    public record DuplicateRecommendation(
            Long titleId,
            Double similarity,
            String reason
    ) {
    }
}
