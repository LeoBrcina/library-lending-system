package hr.algebra.librarylendingsystem;

import hr.algebra.librarylendingsystem.domain.AiProcessingStatus;
import hr.algebra.librarylendingsystem.domain.AiSuggestionResult;
import hr.algebra.librarylendingsystem.domain.AppUser;
import hr.algebra.librarylendingsystem.domain.PurchaseSuggestion;
import hr.algebra.librarylendingsystem.domain.PurchaseSuggestionStatus;
import hr.algebra.librarylendingsystem.domain.Role;
import hr.algebra.librarylendingsystem.repository.AiSuggestionResultRepository;
import hr.algebra.librarylendingsystem.repository.AppUserRepository;
import hr.algebra.librarylendingsystem.repository.PurchaseSuggestionRepository;
import hr.algebra.librarylendingsystem.repository.RoleRepository;
import hr.algebra.librarylendingsystem.service.ai.PurchaseSuggestionAnalysisHistoryService;
import hr.algebra.librarylendingsystem.service.dto.PurchaseSuggestionAnalysisHistoryItem;
import hr.algebra.librarylendingsystem.service.dto.PurchaseSuggestionAnalysisHistoryItem.CategoryRecommendation;
import hr.algebra.librarylendingsystem.service.dto.PurchaseSuggestionAnalysisHistoryItem.DuplicateRecommendation;
import hr.algebra.librarylendingsystem.service.exception.InvalidPurchaseSuggestionException;
import hr.algebra.librarylendingsystem.service.exception.PurchaseSuggestionNotFoundException;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.test.context.support.WithAnonymousUser;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
@WithMockUser(
        username = "analysis-history-librarian@library.test",
        roles = "LIBRARIAN"
)
class PurchaseSuggestionAnalysisHistoryIntegrationTests {

    private static final String LIBRARIAN_EMAIL =
            "analysis-history-librarian@library.test";

    private static final String MEMBER_EMAIL =
            "analysis-history-member@library.test";

    private static final String ADMIN_EMAIL =
            "analysis-history-admin@library.test";

    @Autowired
    private PurchaseSuggestionAnalysisHistoryService historyService;

    @Autowired
    private PurchaseSuggestionRepository suggestionRepository;

    @Autowired
    private AiSuggestionResultRepository aiResultRepository;

    @Autowired
    private AppUserRepository userRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private AppUser librarian;

    private AppUser member;

    private PurchaseSuggestion suggestion;

    @BeforeEach
    void setUp() {
        librarian = createUser(
                LIBRARIAN_EMAIL,
                "LIBRARIAN"
        );

        member = createUser(
                MEMBER_EMAIL,
                "MEMBER"
        );

        suggestion = createSuggestion(member);
    }

    @Test
    void shouldReturnEmptyHistoryForUnanalyzedSuggestion() {
        entityManager.clear();

        List<PurchaseSuggestionAnalysisHistoryItem> history =
                historyService.findHistory(suggestion.getId());

        assertTrue(history.isEmpty());
    }

    @Test
    void shouldMapCompletedJsonbRecommendationsToTypedDto() {
        AiSuggestionResult result =
                createCompletedAttempt(suggestion);

        OffsetDateTime createdAt =
                OffsetDateTime.parse("2026-12-19T10:00:00Z");

        setCreatedAt(result.getId(), createdAt);

        entityManager.clear();

        List<PurchaseSuggestionAnalysisHistoryItem> history =
                historyService.findHistory(suggestion.getId());

        assertEquals(1, history.size());

        PurchaseSuggestionAnalysisHistoryItem item =
                history.getFirst();

        assertEquals(result.getId(), item.id());

        assertEquals(
                suggestion.getId(),
                item.purchaseSuggestionId()
        );

        assertEquals(
                AiProcessingStatus.COMPLETED,
                item.processingStatus()
        );

        assertEquals(
                createdAt.toInstant(),
                item.createdAt().toInstant()
        );

        assertEquals(
                List.of(
                        new CategoryRecommendation(
                                "TECHNOLOGY",
                                "Technology",
                                0.90
                        )
                ),
                item.suggestedCategories()
        );

        assertEquals(
                List.of(
                        new DuplicateRecommendation(
                                42L,
                                "Clean Code",
                                0.95,
                                "Matching title and subject."
                        )
                ),
                item.duplicateCandidates()
        );
    }

