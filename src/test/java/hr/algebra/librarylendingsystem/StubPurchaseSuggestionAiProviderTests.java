package hr.algebra.librarylendingsystem;

import hr.algebra.librarylendingsystem.service.ai
        .PurchaseSuggestionAnalysisInput;
import hr.algebra.librarylendingsystem.service.ai
        .PurchaseSuggestionAnalysisInput.CatalogCandidate;
import hr.algebra.librarylendingsystem.service.ai
        .PurchaseSuggestionAnalysisInput.CategoryCandidate;
import hr.algebra.librarylendingsystem.service.ai
        .PurchaseSuggestionAnalysisOutput;
import hr.algebra.librarylendingsystem.service.ai
        .PurchaseSuggestionAnalysisOutput.CategoryRecommendation;
import hr.algebra.librarylendingsystem.service.ai
        .PurchaseSuggestionAnalysisOutput.DuplicateRecommendation;
import hr.algebra.librarylendingsystem.service.ai
        .StubPurchaseSuggestionAiProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.LongStream;

import static org.junit.jupiter.api.Assertions.*;

class StubPurchaseSuggestionAiProviderTests {

    private StubPurchaseSuggestionAiProvider provider;

    @BeforeEach
    void setUp() {
        provider = new StubPurchaseSuggestionAiProvider();
    }

    @Test
    void shouldRecommendTechnologyCategoryForProgrammingBook() {
        PurchaseSuggestionAnalysisInput input =
                new PurchaseSuggestionAnalysisInput(
                        "Clean Code",
                        "A Java programming and software development book.",
                        List.of(
                                category(
                                        "TECHNOLOGY_COMPUTING",
                                        "Technology & Computing"
                                ),
                                category(
                                        "HISTORY",
                                        "History"
                                )
                        ),
                        List.of()
                );

        PurchaseSuggestionAnalysisOutput result =
                provider.analyze(input);

        assertEquals(
                1,
                result.suggestedCategories().size()
        );

        CategoryRecommendation recommendation =
                result.suggestedCategories().getFirst();

        assertEquals(
                "TECHNOLOGY_COMPUTING",
                recommendation.code()
        );

        assertEquals(
                0.90,
                recommendation.confidence(),
                0.0001
        );
    }

    @Test
    void shouldClassifyCroatianDescription() {
        PurchaseSuggestionAnalysisInput input =
                new PurchaseSuggestionAnalysisInput(
                        "Povijest čovječanstva",
                        "Knjiga o razvoju civilizacija i povijesti.",
                        List.of(
                                category(
                                        "HISTORY",
                                        "History"
                                ),
                                category(
                                        "SCIENCE",
                                        "Science"
                                )
                        ),
                        List.of()
                );

        PurchaseSuggestionAnalysisOutput result =
                provider.analyze(input);

        assertEquals(
                1,
                result.suggestedCategories().size()
        );

        assertEquals(
                "HISTORY",
                result.suggestedCategories()
                        .getFirst()
                        .code()
        );
    }

    @Test
    void shouldOnlyRecommendAllowedCategories() {
        PurchaseSuggestionAnalysisInput input =
                new PurchaseSuggestionAnalysisInput(
                        "Java Programming",
                        "A book about software and databases.",
                        List.of(
                                category(
                                        "HISTORY",
                                        "History"
                                )
                        ),
                        List.of()
                );

        PurchaseSuggestionAnalysisOutput result =
                provider.analyze(input);

        assertTrue(
                result.suggestedCategories().isEmpty()
        );
    }

