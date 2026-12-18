package hr.algebra.librarylendingsystem;

import hr.algebra.librarylendingsystem.domain.BookTitle;
import hr.algebra.librarylendingsystem.domain.Category;
import hr.algebra.librarylendingsystem.repository.BookTitleRepository;
import hr.algebra.librarylendingsystem.repository.CategoryRepository;
import hr.algebra.librarylendingsystem.service.ai
        .PurchaseSuggestionAnalysisInput;
import hr.algebra.librarylendingsystem.service.ai
        .PurchaseSuggestionAnalysisInput.CatalogCandidate;
import hr.algebra.librarylendingsystem.service.ai
        .PurchaseSuggestionAnalysisInput.CategoryCandidate;
import hr.algebra.librarylendingsystem.service.ai
        .PurchaseSuggestionAnalysisInputFactory;
import hr.algebra.librarylendingsystem.service.exception.InvalidPurchaseSuggestionException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class PurchaseSuggestionAnalysisInputFactoryIntegrationTests {

    @Autowired
    private PurchaseSuggestionAnalysisInputFactory inputFactory;

    @Autowired
    private BookTitleRepository bookTitleRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Test
    void shouldLoadActualDatabaseCategories() {
        String code = "TEST_" + uniqueToken().toUpperCase(
                java.util.Locale.ROOT
        );

        categoryRepository.saveAndFlush(
                new Category(
                        code,
                        "Additional Test Category"
                )
        );

        PurchaseSuggestionAnalysisInput input =
                inputFactory.create(
                        "  Suggested Book  ",
                        "  Please consider adding this book.  "
                );

        assertEquals(
                "Suggested Book",
                input.suggestedTitle()
        );

        assertEquals(
                "Please consider adding this book.",
                input.description()
        );

        assertTrue(
                input.allowedCategories().contains(
                        new CategoryCandidate(
                                "TECHNOLOGY_COMPUTING",
                                "Technology & Computing"
                        )
                )
        );

        assertTrue(
                input.allowedCategories().contains(
                        new CategoryCandidate(
                                code,
                                "Additional Test Category"
                        )
                )
        );

        List<String> categoryCodes =
                input.allowedCategories()
                        .stream()
                        .map(CategoryCandidate::code)
                        .toList();

        assertEquals(
                categoryCodes.stream().sorted().toList(),
                categoryCodes
        );
    }

    @Test
    void shouldPrioritizeExactNormalizedTitleMatches() {
        String prefix = uniqueToken();

        BookTitle similar = createTitle(
                prefix + " Cista Knjiga Prirucnik",
                true
        );

        BookTitle exact = createTitle(
                prefix + " Čista-knjiga!",
                true
        );

        BookTitle unrelated = createTitle(
                uniqueToken(),
                true
        );

        PurchaseSuggestionAnalysisInput input =
                inputFactory.create(
                        prefix + " CISTA KNJIGA",
                        "Please consider adding this book."
                );

        List<CatalogCandidate> candidates =
                input.catalogCandidates();

        assertFalse(candidates.isEmpty());

        assertEquals(
                exact.getId(),
                candidates.getFirst().titleId()
        );

        assertEquals(
                exact.getTitle(),
                candidates.getFirst().title()
        );

        assertEquals(
                exact.getAuthors(),
                candidates.getFirst().authors()
        );

        assertEquals(
                exact.getIsbn(),
                candidates.getFirst().isbn()
        );

        assertTrue(
                candidates.stream()
                        .anyMatch(candidate ->
                                candidate.titleId()
                                        .equals(similar.getId())
                        )
        );

        assertFalse(
                candidates.stream()
                        .anyMatch(candidate ->
                                candidate.titleId()
                                        .equals(unrelated.getId())
                        )
        );
    }

    @Test
    void shouldIncludeInactiveTitlesForDuplicateDetection() {
        String title = uniqueToken();

        BookTitle inactive = createTitle(
                title,
                false
        );

        PurchaseSuggestionAnalysisInput input =
                inputFactory.create(
                        title,
                        "Please acquire this book."
                );

        assertTrue(
                input.catalogCandidates()
                        .stream()
                        .anyMatch(candidate ->
                                candidate.titleId()
                                        .equals(inactive.getId())
                        )
        );
    }

    @Test
    void shouldLimitCatalogCandidatesToThirty() {
        String title = uniqueToken();

        List<BookTitle> titles = new ArrayList<>();

        for (int i = 0; i < 35; i++) {
            titles.add(
                    new BookTitle(
                            title,
                            "Test Author " + i
                    )
            );
        }

        List<BookTitle> savedTitles =
                bookTitleRepository.saveAllAndFlush(
                        titles
                );

        PurchaseSuggestionAnalysisInput input =
                inputFactory.create(
                        title,
                        "Please consider adding this book."
                );

        assertEquals(
                30,
                input.catalogCandidates().size()
        );

        List<Long> expectedIds =
                savedTitles.stream()
                        .map(BookTitle::getId)
                        .sorted()
                        .limit(30)
                        .toList();

        List<Long> returnedIds =
                input.catalogCandidates()
                        .stream()
                        .map(CatalogCandidate::titleId)
                        .toList();

        assertEquals(
                expectedIds,
                returnedIds
        );
    }

    @Test
    void shouldReturnNoCandidatesWhenCatalogTitlesDoNotMatch() {
        createTitle(
                uniqueToken(),
                true
        );

        PurchaseSuggestionAnalysisInput input =
                inputFactory.create(
                        uniqueToken(),
                        "Please consider purchasing this book."
                );

        assertTrue(
                input.catalogCandidates().isEmpty()
        );

        assertFalse(
                input.allowedCategories().isEmpty()
        );

        PurchaseSuggestionAnalysisInput punctuationOnly =
                inputFactory.create(
                        "!!!",
                        "An unusual suggested title."
                );

        assertTrue(
                punctuationOnly.catalogCandidates().isEmpty()
        );
    }

    @Test
    void shouldRejectMissingAnalysisInput() {
        assertThrows(
                InvalidPurchaseSuggestionException.class,
                () -> inputFactory.create(
                        null,
                        "Valid description."
                )
        );

        assertThrows(
                InvalidPurchaseSuggestionException.class,
                () -> inputFactory.create(
                        "   ",
                        "Valid description."
                )
        );

        assertThrows(
                InvalidPurchaseSuggestionException.class,
                () -> inputFactory.create(
                        "Valid title",
                        null
                )
        );

        assertThrows(
                InvalidPurchaseSuggestionException.class,
                () -> inputFactory.create(
                        "Valid title",
                        "   "
                )
        );
    }

    private BookTitle createTitle(
            String title,
            boolean active
    ) {
        BookTitle bookTitle = new BookTitle(
                title,
                "Integration Test Author"
        );

        bookTitle.setActive(active);

        return bookTitleRepository.saveAndFlush(
                bookTitle
        );
    }

    private String uniqueToken() {
        return UUID.randomUUID()
                .toString()
                .replace("-", "");
    }
}