    @Test
    void shouldReturnEmptyRecommendationsForPendingAttempt() {
        AiSuggestionResult result = createAttempt(
                suggestion,
                AiProcessingStatus.PENDING,
                null,
                null
        );

        entityManager.clear();

        PurchaseSuggestionAnalysisHistoryItem item =
                historyService.findHistory(suggestion.getId())
                        .getFirst();

        assertEquals(result.getId(), item.id());

        assertEquals(
                AiProcessingStatus.PENDING,
                item.processingStatus()
        );

        assertTrue(item.suggestedCategories().isEmpty());
        assertTrue(item.duplicateCandidates().isEmpty());
    }

    @Test
    void shouldReturnEmptyRecommendationsForFailedAttempt() {
        AiSuggestionResult result = createAttempt(
                suggestion,
                AiProcessingStatus.FAILED,
                null,
                null
        );

        entityManager.clear();

        PurchaseSuggestionAnalysisHistoryItem item =
                historyService.findHistory(suggestion.getId())
                        .getFirst();

        assertEquals(result.getId(), item.id());

        assertEquals(
                AiProcessingStatus.FAILED,
                item.processingStatus()
        );

        assertTrue(item.suggestedCategories().isEmpty());
        assertTrue(item.duplicateCandidates().isEmpty());
    }

    @Test
    void shouldNotExposeUnexpectedPayloadForNonCompletedAttempt() {
        AiSuggestionResult pending = createAttempt(
                suggestion,
                AiProcessingStatus.PENDING,
                categoryPayload(),
                duplicatePayload()
        );

        AiSuggestionResult failed = createAttempt(
                suggestion,
                AiProcessingStatus.FAILED,
                categoryPayload(),
                duplicatePayload()
        );

        entityManager.clear();

        List<PurchaseSuggestionAnalysisHistoryItem> history =
                historyService.findHistory(suggestion.getId());

        assertEquals(2, history.size());

        assertTrue(
                history.stream()
                        .anyMatch(item ->
                                item.id().equals(pending.getId())
                        )
        );

        assertTrue(
                history.stream()
                        .anyMatch(item ->
                                item.id().equals(failed.getId())
                        )
        );

        for (PurchaseSuggestionAnalysisHistoryItem item : history) {
            assertTrue(item.suggestedCategories().isEmpty());
            assertTrue(item.duplicateCandidates().isEmpty());
        }
    }

    @Test
    void completedAttemptMayContainEmptyRecommendationLists() {
        createAttempt(
                suggestion,
                AiProcessingStatus.COMPLETED,
                List.of(),
                List.of()
        );

        entityManager.clear();

        PurchaseSuggestionAnalysisHistoryItem item =
                historyService.findHistory(suggestion.getId())
                        .getFirst();

        assertEquals(
                AiProcessingStatus.COMPLETED,
                item.processingStatus()
        );

        assertTrue(item.suggestedCategories().isEmpty());
        assertTrue(item.duplicateCandidates().isEmpty());
    }

    @Test
    void shouldSupportLegacyCompletedAttemptWithNullPayloads() {
        createAttempt(
                suggestion,
                AiProcessingStatus.COMPLETED,
                null,
                null
        );

        entityManager.clear();

        PurchaseSuggestionAnalysisHistoryItem item =
                historyService.findHistory(suggestion.getId())
                        .getFirst();

        assertEquals(
                AiProcessingStatus.COMPLETED,
                item.processingStatus()
        );

        assertTrue(item.suggestedCategories().isEmpty());
        assertTrue(item.duplicateCandidates().isEmpty());
    }