    @Test
    void shouldReturnNoRecommendationsWhenTextDoesNotMatch() {
        PurchaseSuggestionAnalysisInput input =
                new PurchaseSuggestionAnalysisInput(
                        "An Unknown Book",
                        "Please consider adding this.",
                        List.of(
                                category(
                                        "TECHNOLOGY_COMPUTING",
                                        "Technology & Computing"
                                ),
                                category(
                                        "SCIENCE",
                                        "Science"
                                )
                        ),
                        List.of(
                                catalog(
                                        1L,
                                        "Clean Code"
                                )
                        )
                );

        PurchaseSuggestionAnalysisOutput result =
                provider.analyze(input);

        assertTrue(
                result.suggestedCategories().isEmpty()
        );

        assertTrue(
                result.duplicateCandidates().isEmpty()
        );
    }

    @Test
    void shouldIdentifyExactTitleAfterNormalization() {
        PurchaseSuggestionAnalysisInput input =
                new PurchaseSuggestionAnalysisInput(
                        "  CLEAN-CODE!  ",
                        "A book about readable software.",
                        List.of(),
                        List.of(
                                catalog(42L, "Clean Code"),
                                catalog(43L, "Dune")
                        )
                );

        PurchaseSuggestionAnalysisOutput result =
                provider.analyze(input);

        assertEquals(
                1,
                result.duplicateCandidates().size()
        );

        DuplicateRecommendation duplicate =
                result.duplicateCandidates().getFirst();

        assertEquals(42L, duplicate.titleId());

        assertEquals(
                1.0,
                duplicate.similarity(),
                0.0001
        );

        assertEquals(
                "Normalized titles match.",
                duplicate.reason()
        );
    }

    @Test
    void shouldNormalizeCroatianAccentsWhenMatchingTitles() {
        PurchaseSuggestionAnalysisInput input =
                new PurchaseSuggestionAnalysisInput(
                        "Povijest covjecanstva",
                        "Please add this book.",
                        List.of(),
                        List.of(
                                catalog(
                                        10L,
                                        "Povijest čovječanstva"
                                )
                        )
                );

        PurchaseSuggestionAnalysisOutput result =
                provider.analyze(input);

        assertEquals(
                1,
                result.duplicateCandidates().size()
        );

        assertEquals(
                10L,
                result.duplicateCandidates()
                        .getFirst()
                        .titleId()
        );

        assertEquals(
                1.0,
                result.duplicateCandidates()
                        .getFirst()
                        .similarity(),
                0.0001
        );
    }

    @Test
    void shouldIdentifySimilarTitleUsingWordOverlap() {
        PurchaseSuggestionAnalysisInput input =
                new PurchaseSuggestionAnalysisInput(
                        "Clean Code",
                        "Please add this book.",
                        List.of(),
                        List.of(
                                catalog(
                                        15L,
                                        "Clean Code Handbook"
                                )
                        )
                );

        PurchaseSuggestionAnalysisOutput result =
                provider.analyze(input);

        assertEquals(
                1,
                result.duplicateCandidates().size()
        );

        DuplicateRecommendation duplicate =
                result.duplicateCandidates().getFirst();

        assertEquals(15L, duplicate.titleId());

        assertEquals(
                2.0 / 3.0,
                duplicate.similarity(),
                0.0001
        );

        assertEquals(
                "Titles share several words.",
                duplicate.reason()
        );
    }

    @Test
    void shouldNotFlagTitlesSharingOnlyOneWord() {
        PurchaseSuggestionAnalysisInput input =
                new PurchaseSuggestionAnalysisInput(
                        "Clean Code",
                        "Please add this book.",
                        List.of(),
                        List.of(
                                catalog(
                                        16L,
                                        "Code Complete"
                                )
                        )
                );

        PurchaseSuggestionAnalysisOutput result =
                provider.analyze(input);

        assertTrue(
                result.duplicateCandidates().isEmpty()
        );
    }

