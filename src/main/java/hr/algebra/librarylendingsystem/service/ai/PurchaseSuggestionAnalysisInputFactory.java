package hr.algebra.librarylendingsystem.service.ai;

import hr.algebra.librarylendingsystem.repository.BookTitleRepository;
import hr.algebra.librarylendingsystem.repository.CategoryRepository;
import hr.algebra.librarylendingsystem.service.ai
        .PurchaseSuggestionAnalysisInput.CatalogCandidate;
import hr.algebra.librarylendingsystem.service.ai
        .PurchaseSuggestionAnalysisInput.CategoryCandidate;
import hr.algebra.librarylendingsystem.service.exception.InvalidPurchaseSuggestionException;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class PurchaseSuggestionAnalysisInputFactory {

    private static final int MAX_CATALOG_CANDIDATES = 30;

    private final CategoryRepository categoryRepository;
    private final BookTitleRepository bookTitleRepository;

    public PurchaseSuggestionAnalysisInputFactory(
            CategoryRepository categoryRepository,
            BookTitleRepository bookTitleRepository
    ) {
        this.categoryRepository = categoryRepository;
        this.bookTitleRepository = bookTitleRepository;
    }

    @Transactional(readOnly = true)
    public PurchaseSuggestionAnalysisInput create(
            String suggestedTitle,
            String description
    ) {
        validateInput(suggestedTitle, description);

        String normalizedTitle = suggestedTitle.trim();
        String normalizedDescription = description.trim();

        List<CategoryCandidate> categories =
                categoryRepository.findAll(
                                Sort.by(
                                        Sort.Direction.ASC,
                                        "code"
                                )
                        )
                        .stream()
                        .map(category ->
                                new CategoryCandidate(
                                        category.getCode(),
                                        category.getName()
                                )
                        )
                        .toList();

        List<CatalogCandidate> catalogCandidates =
                bookTitleRepository.findAiCatalogCandidates(
                                normalizedTitle,
                                MAX_CATALOG_CANDIDATES
                        )
                        .stream()
                        .map(candidate ->
                                new CatalogCandidate(
                                        candidate.getTitleId(),
                                        candidate.getTitle(),
                                        candidate.getAuthors(),
                                        candidate.getIsbn()
                                )
                        )
                        .toList();

        return new PurchaseSuggestionAnalysisInput(
                normalizedTitle,
                normalizedDescription,
                categories,
                catalogCandidates
        );
    }

    private void validateInput(
            String suggestedTitle,
            String description
    ) {
        if (suggestedTitle == null
                || suggestedTitle.isBlank()) {
            throw new InvalidPurchaseSuggestionException(
                    "Suggested title is required for analysis."
            );
        }

        if (description == null
                || description.isBlank()) {
            throw new InvalidPurchaseSuggestionException(
                    "Description is required for analysis."
            );
        }
    }
}