    @Test
    void shouldSupportLegacyRecommendationsWithoutDisplayMetadata() {
        createAttempt(
                suggestion,
                AiProcessingStatus.COMPLETED,
                List.of(
                        Map.of(
                                "code", "TECHNOLOGY",
                                "confidence", 0.80
                        )
                ),
                List.of(
                        Map.of(
                                "titleId", 42,
                                "similarity", 0.90
                        )
                )
        );

        entityManager.clear();

        PurchaseSuggestionAnalysisHistoryItem item =
                historyService.findHistory(suggestion.getId())
                        .getFirst();

        CategoryRecommendation category =
                item.suggestedCategories().getFirst();

        assertEquals("TECHNOLOGY", category.code());
        assertEquals("TECHNOLOGY", category.name());
        assertEquals(0.80, category.confidence(), 0.0001);

        DuplicateRecommendation duplicate =
                item.duplicateCandidates().getFirst();

        assertEquals(42L, duplicate.titleId());

        assertEquals(
                "Catalog title #42",
                duplicate.title()
        );

        assertEquals(
                0.90,
                duplicate.similarity(),
                0.0001
        );

        assertNull(duplicate.reason());
    }

    @Test
    void shouldRetainLatestFailedAttemptAndPreviousCompletedAttempt() {
        AiSuggestionResult completed =
                createCompletedAttempt(suggestion);

        AiSuggestionResult failed = createAttempt(
                suggestion,
                AiProcessingStatus.FAILED,
                null,
                null
        );

        setCreatedAt(
                completed.getId(),
                OffsetDateTime.parse("2026-12-19T09:00:00Z")
        );

        setCreatedAt(
                failed.getId(),
                OffsetDateTime.parse("2026-12-19T10:00:00Z")
        );

        entityManager.clear();

        List<PurchaseSuggestionAnalysisHistoryItem> history =
                historyService.findHistory(suggestion.getId());

        assertEquals(2, history.size());

        assertEquals(
                failed.getId(),
                history.getFirst().id()
        );

        assertEquals(
                AiProcessingStatus.FAILED,
                history.getFirst().processingStatus()
        );

        assertTrue(
                history.getFirst().suggestedCategories().isEmpty()
        );

        PurchaseSuggestionAnalysisHistoryItem previous =
                history.get(1);

        assertEquals(completed.getId(), previous.id());

        assertEquals(
                AiProcessingStatus.COMPLETED,
                previous.processingStatus()
        );

        assertEquals(
                1,
                previous.suggestedCategories().size()
        );

        assertEquals(
                1,
                previous.duplicateCandidates().size()
        );
    }

    @Test
    void shouldOrderHistoryByNewestCreationTimestampFirst() {
        AiSuggestionResult newest =
                createCompletedAttempt(suggestion);

        AiSuggestionResult oldest =
                createCompletedAttempt(suggestion);

        AiSuggestionResult middle =
                createCompletedAttempt(suggestion);

        setCreatedAt(
                newest.getId(),
                OffsetDateTime.parse("2026-12-19T11:00:00Z")
        );

        setCreatedAt(
                oldest.getId(),
                OffsetDateTime.parse("2026-12-19T09:00:00Z")
        );

        setCreatedAt(
                middle.getId(),
                OffsetDateTime.parse("2026-12-19T10:00:00Z")
        );

        entityManager.clear();

        List<Long> actualOrder =
                historyService.findHistory(suggestion.getId())
                        .stream()
                        .map(PurchaseSuggestionAnalysisHistoryItem::id)
                        .toList();

        assertEquals(
                List.of(
                        newest.getId(),
                        middle.getId(),
                        oldest.getId()
                ),
                actualOrder
        );
    }

