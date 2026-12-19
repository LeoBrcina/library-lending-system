package hr.algebra.librarylendingsystem;

import hr.algebra.librarylendingsystem.domain.AiProcessingStatus;
import hr.algebra.librarylendingsystem.domain.AiSuggestionResult;
import hr.algebra.librarylendingsystem.domain.AppUser;
import hr.algebra.librarylendingsystem.domain.PurchaseSuggestion;
import hr.algebra.librarylendingsystem.domain.PurchaseSuggestionStatus;
import hr.algebra.librarylendingsystem.repository.AiSuggestionResultRepository;
import hr.algebra.librarylendingsystem.repository.AppUserRepository;
import hr.algebra.librarylendingsystem.repository.PurchaseSuggestionRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class PurchaseSuggestionConfirmationPersistenceTests {

    @Autowired
    private AppUserRepository appUserRepository;

    @Autowired
    private PurchaseSuggestionRepository suggestionRepository;

    @Autowired
    private AiSuggestionResultRepository aiResultRepository;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private AppUser member;

    private AppUser reviewer;

    private PurchaseSuggestion suggestion;

    @BeforeEach
    void setUp() {
        member = createUser();
        reviewer = createUser();
        suggestion = createSuggestion(member);
    }

    @Test
    void pendingSuggestionHasNoConfirmationData() {
        entityManager.clear();

        PurchaseSuggestion saved = reloadSuggestion();

        assertEquals(
                PurchaseSuggestionStatus.PENDING,
                saved.getStatus()
        );

        assertNull(saved.getReviewedAiResultId());
        assertNull(saved.getConfirmedCategories());
        assertNull(saved.getConfirmedDuplicates());
    }

    @Test
    void legacyApprovedReviewRemainsValid() {
        markReviewed(
                suggestion,
                PurchaseSuggestionStatus.APPROVED
        );

        suggestionRepository.saveAndFlush(suggestion);

        entityManager.clear();

        PurchaseSuggestion saved = reloadSuggestion();

        assertEquals(
                PurchaseSuggestionStatus.APPROVED,
                saved.getStatus()
        );

        assertNull(saved.getReviewedAiResultId());
        assertNull(saved.getConfirmedCategories());
        assertNull(saved.getConfirmedDuplicates());
    }

    @Test
    void legacyRejectedReviewRemainsValid() {
        markReviewed(
                suggestion,
                PurchaseSuggestionStatus.REJECTED
        );

        suggestionRepository.saveAndFlush(suggestion);

        entityManager.clear();

        PurchaseSuggestion saved = reloadSuggestion();

        assertEquals(
                PurchaseSuggestionStatus.REJECTED,
                saved.getStatus()
        );

        assertNull(saved.getReviewedAiResultId());
        assertNull(saved.getConfirmedCategories());
        assertNull(saved.getConfirmedDuplicates());
    }

    @Test
    void shouldPersistManualConfirmationWithoutAiAnalysis() {
        markReviewed(
                suggestion,
                PurchaseSuggestionStatus.APPROVED
        );

        suggestion.setConfirmedCategories(
                categorySnapshot()
        );

        suggestion.setConfirmedDuplicates(
                List.of()
        );

        suggestionRepository.saveAndFlush(suggestion);

        entityManager.clear();

        PurchaseSuggestion saved = reloadSuggestion();

        assertNull(saved.getReviewedAiResultId());

        assertEquals(
                categorySnapshot(),
                saved.getConfirmedCategories()
        );

        assertNotNull(saved.getConfirmedDuplicates());
        assertTrue(saved.getConfirmedDuplicates().isEmpty());
    }

    @Test
    void shouldPreserveExplicitlyEmptyConfirmationCollections() {
        markReviewed(
                suggestion,
                PurchaseSuggestionStatus.REJECTED
        );

        suggestion.setConfirmedCategories(List.of());
        suggestion.setConfirmedDuplicates(List.of());

        suggestionRepository.saveAndFlush(suggestion);

        entityManager.clear();

        PurchaseSuggestion saved = reloadSuggestion();

        assertNull(saved.getReviewedAiResultId());

        assertNotNull(saved.getConfirmedCategories());
        assertTrue(saved.getConfirmedCategories().isEmpty());

        assertNotNull(saved.getConfirmedDuplicates());
        assertTrue(saved.getConfirmedDuplicates().isEmpty());
    }

    @Test
    void shouldPersistConfirmationLinkedToOwnAiAnalysis() {
        AiSuggestionResult analysis =
                createCompletedAnalysis(suggestion);

        markReviewed(
                suggestion,
                PurchaseSuggestionStatus.APPROVED
        );

        suggestion.setReviewedAiResultId(
                analysis.getId()
        );

        suggestion.setConfirmedCategories(
                categorySnapshot()
        );

        suggestion.setConfirmedDuplicates(
                duplicateSnapshot()
        );

        suggestionRepository.saveAndFlush(suggestion);

        entityManager.clear();

        PurchaseSuggestion saved = reloadSuggestion();

        assertEquals(
                analysis.getId(),
                saved.getReviewedAiResultId()
        );

        assertEquals(
                reviewer.getId(),
                saved.getReviewedBy().getId()
        );

        assertNotNull(saved.getReviewedAt());

        assertEquals(
                categorySnapshot(),
                saved.getConfirmedCategories()
        );

        assertEquals(
                1,
                saved.getConfirmedDuplicates().size()
        );

        Map<String, Object> duplicate =
                saved.getConfirmedDuplicates().getFirst();

        assertEquals(
                42L,
                ((Number) duplicate.get("titleId")).longValue()
        );

        assertEquals(
                "Clean Code",
                duplicate.get("title")
        );
    }

    @Test
    void shouldRetainExactAnalysisAttemptConsideredByReviewer() {
        AiSuggestionResult first =
                createCompletedAnalysis(suggestion);

        AiSuggestionResult second =
                createCompletedAnalysis(suggestion);

        markReviewed(
                suggestion,
                PurchaseSuggestionStatus.REJECTED
        );

        suggestion.setReviewedAiResultId(first.getId());

        suggestion.setConfirmedCategories(
                categorySnapshot()
        );

        suggestion.setConfirmedDuplicates(
                duplicateSnapshot()
        );

        suggestionRepository.saveAndFlush(suggestion);

        entityManager.clear();

        PurchaseSuggestion saved = reloadSuggestion();

        assertEquals(
                first.getId(),
                saved.getReviewedAiResultId()
        );

        assertNotEquals(
                second.getId(),
                saved.getReviewedAiResultId()
        );

        assertEquals(
                2,
                aiResultRepository
                        .findByPurchaseSuggestion_IdOrderByCreatedAtDescIdDesc(
                                suggestion.getId()
                        )
                        .size()
        );
    }

    @Test
    void shouldPreserveOriginalAiRecommendationsAfterHumanConfirmation() {
        AiSuggestionResult analysis =
                createCompletedAnalysis(suggestion);

        markReviewed(
                suggestion,
                PurchaseSuggestionStatus.APPROVED
        );

        suggestion.setReviewedAiResultId(
                analysis.getId()
        );

        suggestion.setConfirmedCategories(
                List.of(
                        Map.of(
                                "code", "HUMAN_SELECTION",
                                "name", "Alternative Subject"
                        )
                )
        );

        suggestion.setConfirmedDuplicates(List.of());

        suggestionRepository.saveAndFlush(suggestion);

        entityManager.clear();

        AiSuggestionResult savedAnalysis =
                aiResultRepository
                        .findById(analysis.getId())
                        .orElseThrow();

        PurchaseSuggestion saved = reloadSuggestion();

        assertEquals(
                AiProcessingStatus.COMPLETED,
                savedAnalysis.getProcessingStatus()
        );

        assertEquals(
                "TECHNOLOGY",
                savedAnalysis.getSuggestedCategories()
                        .getFirst()
                        .get("code")
        );

        assertEquals(
                0.90,
                ((Number) savedAnalysis
                        .getSuggestedCategories()
                        .getFirst()
                        .get("confidence"))
                        .doubleValue(),
                0.0001
        );

        assertEquals(
                1,
                savedAnalysis.getDuplicateCandidates().size()
        );

        assertEquals(
                "HUMAN_SELECTION",
                saved.getConfirmedCategories()
                        .getFirst()
                        .get("code")
        );

        assertTrue(saved.getConfirmedDuplicates().isEmpty());
    }

    @Test
    void shouldRejectAnalysisBelongingToAnotherSuggestion() {
        PurchaseSuggestion anotherSuggestion =
                createSuggestion(member);

        AiSuggestionResult foreignAnalysis =
                createCompletedAnalysis(anotherSuggestion);

        markReviewed(
                suggestion,
                PurchaseSuggestionStatus.APPROVED
        );

        suggestion.setReviewedAiResultId(
                foreignAnalysis.getId()
        );

        suggestion.setConfirmedCategories(List.of());
        suggestion.setConfirmedDuplicates(List.of());

        assertThrows(
                DataIntegrityViolationException.class,
                () -> suggestionRepository.saveAndFlush(suggestion)
        );
    }

    @Test
    void shouldRejectNonexistentAnalysisReference() {
        markReviewed(
                suggestion,
                PurchaseSuggestionStatus.APPROVED
        );

        suggestion.setReviewedAiResultId(Long.MAX_VALUE);

        suggestion.setConfirmedCategories(List.of());
        suggestion.setConfirmedDuplicates(List.of());

        assertThrows(
                DataIntegrityViolationException.class,
                () -> suggestionRepository.saveAndFlush(suggestion)
        );
    }

    @Test
    void shouldRejectConfirmationOnPendingSuggestion() {
        suggestion.setConfirmedCategories(
                categorySnapshot()
        );

        suggestion.setConfirmedDuplicates(List.of());

        assertThrows(
                DataIntegrityViolationException.class,
                () -> suggestionRepository.saveAndFlush(suggestion)
        );
    }

    @Test
    void shouldRejectEmptyConfirmationOnPendingSuggestion() {
        suggestion.setConfirmedCategories(List.of());
        suggestion.setConfirmedDuplicates(List.of());

        assertThrows(
                DataIntegrityViolationException.class,
                () -> suggestionRepository.saveAndFlush(suggestion)
        );
    }

    @Test
    void shouldRejectAnalysisReferenceOnPendingSuggestion() {
        AiSuggestionResult analysis =
                createCompletedAnalysis(suggestion);

        suggestion.setReviewedAiResultId(
                analysis.getId()
        );

        assertThrows(
                DataIntegrityViolationException.class,
                () -> suggestionRepository.saveAndFlush(suggestion)
        );
    }

    @Test
    void shouldRejectConfirmationWithoutDuplicateCollection() {
        markReviewed(
                suggestion,
                PurchaseSuggestionStatus.APPROVED
        );

        suggestion.setConfirmedCategories(
                categorySnapshot()
        );

        assertThrows(
                DataIntegrityViolationException.class,
                () -> suggestionRepository.saveAndFlush(suggestion)
        );
    }

    @Test
    void shouldRejectConfirmationWithoutCategoryCollection() {
        markReviewed(
                suggestion,
                PurchaseSuggestionStatus.REJECTED
        );

        suggestion.setConfirmedDuplicates(
                duplicateSnapshot()
        );

        assertThrows(
                DataIntegrityViolationException.class,
                () -> suggestionRepository.saveAndFlush(suggestion)
        );
    }

    @Test
    void shouldRejectAnalysisReferenceWithoutConfirmationCollections() {
        AiSuggestionResult analysis =
                createCompletedAnalysis(suggestion);

        markReviewed(
                suggestion,
                PurchaseSuggestionStatus.APPROVED
        );

        suggestion.setReviewedAiResultId(
                analysis.getId()
        );

        assertThrows(
                DataIntegrityViolationException.class,
                () -> suggestionRepository.saveAndFlush(suggestion)
        );
    }

    @Test
    void shouldRejectNonArrayCategoryJson() {
        prepareEmptyManualConfirmation();

        assertThrows(
                DataIntegrityViolationException.class,
                () -> jdbcTemplate.update(
                        """
                        UPDATE purchasesuggestions
                        SET confirmedcategories =
                            CAST(? AS JSONB)
                        WHERE id = ?
                        """,
                        "{\"code\":\"TECHNOLOGY\"}",
                        suggestion.getId()
                )
        );
    }

    @Test
    void shouldRejectNonArrayDuplicateJson() {
        prepareEmptyManualConfirmation();

        assertThrows(
                DataIntegrityViolationException.class,
                () -> jdbcTemplate.update(
                        """
                        UPDATE purchasesuggestions
                        SET confirmedduplicates =
                            CAST(? AS JSONB)
                        WHERE id = ?
                        """,
                        "{\"titleId\":42}",
                        suggestion.getId()
                )
        );
    }

    @Test
    void shouldRejectJsonNullAsConfirmationCollection() {
        prepareEmptyManualConfirmation();

        assertThrows(
                DataIntegrityViolationException.class,
                () -> jdbcTemplate.update(
                        """
                        UPDATE purchasesuggestions
                        SET confirmedcategories =
                            CAST(? AS JSONB)
                        WHERE id = ?
                        """,
                        "null",
                        suggestion.getId()
                )
        );
    }

    @Test
    void shouldPreventDeletionOfAnalysisReferencedByFinalReview() {
        AiSuggestionResult analysis =
                createCompletedAnalysis(suggestion);

        markReviewed(
                suggestion,
                PurchaseSuggestionStatus.APPROVED
        );

        suggestion.setReviewedAiResultId(
                analysis.getId()
        );

        suggestion.setConfirmedCategories(
                categorySnapshot()
        );

        suggestion.setConfirmedDuplicates(List.of());

        suggestionRepository.saveAndFlush(suggestion);

        Long analysisId = analysis.getId();

        entityManager.clear();

        assertThrows(
                DataIntegrityViolationException.class,
                () -> jdbcTemplate.update(
                        """
                        DELETE FROM aisuggestionresults
                        WHERE id = ?
                        """,
                        analysisId
                )
        );
    }

    private AppUser createUser() {
        return appUserRepository.saveAndFlush(
                new AppUser(
                        "confirmation-test-"
                                + UUID.randomUUID()
                                + "@library.test",
                        "test-password-hash",
                        "Confirmation",
                        "Test"
                )
        );
    }

    private PurchaseSuggestion createSuggestion(
            AppUser owner
    ) {
        return suggestionRepository.saveAndFlush(
                new PurchaseSuggestion(
                        owner,
                        "Clean Code",
                        "A book about software development."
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
                                "code", "TECHNOLOGY",
                                "name", "Technology & Computing",
                                "confidence", 0.90
                        )
                )
        );

        analysis.setDuplicateCandidates(
                List.of(
                        Map.of(
                                "titleId", 42,
                                "title", "Clean Code",
                                "similarity", 0.95,
                                "reason", "Matching title and subject."
                        )
                )
        );

        return aiResultRepository.saveAndFlush(analysis);
    }

    private void markReviewed(
            PurchaseSuggestion target,
            PurchaseSuggestionStatus decision
    ) {
        target.setReviewedBy(reviewer);

        target.setReviewedAt(
                OffsetDateTime.now(ZoneOffset.UTC)
                        .truncatedTo(ChronoUnit.MICROS)
        );

        target.setReviewNotes(
                "Reviewed by the acquisitions librarian."
        );

        target.setStatus(decision);
    }

    private List<Map<String, Object>> categorySnapshot() {
        return List.of(
                Map.of(
                        "code", "TECHNOLOGY",
                        "name", "Technology & Computing"
                )
        );
    }

    private List<Map<String, Object>> duplicateSnapshot() {
        return List.of(
                Map.of(
                        "titleId", 42,
                        "title", "Clean Code"
                )
        );
    }

    private PurchaseSuggestion reloadSuggestion() {
        return suggestionRepository
                .findById(suggestion.getId())
                .orElseThrow();
    }

    private void prepareEmptyManualConfirmation() {
        markReviewed(
                suggestion,
                PurchaseSuggestionStatus.APPROVED
        );

        suggestion.setConfirmedCategories(List.of());
        suggestion.setConfirmedDuplicates(List.of());

        suggestionRepository.saveAndFlush(suggestion);

        entityManager.clear();
    }
}