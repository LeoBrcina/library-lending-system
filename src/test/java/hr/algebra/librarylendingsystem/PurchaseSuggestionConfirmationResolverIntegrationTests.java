package hr.algebra.librarylendingsystem;

import hr.algebra.librarylendingsystem.domain.AiProcessingStatus;
import hr.algebra.librarylendingsystem.domain.AiSuggestionResult;
import hr.algebra.librarylendingsystem.domain.AppUser;
import hr.algebra.librarylendingsystem.domain.BookTitle;
import hr.algebra.librarylendingsystem.domain.Category;
import hr.algebra.librarylendingsystem.domain.PurchaseSuggestion;
import hr.algebra.librarylendingsystem.domain.PurchaseSuggestionStatus;
import hr.algebra.librarylendingsystem.repository.AiSuggestionResultRepository;
import hr.algebra.librarylendingsystem.repository.AppUserRepository;
import hr.algebra.librarylendingsystem.repository.BookTitleRepository;
import hr.algebra.librarylendingsystem.repository.CategoryRepository;
import hr.algebra.librarylendingsystem.repository.PurchaseSuggestionRepository;
import hr.algebra.librarylendingsystem.service.PurchaseSuggestionConfirmationResolver;
import hr.algebra.librarylendingsystem.service.dto.PurchaseSuggestionConfirmation;
import hr.algebra.librarylendingsystem.service.exception.InvalidPurchaseSuggestionException;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class PurchaseSuggestionConfirmationResolverIntegrationTests {

    @Autowired
    private PurchaseSuggestionConfirmationResolver resolver;

    @Autowired
    private PurchaseSuggestionRepository suggestionRepository;

    @Autowired
    private AiSuggestionResultRepository aiResultRepository;

    @Autowired
    private AppUserRepository userRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private BookTitleRepository bookTitleRepository;

    @Autowired
    private EntityManager entityManager;

    private AppUser member;

    private PurchaseSuggestion suggestion;

    private Category suggestedCategory;

    private Category alternativeCategory;

    private BookTitle suggestedDuplicate;

    private BookTitle alternativeTitle;

    @BeforeEach
    void setUp() {
        member = userRepository.saveAndFlush(
                new AppUser(
                        "confirmation-resolver-"
                                + UUID.randomUUID()
                                + "@library.test",
                        "test-password-hash",
                        "Confirmation",
                        "Member"
                )
        );

        suggestion = createSuggestion();

        suggestedCategory = createCategory(
                "Suggested Subject"
        );

        alternativeCategory = createCategory(
                "Alternative Subject"
        );

        suggestedDuplicate = bookTitleRepository.saveAndFlush(
                new BookTitle(
                        "Clean Code",
                        "Robert Martin"
                )
        );

        alternativeTitle = bookTitleRepository.saveAndFlush(
                new BookTitle(
                        "Design Patterns",
                        "Erich Gamma"
                )
        );
    }

    @Test
    void shouldResolveEmptyManualConfirmation() {
        PurchaseSuggestionConfirmation result =
                resolve(null, List.of(), List.of());

        assertNull(result.reviewedAiResultId());
        assertTrue(result.confirmedCategories().isEmpty());
        assertTrue(result.confirmedDuplicates().isEmpty());
    }

    @Test
    void shouldResolveManualSelectionsUsingCatalogData() {
        PurchaseSuggestionConfirmation result = resolve(
                null,
                List.of(
                        alternativeCategory.getCode(),
                        suggestedCategory.getCode()
                ),
                List.of(
                        alternativeTitle.getId(),
                        suggestedDuplicate.getId()
                )
        );

        assertNull(result.reviewedAiResultId());

        assertEquals(
                List.of(
                        categorySnapshot(alternativeCategory),
                        categorySnapshot(suggestedCategory)
                ),
                result.confirmedCategories()
        );

        assertEquals(
                List.of(
                        duplicateSnapshot(alternativeTitle),
                        duplicateSnapshot(suggestedDuplicate)
                ),
                result.confirmedDuplicates()
        );
    }

    @Test
    void shouldAllowAlternativeCategoryForCompletedAnalysis() {
        AiSuggestionResult analysis =
                createCompletedAnalysis(suggestion);

        PurchaseSuggestionConfirmation result = resolve(
                analysis.getId(),
                List.of(alternativeCategory.getCode()),
                List.of(suggestedDuplicate.getId())
        );

        assertEquals(
                analysis.getId(),
                result.reviewedAiResultId()
        );

        assertEquals(
                List.of(categorySnapshot(alternativeCategory)),
                result.confirmedCategories()
        );

        assertEquals(
                List.of(duplicateSnapshot(suggestedDuplicate)),
                result.confirmedDuplicates()
        );
    }

    @Test
    void shouldAllowReviewerToDismissAllRecommendations() {
        AiSuggestionResult analysis =
                createCompletedAnalysis(suggestion);

        PurchaseSuggestionConfirmation result = resolve(
                analysis.getId(),
                List.of(),
                List.of()
        );

        assertEquals(
                analysis.getId(),
                result.reviewedAiResultId()
        );

        assertTrue(result.confirmedCategories().isEmpty());
        assertTrue(result.confirmedDuplicates().isEmpty());
    }

    @Test
    void shouldAllowSelectingAnEarlierCompletedAttempt() {
        AiSuggestionResult first =
                createCompletedAnalysis(suggestion);

        AiSuggestionResult second =
                createCompletedAnalysis(suggestion);

        PurchaseSuggestionConfirmation result = resolve(
                first.getId(),
                List.of(suggestedCategory.getCode()),
                List.of(suggestedDuplicate.getId())
        );

        assertEquals(
                first.getId(),
                result.reviewedAiResultId()
        );

        assertNotEquals(
                second.getId(),
                result.reviewedAiResultId()
        );
    }

    @Test
    void shouldNotModifySuggestionOrOriginalAiRecommendations() {
        AiSuggestionResult analysis =
                createCompletedAnalysis(suggestion);

        resolve(
                analysis.getId(),
                List.of(alternativeCategory.getCode()),
                List.of()
        );

        entityManager.flush();
        entityManager.clear();

        PurchaseSuggestion savedSuggestion =
                suggestionRepository
                        .findById(suggestion.getId())
                        .orElseThrow();

        AiSuggestionResult savedAnalysis =
                aiResultRepository
                        .findById(analysis.getId())
                        .orElseThrow();

        assertEquals(
                PurchaseSuggestionStatus.PENDING,
                savedSuggestion.getStatus()
        );

        assertNull(savedSuggestion.getReviewedAiResultId());
        assertNull(savedSuggestion.getConfirmedCategories());
        assertNull(savedSuggestion.getConfirmedDuplicates());

        assertEquals(
                suggestedCategory.getCode(),
                savedAnalysis.getSuggestedCategories()
                        .getFirst()
                        .get("code")
        );

        assertEquals(
                1,
                savedAnalysis.getDuplicateCandidates().size()
        );
    }

    @Test
    void shouldRejectMissingAnalysis() {
        assertInvalid(
                Long.MAX_VALUE,
                List.of(),
                List.of()
        );
    }

    @Test
    void shouldRejectAnalysisFromAnotherSuggestion() {
        PurchaseSuggestion anotherSuggestion =
                createSuggestion();

        AiSuggestionResult foreignAnalysis =
                createCompletedAnalysis(anotherSuggestion);

        assertInvalid(
                foreignAnalysis.getId(),
                List.of(),
                List.of()
        );
    }

    @Test
    void shouldRejectPendingAnalysis() {
        AiSuggestionResult analysis =
                aiResultRepository.saveAndFlush(
                        new AiSuggestionResult(suggestion)
                );

        assertInvalid(
                analysis.getId(),
                List.of(),
                List.of()
        );
    }

    @Test
    void shouldRejectFailedAnalysis() {
        AiSuggestionResult analysis =
                new AiSuggestionResult(suggestion);

        analysis.setProcessingStatus(
                AiProcessingStatus.FAILED
        );

        aiResultRepository.saveAndFlush(analysis);

        assertInvalid(
                analysis.getId(),
                List.of(),
                List.of()
        );
    }

    @Test
    void shouldRejectNonPositiveAnalysisId() {
        assertInvalid(
                0L,
                List.of(),
                List.of()
        );
    }

    @Test
    void shouldRejectMissingCategoryCollection() {
        assertInvalid(
                null,
                null,
                List.of()
        );
    }

    @Test
    void shouldRejectMissingDuplicateCollection() {
        assertInvalid(
                null,
                List.of(),
                null
        );
    }

    @Test
    void shouldRejectBlankCategoryCode() {
        assertInvalid(
                null,
                List.of("   "),
                List.of()
        );
    }

    @Test
    void shouldRejectRepeatedCategoryCodesAfterNormalization() {
        String code = suggestedCategory.getCode();

        assertInvalid(
                null,
                List.of(
                        code,
                        "  " + code + "  "
                ),
                List.of()
        );
    }

    @Test
    void shouldRejectUnknownCategoryCode() {
        assertInvalid(
                null,
                List.of("NONEXISTENT_CATEGORY"),
                List.of()
        );
    }

    @Test
    void shouldRejectOversizedCategoryCode() {
        assertInvalid(
                null,
                List.of("A".repeat(51)),
                List.of()
        );
    }

    @Test
    void shouldRejectNonPositiveDuplicateTitleId() {
        assertInvalid(
                null,
                List.of(),
                List.of(0L)
        );
    }

    @Test
    void shouldRejectRepeatedDuplicateTitleIds() {
        assertInvalid(
                null,
                List.of(),
                List.of(
                        suggestedDuplicate.getId(),
                        suggestedDuplicate.getId()
                )
        );
    }

    @Test
    void shouldRejectDuplicateNotRecommendedBySelectedAnalysis() {
        AiSuggestionResult analysis =
                createCompletedAnalysis(suggestion);

        assertInvalid(
                analysis.getId(),
                List.of(),
                List.of(alternativeTitle.getId())
        );
    }

    @Test
    void shouldRejectDuplicateTitleDeletedAfterAnalysis() {
        AiSuggestionResult analysis =
                createCompletedAnalysis(suggestion);

        Long deletedTitleId =
                suggestedDuplicate.getId();

        bookTitleRepository.delete(suggestedDuplicate);
        bookTitleRepository.flush();

        entityManager.clear();

        assertInvalid(
                analysis.getId(),
                List.of(),
                List.of(deletedTitleId)
        );
    }

    @Test
    void shouldAllowConfirmationOfInactiveCatalogTitle() {
        suggestedDuplicate.setActive(false);

        bookTitleRepository.saveAndFlush(
                suggestedDuplicate
        );

        AiSuggestionResult analysis =
                createCompletedAnalysis(suggestion);

        PurchaseSuggestionConfirmation result = resolve(
                analysis.getId(),
                List.of(),
                List.of(suggestedDuplicate.getId())
        );

        assertEquals(
                List.of(duplicateSnapshot(suggestedDuplicate)),
                result.confirmedDuplicates()
        );
    }

    @Test
    void shouldRejectFractionalStoredDuplicateIdentifier() {
        AiSuggestionResult analysis =
                createCompletedAnalysis(suggestion);

        analysis.setDuplicateCandidates(
                List.of(
                        Map.of(
                                "titleId", 42.5,
                                "title", "Invalid Title",
                                "similarity", 0.95
                        )
                )
        );

        aiResultRepository.saveAndFlush(analysis);

        entityManager.clear();

        assertInvalid(
                analysis.getId(),
                List.of(),
                List.of(suggestedDuplicate.getId())
        );
    }

    @Test
    void shouldRejectDuplicateConfirmationWithoutCandidates() {
        AiSuggestionResult analysis =
                createCompletedAnalysis(suggestion);

        analysis.setDuplicateCandidates(null);

        aiResultRepository.saveAndFlush(analysis);

        assertInvalid(
                analysis.getId(),
                List.of(),
                List.of(suggestedDuplicate.getId())
        );
    }

    @Test
    void shouldReturnImmutableConfirmationSnapshots() {
        PurchaseSuggestionConfirmation result = resolve(
                null,
                List.of(suggestedCategory.getCode()),
                List.of(suggestedDuplicate.getId())
        );

        assertThrows(
                UnsupportedOperationException.class,
                () -> result.confirmedCategories()
                        .add(Map.of("code", "OTHER"))
        );

        assertThrows(
                UnsupportedOperationException.class,
                () -> result.confirmedCategories()
                        .getFirst()
                        .put("name", "Changed Category")
        );

        assertThrows(
                UnsupportedOperationException.class,
                () -> result.confirmedDuplicates()
                        .clear()
        );

        assertThrows(
                UnsupportedOperationException.class,
                () -> result.confirmedDuplicates()
                        .getFirst()
                        .put("title", "Changed Title")
        );
    }

    @Test
    void shouldRejectInvalidSuggestionIdentifier() {
        assertThrows(
                InvalidPurchaseSuggestionException.class,
                () -> resolver.resolve(
                        0L,
                        null,
                        List.of(),
                        List.of()
                )
        );
    }

    private PurchaseSuggestionConfirmation resolve(
            Long analysisId,
            List<String> categoryCodes,
            List<Long> duplicateTitleIds
    ) {
        return resolver.resolve(
                suggestion.getId(),
                analysisId,
                categoryCodes,
                duplicateTitleIds
        );
    }

    private void assertInvalid(
            Long analysisId,
            List<String> categoryCodes,
            List<Long> duplicateTitleIds
    ) {
        assertThrows(
                InvalidPurchaseSuggestionException.class,
                () -> resolve(
                        analysisId,
                        categoryCodes,
                        duplicateTitleIds
                )
        );
    }

    private PurchaseSuggestion createSuggestion() {
        return suggestionRepository.saveAndFlush(
                new PurchaseSuggestion(
                        member,
                        "Clean Code",
                        "A book about software development."
                )
        );
    }

    private Category createCategory(String name) {
        return categoryRepository.saveAndFlush(
                new Category(
                        "CONFIRM-" + UUID.randomUUID(),
                        name
                )
        );
    }

    private AiSuggestionResult createCompletedAnalysis(
            PurchaseSuggestion owner
    ) {
        AiSuggestionResult analysis =
                new AiSuggestionResult(owner);

        analysis.setProcessingStatus(
                AiProcessingStatus.COMPLETED
        );

        analysis.setSuggestedCategories(
                List.of(
                        Map.of(
                                "code", suggestedCategory.getCode(),
                                "name", "Historical Category Name",
                                "confidence", 0.90
                        )
                )
        );

        analysis.setDuplicateCandidates(
                List.of(
                        Map.of(
                                "titleId", suggestedDuplicate.getId(),
                                "title", "Historical Book Title",
                                "similarity", 0.95,
                                "reason", "Matching subject and title."
                        )
                )
        );

        return aiResultRepository.saveAndFlush(analysis);
    }

    private Map<String, Object> categorySnapshot(
            Category category
    ) {
        return Map.of(
                "code", category.getCode(),
                "name", category.getName()
        );
    }

    private Map<String, Object> duplicateSnapshot(
            BookTitle title
    ) {
        return Map.of(
                "titleId", title.getId(),
                "title", title.getTitle()
        );
    }
}