    @Test
    void shouldUseDescendingIdWhenCreationTimestampsMatch() {
        AiSuggestionResult first =
                createCompletedAttempt(suggestion);

        AiSuggestionResult second =
                createCompletedAttempt(suggestion);

        AiSuggestionResult third =
                createCompletedAttempt(suggestion);

        OffsetDateTime sameTimestamp =
                OffsetDateTime.parse("2026-12-19T10:00:00Z");

        setCreatedAt(first.getId(), sameTimestamp);
        setCreatedAt(second.getId(), sameTimestamp);
        setCreatedAt(third.getId(), sameTimestamp);

        entityManager.clear();

        List<Long> actualOrder =
                historyService.findHistory(suggestion.getId())
                        .stream()
                        .map(PurchaseSuggestionAnalysisHistoryItem::id)
                        .toList();

        assertEquals(
                List.of(
                        third.getId(),
                        second.getId(),
                        first.getId()
                ),
                actualOrder
        );
    }

    @Test
    void shouldExcludeAttemptsBelongingToOtherSuggestions() {
        PurchaseSuggestion anotherSuggestion =
                createSuggestion(member);

        AiSuggestionResult ownResult =
                createCompletedAttempt(suggestion);

        createCompletedAttempt(anotherSuggestion);

        entityManager.clear();

        List<PurchaseSuggestionAnalysisHistoryItem> history =
                historyService.findHistory(suggestion.getId());

        assertEquals(1, history.size());

        assertEquals(
                ownResult.getId(),
                history.getFirst().id()
        );
    }

    @Test
    void shouldRetainAnalysisHistoryAfterApproval() {
        AiSuggestionResult result =
                createCompletedAttempt(suggestion);

        suggestion.setReviewedBy(librarian);

        suggestion.setReviewedAt(
                OffsetDateTime.now()
        );

        suggestion.setStatus(
                PurchaseSuggestionStatus.APPROVED
        );

        suggestion.setReviewNotes(
                "Approved for future acquisition."
        );

        suggestionRepository.saveAndFlush(suggestion);

        entityManager.clear();

        List<PurchaseSuggestionAnalysisHistoryItem> history =
                historyService.findHistory(suggestion.getId());

        assertEquals(1, history.size());

        assertEquals(
                result.getId(),
                history.getFirst().id()
        );

        assertEquals(
                AiProcessingStatus.COMPLETED,
                history.getFirst().processingStatus()
        );
    }

    @Test
    void shouldRetainAnalysisHistoryAfterRejection() {
        AiSuggestionResult result =
                createCompletedAttempt(suggestion);

        suggestion.setReviewedBy(librarian);

        suggestion.setReviewedAt(
                OffsetDateTime.now()
        );

        suggestion.setStatus(
                PurchaseSuggestionStatus.REJECTED
        );

        suggestion.setReviewNotes(
                "The library already has this title."
        );

        suggestionRepository.saveAndFlush(suggestion);

        entityManager.clear();

        List<PurchaseSuggestionAnalysisHistoryItem> history =
                historyService.findHistory(suggestion.getId());

        assertEquals(1, history.size());

        assertEquals(
                result.getId(),
                history.getFirst().id()
        );
    }

    @Test
    void shouldReturnImmutableHistoryAndRecommendationLists() {
        createCompletedAttempt(suggestion);

        entityManager.clear();

        List<PurchaseSuggestionAnalysisHistoryItem> history =
                historyService.findHistory(suggestion.getId());

        PurchaseSuggestionAnalysisHistoryItem item =
                history.getFirst();

        assertThrows(
                UnsupportedOperationException.class,
                () -> history.clear()
        );

        assertThrows(
                UnsupportedOperationException.class,
                () -> item.suggestedCategories().clear()
        );

        assertThrows(
                UnsupportedOperationException.class,
                () -> item.duplicateCandidates().clear()
        );
    }

