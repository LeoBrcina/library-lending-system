package hr.algebra.librarylendingsystem.service.ai;

import java.util.List;
import java.util.Objects;

public record PurchaseSuggestionAnalysisInput(
        String suggestedTitle,
        String description,
        List<CategoryCandidate> allowedCategories,
        List<CatalogCandidate> catalogCandidates
) {
    public PurchaseSuggestionAnalysisInput {
        Objects.requireNonNull(suggestedTitle);
        Objects.requireNonNull(description);

        allowedCategories = List.copyOf(allowedCategories);
        catalogCandidates = List.copyOf(catalogCandidates);
    }

    public record CategoryCandidate(
            String code,
            String name
    ) {
    }

    public record CatalogCandidate(
            Long titleId,
            String title,
            String authors,
            String isbn
    ) {
    }
}
