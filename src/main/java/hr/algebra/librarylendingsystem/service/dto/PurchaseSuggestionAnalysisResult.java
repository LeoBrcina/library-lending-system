package hr.algebra.librarylendingsystem.service.dto;

import hr.algebra.librarylendingsystem.domain.AiProcessingStatus;
import hr.algebra.librarylendingsystem.service.ai.PurchaseSuggestionAnalysisOutput;

import java.time.OffsetDateTime;

public record PurchaseSuggestionAnalysisResult(
        Long id,
        Long purchaseSuggestionId,
        AiProcessingStatus processingStatus,
        OffsetDateTime createdAt,
        PurchaseSuggestionAnalysisOutput output
) {
}