    @Test
    void repeatedReadsShouldNotCreateNewAnalysisAttempts() {
        AiSuggestionResult result =
                createCompletedAttempt(suggestion);

        entityManager.clear();

        List<PurchaseSuggestionAnalysisHistoryItem> first =
                historyService.findHistory(suggestion.getId());

        List<PurchaseSuggestionAnalysisHistoryItem> second =
                historyService.findHistory(suggestion.getId());

        assertEquals(first, second);

        List<AiSuggestionResult> persistedAttempts =
                aiResultRepository
                        .findByPurchaseSuggestion_IdOrderByCreatedAtDescIdDesc(
                                suggestion.getId()
                        );

        assertEquals(1, persistedAttempts.size());

        assertEquals(
                result.getId(),
                persistedAttempts.getFirst().getId()
        );

        assertEquals(
                AiProcessingStatus.COMPLETED,
                persistedAttempts.getFirst().getProcessingStatus()
        );
    }

    @Test
    void shouldRejectMissingSuggestion() {
        assertThrows(
                PurchaseSuggestionNotFoundException.class,
                () -> historyService.findHistory(Long.MAX_VALUE)
        );
    }

    @Test
    void shouldRejectInvalidSuggestionIdentifiers() {
        assertThrows(
                InvalidPurchaseSuggestionException.class,
                () -> historyService.findHistory(null)
        );

        assertThrows(
                InvalidPurchaseSuggestionException.class,
                () -> historyService.findHistory(0L)
        );

        assertThrows(
                InvalidPurchaseSuggestionException.class,
                () -> historyService.findHistory(-1L)
        );
    }

    @Test
    void shouldRejectInvalidStoredConfidenceScore() {
        createAttempt(
                suggestion,
                AiProcessingStatus.COMPLETED,
                List.of(
                        Map.of(
                                "code", "TECHNOLOGY",
                                "name", "Technology",
                                "confidence", 1.50
                        )
                ),
                List.of()
        );

        entityManager.clear();

        assertThrows(
                IllegalStateException.class,
                () -> historyService.findHistory(suggestion.getId())
        );
    }

    @Test
    void shouldRejectMissingStoredSimilarityScore() {
        createAttempt(
                suggestion,
                AiProcessingStatus.COMPLETED,
                List.of(),
                List.of(
                        Map.of(
                                "titleId", 42,
                                "title", "Clean Code",
                                "reason", "Matching title."
                        )
                )
        );

        entityManager.clear();

        assertThrows(
                IllegalStateException.class,
                () -> historyService.findHistory(suggestion.getId())
        );
    }

    @Test
    void shouldRejectFractionalStoredCatalogIdentifier() {
        createAttempt(
                suggestion,
                AiProcessingStatus.COMPLETED,
                List.of(),
                List.of(
                        Map.of(
                                "titleId", 42.5,
                                "title", "Clean Code",
                                "similarity", 0.90,
                                "reason", "Matching title."
                        )
                )
        );

        entityManager.clear();

        assertThrows(
                IllegalStateException.class,
                () -> historyService.findHistory(suggestion.getId())
        );
    }

    @Test
    @WithMockUser(
            username = ADMIN_EMAIL,
            roles = "ADMIN"
    )
    void administratorCanReadAnalysisHistory() {
        createUser(
                ADMIN_EMAIL,
                "ADMIN"
        );

        AiSuggestionResult result =
                createCompletedAttempt(suggestion);

        entityManager.clear();

        List<PurchaseSuggestionAnalysisHistoryItem> history =
                historyService.findHistory(suggestion.getId());

        assertEquals(1, history.size());

        assertEquals(
                result.getId(),
                history.getFirst().id()
        );
    }

    @Test
    @WithMockUser(
            username = MEMBER_EMAIL,
            roles = "MEMBER"
    )
    void memberCannotReadAnalysisHistory() {
        createCompletedAttempt(suggestion);

        assertThrows(
                AccessDeniedException.class,
                () -> historyService.findHistory(suggestion.getId())
        );
    }

