package hr.algebra.librarylendingsystem.service.dto;

import hr.algebra.librarylendingsystem.domain.AiProcessingStatus;

import java.time.OffsetDateTime;
import java.util.List;

public record PurchaseSuggestionAnalysisHistoryItem(
        Long id,
        Long purchaseSuggestionId,
        AiProcessingStatus processingStatus,
        OffsetDateTime createdAt,
        List<CategoryRecommendation> suggestedCategories,
        List<DuplicateRecommendation> duplicateCandidates
) {

    public PurchaseSuggestionAnalysisHistoryItem {
        suggestedCategories = List.copyOf(suggestedCategories);
        duplicateCandidates = List.copyOf(duplicateCandidates);
    }

    public record CategoryRecommendation(
            String code,
            String name,
            double confidence
    ) {
    }

    public record DuplicateRecommendation(
            Long titleId,
            String title,
            double similarity,
            String reason
    ) {
    }
}