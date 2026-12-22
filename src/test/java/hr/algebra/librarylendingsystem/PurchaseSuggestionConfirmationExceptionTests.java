package hr.algebra.librarylendingsystem;

import hr.algebra.librarylendingsystem.domain.AiProcessingStatus;
import hr.algebra.librarylendingsystem.domain.AiSuggestionResult;
import hr.algebra.librarylendingsystem.domain.PurchaseSuggestion;
import hr.algebra.librarylendingsystem.repository.AiSuggestionResultRepository;
import hr.algebra.librarylendingsystem.repository.BookTitleRepository;
import hr.algebra.librarylendingsystem.repository.CategoryRepository;
import hr.algebra.librarylendingsystem.service.PurchaseSuggestionConfirmationResolver;
import hr.algebra.librarylendingsystem.service.exception.InvalidPurchaseSuggestionConfirmationException;
import hr.algebra.librarylendingsystem.service.exception.InvalidPurchaseSuggestionException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PurchaseSuggestionConfirmationExceptionTests {

    private static final Long SUGGESTION_ID = 10L;
    private static final Long ANALYSIS_ID = 101L;

    private AiSuggestionResultRepository aiResultRepository;
    private CategoryRepository categoryRepository;
    private BookTitleRepository bookTitleRepository;

    private PurchaseSuggestionConfirmationResolver resolver;

    @BeforeEach
    void setUp() {
        aiResultRepository =
                mock(AiSuggestionResultRepository.class);

        categoryRepository =
                mock(CategoryRepository.class);

        bookTitleRepository =
                mock(BookTitleRepository.class);

        resolver = new PurchaseSuggestionConfirmationResolver(
                aiResultRepository,
                categoryRepository,
                bookTitleRepository
        );
    }

    @Test
    void invalidSuggestionIdentifierRemainsStructuralValidation() {
        for (Long invalidId : new Long[]{null, 0L, -1L}) {
            assertThrowsExactly(
                    InvalidPurchaseSuggestionException.class,
                    () -> resolver.resolve(
                            invalidId,
                            null,
                            List.of(),
                            List.of()
                    )
            );
        }

        verifyNoInteractions(
                aiResultRepository,
                categoryRepository,
                bookTitleRepository
        );
    }

    @Test
    void invalidAnalysisIdentifierRemainsStructuralValidation() {
        for (Long invalidId : List.of(0L, -1L)) {
            assertStructuralFailure(
                    invalidId,
                    List.of(),
                    List.of()
            );
        }

        verifyNoInteractions(
                aiResultRepository,
                categoryRepository,
                bookTitleRepository
        );
    }

    @Test
    void missingCategoryCollectionRemainsStructuralValidation() {
        assertStructuralFailure(
                null,
                null,
                List.of()
        );
    }

    @Test
    void missingDuplicateCollectionRemainsStructuralValidation() {
        assertStructuralFailure(
                null,
                List.of(),
                null
        );
    }

    @Test
    void blankOrNullCategoryCodeRemainsStructuralValidation() {
        assertStructuralFailure(
                null,
                List.of("   "),
                List.of()
        );

        assertStructuralFailure(
                null,
                Arrays.asList((String) null),
                List.of()
        );
    }

    @Test
    void oversizedCategoryCodeRemainsStructuralValidation() {
        assertStructuralFailure(
                null,
                List.of("A".repeat(51)),
                List.of()
        );
    }

    @Test
    void invalidDuplicateIdentifierRemainsStructuralValidation() {
        for (Long invalidId : new Long[]{null, 0L, -1L}) {
            assertStructuralFailure(
                    null,
                    List.of(),
                    Arrays.asList(invalidId)
            );
        }
    }

    @Test
    void repeatedCategoriesAreBusinessConfirmationFailure() {
        assertConfirmationFailure(
                null,
                List.of(
                        "TECHNOLOGY_COMPUTING",
                        "  TECHNOLOGY_COMPUTING  "
                ),
                List.of(),
                "Confirmed categories must not contain duplicates."
        );

        verifyNoInteractions(
                aiResultRepository,
                categoryRepository,
                bookTitleRepository
        );
    }

    @Test
    void repeatedDuplicateIdentifiersAreBusinessConfirmationFailure() {
        assertConfirmationFailure(
                null,
                List.of(),
                List.of(42L, 42L),
                "Confirmed duplicate titles must not contain repeated IDs."
        );
    }

    @Test
    void missingAnalysisIsBusinessConfirmationFailure() {
        when(aiResultRepository.findById(ANALYSIS_ID))
                .thenReturn(Optional.empty());

        assertConfirmationFailure(
                ANALYSIS_ID,
                List.of(),
                List.of(),
                "The selected AI analysis is unavailable."
        );
    }

    @Test
    void foreignAnalysisIsBusinessConfirmationFailure() {
        AiSuggestionResult analysis =
                mock(AiSuggestionResult.class);

        PurchaseSuggestion foreignSuggestion =
                mock(PurchaseSuggestion.class);

        when(foreignSuggestion.getId())
                .thenReturn(11L);

        when(analysis.getPurchaseSuggestion())
                .thenReturn(foreignSuggestion);

        when(aiResultRepository.findById(ANALYSIS_ID))
                .thenReturn(Optional.of(analysis));

        assertConfirmationFailure(
                ANALYSIS_ID,
                List.of(),
                List.of(),
                "The selected AI analysis is unavailable."
        );
    }

    @Test
    void pendingAnalysisIsBusinessConfirmationFailure() {
        stubAnalysis(AiProcessingStatus.PENDING);

        assertConfirmationFailure(
                ANALYSIS_ID,
                List.of(),
                List.of(),
                "Only completed AI analyses can be confirmed."
        );
    }

    @Test
    void failedAnalysisIsBusinessConfirmationFailure() {
        stubAnalysis(AiProcessingStatus.FAILED);

        assertConfirmationFailure(
                ANALYSIS_ID,
                List.of(),
                List.of(),
                "Only completed AI analyses can be confirmed."
        );
    }

    @Test
    void unrecommendedDuplicateIsBusinessConfirmationFailure() {
        AiSuggestionResult analysis =
                stubAnalysis(AiProcessingStatus.COMPLETED);

        when(analysis.getDuplicateCandidates())
                .thenReturn(
                        List.of(
                                Map.of("titleId", 42L)
                        )
                );

        assertConfirmationFailure(
                ANALYSIS_ID,
                List.of(),
                List.of(43L),
                "Confirmed duplicate titles must belong to "
                        + "the selected AI analysis."
        );

        verifyNoInteractions(bookTitleRepository);
    }

    @Test
    void unknownCategoryIsBusinessConfirmationFailure() {
        when(categoryRepository.findAll())
                .thenReturn(List.of());

        assertConfirmationFailure(
                null,
                List.of("UNKNOWN_CATEGORY"),
                List.of(),
                "A confirmed category is no longer available."
        );
    }

    @Test
    void missingCatalogTitleIsBusinessConfirmationFailure() {
        when(bookTitleRepository.findAllById(List.of(42L)))
                .thenReturn(List.of());

        assertConfirmationFailure(
                null,
                List.of(),
                List.of(42L),
                "A confirmed duplicate title is no longer available."
        );
    }

    @Test
    void deletedRecommendedTitleIsBusinessConfirmationFailure() {
        AiSuggestionResult analysis =
                stubAnalysis(AiProcessingStatus.COMPLETED);

        when(analysis.getDuplicateCandidates())
                .thenReturn(
                        List.of(
                                Map.of("titleId", 42L)
                        )
                );

        when(bookTitleRepository.findAllById(List.of(42L)))
                .thenReturn(List.of());

        assertConfirmationFailure(
                ANALYSIS_ID,
                List.of(),
                List.of(42L),
                "A confirmed duplicate title is no longer available."
        );
    }

    @Test
    void unusableStoredRecommendationIsBusinessConfirmationFailure() {
        AiSuggestionResult analysis =
                stubAnalysis(AiProcessingStatus.COMPLETED);

        when(analysis.getDuplicateCandidates())
                .thenReturn(
                        List.of(
                                Map.of("titleId", 42.5)
                        )
                );

        assertConfirmationFailure(
                ANALYSIS_ID,
                List.of(),
                List.of(42L),
                "The selected AI analysis contains invalid duplicate "
                        + "recommendation data. Select another completed "
                        + "analysis or continue with a manual review."
        );
    }

    @Test
    void businessConfirmationExceptionRetainsMvcCompatibility() {
        InvalidPurchaseSuggestionException exception =
                new InvalidPurchaseSuggestionConfirmationException(
                        "Invalid confirmation selections."
                );

        assertInstanceOf(
                InvalidPurchaseSuggestionException.class,
                exception
        );

        assertEquals(
                "Invalid confirmation selections.",
                exception.getMessage()
        );
    }

    private AiSuggestionResult stubAnalysis(
            AiProcessingStatus status
    ) {
        PurchaseSuggestion suggestion =
                mock(PurchaseSuggestion.class);

        AiSuggestionResult analysis =
                mock(AiSuggestionResult.class);

        when(suggestion.getId())
                .thenReturn(SUGGESTION_ID);

        when(analysis.getPurchaseSuggestion())
                .thenReturn(suggestion);

        when(analysis.getProcessingStatus())
                .thenReturn(status);

        when(aiResultRepository.findById(ANALYSIS_ID))
                .thenReturn(Optional.of(analysis));

        return analysis;
    }

    private void assertStructuralFailure(
            Long analysisId,
            List<String> categories,
            List<Long> duplicateTitleIds
    ) {
        assertThrowsExactly(
                InvalidPurchaseSuggestionException.class,
                () -> resolver.resolve(
                        SUGGESTION_ID,
                        analysisId,
                        categories,
                        duplicateTitleIds
                )
        );
    }

    private void assertConfirmationFailure(
            Long analysisId,
            List<String> categories,
            List<Long> duplicateTitleIds,
            String expectedMessage
    ) {
        InvalidPurchaseSuggestionConfirmationException exception =
                assertThrowsExactly(
                        InvalidPurchaseSuggestionConfirmationException.class,
                        () -> resolver.resolve(
                                SUGGESTION_ID,
                                analysisId,
                                categories,
                                duplicateTitleIds
                        )
                );

        assertEquals(
                expectedMessage,
                exception.getMessage()
        );
    }
}