    @Test
    @WithAnonymousUser
    void anonymousUserCannotReadAnalysisHistory() {
        createCompletedAttempt(suggestion);

        assertThrows(
                AccessDeniedException.class,
                () -> historyService.findHistory(suggestion.getId())
        );
    }

    @Test
    void disabledStaffAccountCannotReadAnalysisHistory() {
        createCompletedAttempt(suggestion);

        librarian.setEnabled(false);

        userRepository.saveAndFlush(librarian);

        entityManager.clear();

        assertThrows(
                AccessDeniedException.class,
                () -> historyService.findHistory(suggestion.getId())
        );
    }

    @Test
    @WithMockUser(
            username = "analysis-history-missing@library.test",
            roles = "LIBRARIAN"
    )
    void staffAccountMustExistInDatabase() {
        createCompletedAttempt(suggestion);

        assertThrows(
                AccessDeniedException.class,
                () -> historyService.findHistory(suggestion.getId())
        );
    }

    @Test
    void staleStaffAuthorityCannotReadAnalysisHistory() {
        createCompletedAttempt(suggestion);

        Role librarianRole = roleRepository
                .findByName("LIBRARIAN")
                .orElseThrow();

        Role memberRole = roleRepository
                .findByName("MEMBER")
                .orElseThrow();

        librarian.removeRole(librarianRole);
        librarian.addRole(memberRole);

        userRepository.saveAndFlush(librarian);

        entityManager.clear();

        assertThrows(
                AccessDeniedException.class,
                () -> historyService.findHistory(suggestion.getId())
        );
    }

    private AppUser createUser(
            String email,
            String roleName
    ) {
        Role role = roleRepository
                .findByName(roleName)
                .orElseThrow();

        AppUser user = new AppUser(
                email,
                "test-password-hash",
                "Analysis History",
                "User"
        );

        user.addRole(role);

        return userRepository.saveAndFlush(user);
    }

    private PurchaseSuggestion createSuggestion(
            AppUser owner
    ) {
        PurchaseSuggestion newSuggestion =
                new PurchaseSuggestion(
                        owner,
                        "Clean Code",
                        "A book about software development."
                );

        return suggestionRepository
                .saveAndFlush(newSuggestion);
    }

    private AiSuggestionResult createAttempt(
            PurchaseSuggestion owner,
            AiProcessingStatus status,
            List<Map<String, Object>> categories,
            List<Map<String, Object>> duplicates
    ) {
        AiSuggestionResult result =
                new AiSuggestionResult(owner);

        result.setProcessingStatus(status);
        result.setSuggestedCategories(categories);
        result.setDuplicateCandidates(duplicates);

        return aiResultRepository.saveAndFlush(result);
    }

    private AiSuggestionResult createCompletedAttempt(
            PurchaseSuggestion owner
    ) {
        return createAttempt(
                owner,
                AiProcessingStatus.COMPLETED,
                categoryPayload(),
                duplicatePayload()
        );
    }

    private List<Map<String, Object>> categoryPayload() {
        return List.of(
                Map.of(
                        "code", "TECHNOLOGY",
                        "name", "Technology",
                        "confidence", 0.90
                )
        );
    }

    private List<Map<String, Object>> duplicatePayload() {
        return List.of(
                Map.of(
                        "titleId", 42,
                        "title", "Clean Code",
                        "similarity", 0.95,
                        "reason", "Matching title and subject."
                )
        );
    }

    private void setCreatedAt(
            Long resultId,
            OffsetDateTime createdAt
    ) {
        int updatedRows = jdbcTemplate.update(
                """
                UPDATE aisuggestionresults
                SET createdat = ?
                WHERE id = ?
                """,
                createdAt,
                resultId
        );

        assertEquals(1, updatedRows);
    }
}