    @Test
    void shouldReturnDeterministicResultsInStableOrder() {
        PurchaseSuggestionAnalysisInput input =
                new PurchaseSuggestionAnalysisInput(
                        "Clean Code",
                        "A software programming book.",
                        List.of(
                                category(
                                        "TECHNOLOGY_COMPUTING",
                                        "Technology & Computing"
                                )
                        ),
                        List.of(
                                catalog(30L, "Clean Code"),
                                catalog(10L, "Clean Code"),
                                catalog(20L, "Clean Code Handbook")
                        )
                );

        PurchaseSuggestionAnalysisOutput first =
                provider.analyze(input);

        PurchaseSuggestionAnalysisOutput second =
                provider.analyze(input);

        assertEquals(first, second);

        assertEquals(
                List.of(10L, 30L, 20L),
                first.duplicateCandidates()
                        .stream()
                        .map(DuplicateRecommendation::titleId)
                        .toList()
        );
    }

    @Test
    void shouldLimitCategoryRecommendationsToThree() {
        PurchaseSuggestionAnalysisInput input =
                new PurchaseSuggestionAnalysisInput(
                        "An Interdisciplinary Book",
                        "Java astronomy history biography philosophy.",
                        List.of(
                                category(
                                        "TECHNOLOGY_COMPUTING",
                                        "Technology & Computing"
                                ),
                                category(
                                        "SCIENCE",
                                        "Science"
                                ),
                                category(
                                        "HISTORY",
                                        "History"
                                ),
                                category(
                                        "BIOGRAPHY_MEMOIR",
                                        "Biography & Memoir"
                                ),
                                category(
                                        "PHILOSOPHY",
                                        "Philosophy"
                                )
                        ),
                        List.of()
                );

        PurchaseSuggestionAnalysisOutput result =
                provider.analyze(input);

        assertEquals(
                3,
                result.suggestedCategories().size()
        );

        assertEquals(
                List.of(
                        "BIOGRAPHY_MEMOIR",
                        "HISTORY",
                        "PHILOSOPHY"
                ),
                result.suggestedCategories()
                        .stream()
                        .map(CategoryRecommendation::code)
                        .toList()
        );
    }

    @Test
    void shouldLimitDuplicateCandidatesToFive() {
        List<CatalogCandidate> candidates =
                LongStream.rangeClosed(1, 8)
                        .mapToObj(id ->
                                catalog(id, "Clean Code")
                        )
                        .toList();

        PurchaseSuggestionAnalysisInput input =
                new PurchaseSuggestionAnalysisInput(
                        "Clean Code",
                        "Please add this book.",
                        List.of(),
                        candidates
                );

        PurchaseSuggestionAnalysisOutput result =
                provider.analyze(input);

        assertEquals(
                5,
                result.duplicateCandidates().size()
        );

        assertEquals(
                List.of(1L, 2L, 3L, 4L, 5L),
                result.duplicateCandidates()
                        .stream()
                        .map(DuplicateRecommendation::titleId)
                        .toList()
        );
    }

    @Test
    void shouldProtectInputAndOutputCollectionsFromModification() {
        List<CategoryCandidate> categories =
                new ArrayList<>();

        categories.add(
                category(
                        "TECHNOLOGY_COMPUTING",
                        "Technology & Computing"
                )
        );

        PurchaseSuggestionAnalysisInput input =
                new PurchaseSuggestionAnalysisInput(
                        "Java Programming",
                        "A book about software.",
                        categories,
                        List.of()
                );

        categories.clear();

        assertEquals(
                1,
                input.allowedCategories().size()
        );

        assertThrows(
                UnsupportedOperationException.class,
                () -> input.allowedCategories().clear()
        );

        PurchaseSuggestionAnalysisOutput output =
                provider.analyze(input);

        assertEquals(
                1,
                output.suggestedCategories().size()
        );

        assertThrows(
                UnsupportedOperationException.class,
                () -> output.suggestedCategories().clear()
        );
    }

    private CategoryCandidate category(
            String code,
            String name
    ) {
        return new CategoryCandidate(code, name);
    }

    private CatalogCandidate catalog(
            Long titleId,
            String title
    ) {
        return new CatalogCandidate(
                titleId,
                title,
                "Test Author",
                null
        );
    }
}
