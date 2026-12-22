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
import hr.algebra.librarylendingsystem.service.exception.PurchaseSuggestionAnalysisNotFoundException;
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
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
@WithMockUser(
        username = "analysis-details-librarian@library.test",
        roles = "LIBRARIAN"
)
class PurchaseSuggestionAnalysisDetailsIntegrationTests {

    private static final String LIBRARIAN_EMAIL =
            "analysis-details-librarian@library.test";

    private static final String MEMBER_EMAIL =
            "analysis-details-member@library.test";

    private static final String ADMIN_EMAIL =
            "analysis-details-admin@library.test";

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

        suggestion = createSuggestion();
    }

    @Test
    void librarianCanRetrieveCompletedAnalysis()
            throws Exception {

        AiSuggestionResult result =
                createCompletedAttempt(suggestion);

        OffsetDateTime createdAt =
                OffsetDateTime.parse("2026-12-22T10:00:00Z");

        setCreatedAt(
                result.getId(),
                createdAt
        );

        entityManager.clear();

        PurchaseSuggestionAnalysisHistoryItem item =
                historyService.findAnalysis(
                        suggestion.getId(),
                        result.getId()
                );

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
                                "TECHNOLOGY_COMPUTING",
                                "Technology & Computing",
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
    void librarianCanRetrievePendingAnalysis() {
        AiSuggestionResult result = createAttempt(
                suggestion,
                AiProcessingStatus.PENDING,
                null,
                null
        );

        entityManager.clear();

        PurchaseSuggestionAnalysisHistoryItem item =
                historyService.findAnalysis(
                        suggestion.getId(),
                        result.getId()
                );

        assertEquals(result.getId(), item.id());

        assertEquals(
                AiProcessingStatus.PENDING,
                item.processingStatus()
        );

        assertTrue(item.suggestedCategories().isEmpty());
        assertTrue(item.duplicateCandidates().isEmpty());
    }

    @Test
    void librarianCanRetrieveFailedAnalysis() {
        AiSuggestionResult result = createAttempt(
                suggestion,
                AiProcessingStatus.FAILED,
                null,
                null
        );

        entityManager.clear();

        PurchaseSuggestionAnalysisHistoryItem item =
                historyService.findAnalysis(
                        suggestion.getId(),
                        result.getId()
                );

        assertEquals(result.getId(), item.id());

        assertEquals(
                AiProcessingStatus.FAILED,
                item.processingStatus()
        );

        assertTrue(item.suggestedCategories().isEmpty());
        assertTrue(item.duplicateCandidates().isEmpty());
    }

    @Test
    void nonCompletedAnalysisDoesNotExposeUnexpectedPayload() {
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

        for (Long analysisId : List.of(
                pending.getId(),
                failed.getId()
        )) {
            PurchaseSuggestionAnalysisHistoryItem item =
                    historyService.findAnalysis(
                            suggestion.getId(),
                            analysisId
                    );

            assertTrue(
                    item.suggestedCategories().isEmpty()
            );

            assertTrue(
                    item.duplicateCandidates().isEmpty()
            );
        }
    }

    @Test
    void completedAnalysisCanHaveEmptyRecommendations() {
        AiSuggestionResult result = createAttempt(
                suggestion,
                AiProcessingStatus.COMPLETED,
                List.of(),
                List.of()
        );

        entityManager.clear();

        PurchaseSuggestionAnalysisHistoryItem item =
                historyService.findAnalysis(
                        suggestion.getId(),
                        result.getId()
                );

        assertEquals(
                AiProcessingStatus.COMPLETED,
                item.processingStatus()
        );

        assertTrue(item.suggestedCategories().isEmpty());
        assertTrue(item.duplicateCandidates().isEmpty());
    }

    @Test
    void legacyCompletedAnalysisCanHaveNullPayloads() {
        AiSuggestionResult result = createAttempt(
                suggestion,
                AiProcessingStatus.COMPLETED,
                null,
                null
        );

        entityManager.clear();

        PurchaseSuggestionAnalysisHistoryItem item =
                historyService.findAnalysis(
                        suggestion.getId(),
                        result.getId()
                );

        assertEquals(
                AiProcessingStatus.COMPLETED,
                item.processingStatus()
        );

        assertTrue(item.suggestedCategories().isEmpty());
        assertTrue(item.duplicateCandidates().isEmpty());
    }

    @Test
    void legacyRecommendationsRetainDisplayFallbacks() {
        AiSuggestionResult result = createAttempt(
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
                historyService.findAnalysis(
                        suggestion.getId(),
                        result.getId()
                );

        CategoryRecommendation category =
                item.suggestedCategories().getFirst();

        DuplicateRecommendation duplicate =
                item.duplicateCandidates().getFirst();

        assertEquals("TECHNOLOGY", category.code());
        assertEquals("TECHNOLOGY", category.name());
        assertEquals(0.80, category.confidence(), 0.0001);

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
    void canRetrieveEarlierAttemptWhenNewerAttemptExists() {
        AiSuggestionResult earlier =
                createCompletedAttempt(suggestion);

        AiSuggestionResult later = createAttempt(
                suggestion,
                AiProcessingStatus.FAILED,
                null,
                null
        );

        setCreatedAt(
                earlier.getId(),
                OffsetDateTime.parse("2026-12-22T09:00:00Z")
        );

        setCreatedAt(
                later.getId(),
                OffsetDateTime.parse("2026-12-22T10:00:00Z")
        );

        entityManager.clear();

        PurchaseSuggestionAnalysisHistoryItem item =
                historyService.findAnalysis(
                        suggestion.getId(),
                        earlier.getId()
                );

        assertEquals(earlier.getId(), item.id());

        assertEquals(
                AiProcessingStatus.COMPLETED,
                item.processingStatus()
        );

        assertEquals(
                1,
                item.suggestedCategories().size()
        );

        assertEquals(
                1,
                item.duplicateCandidates().size()
        );
    }

    @Test
    void individualAnalysisMatchesCorrespondingHistoryItem() {
        AiSuggestionResult result =
                createCompletedAttempt(suggestion);

        createAttempt(
                suggestion,
                AiProcessingStatus.FAILED,
                null,
                null
        );

        entityManager.clear();

        PurchaseSuggestionAnalysisHistoryItem details =
                historyService.findAnalysis(
                        suggestion.getId(),
                        result.getId()
                );

        PurchaseSuggestionAnalysisHistoryItem historyItem =
                historyService.findHistory(suggestion.getId())
                        .stream()
                        .filter(item ->
                                item.id().equals(result.getId())
                        )
                        .findFirst()
                        .orElseThrow();

        assertEquals(historyItem, details);
    }

    @Test
    void analysisFromAnotherSuggestionCannotBeRetrieved() {
        PurchaseSuggestion anotherSuggestion =
                createSuggestion();

        AiSuggestionResult result =
                createCompletedAttempt(anotherSuggestion);

        entityManager.clear();

        PurchaseSuggestionAnalysisNotFoundException exception =
                assertThrows(
                        PurchaseSuggestionAnalysisNotFoundException.class,
                        () -> historyService.findAnalysis(
                                suggestion.getId(),
                                result.getId()
                        )
                );

        assertEquals(
                "AI analysis " + result.getId()
                        + " not found for purchase suggestion "
                        + suggestion.getId() + ".",
                exception.getMessage()
        );
    }

    @Test
    void missingAnalysisProducesNotFoundException() {
        Long missingAnalysisId = Long.MAX_VALUE;

        PurchaseSuggestionAnalysisNotFoundException exception =
                assertThrows(
                        PurchaseSuggestionAnalysisNotFoundException.class,
                        () -> historyService.findAnalysis(
                                suggestion.getId(),
                                missingAnalysisId
                        )
                );

        assertEquals(
                "AI analysis " + missingAnalysisId
                        + " not found for purchase suggestion "
                        + suggestion.getId() + ".",
                exception.getMessage()
        );
    }

    @Test
    void missingParentSuggestionProducesNotFoundException() {
        AiSuggestionResult result =
                createCompletedAttempt(suggestion);

        assertThrows(
                PurchaseSuggestionNotFoundException.class,
                () -> historyService.findAnalysis(
                        Long.MAX_VALUE,
                        result.getId()
                )
        );
    }

    @Test
    void invalidSuggestionIdentifiersAreRejected() {
        AiSuggestionResult result =
                createCompletedAttempt(suggestion);

        for (Long invalidId : new Long[]{null, 0L, -1L}) {
            InvalidPurchaseSuggestionException exception =
                    assertThrows(
                            InvalidPurchaseSuggestionException.class,
                            () -> historyService.findAnalysis(
                                    invalidId,
                                    result.getId()
                            )
                    );

            assertEquals(
                    "Purchase suggestion ID must be positive.",
                    exception.getMessage()
            );
        }
    }

    @Test
    void invalidAnalysisIdentifiersAreRejected() {
        for (Long invalidId : new Long[]{null, 0L, -1L}) {
            InvalidPurchaseSuggestionException exception =
                    assertThrows(
                            InvalidPurchaseSuggestionException.class,
                            () -> historyService.findAnalysis(
                                    suggestion.getId(),
                                    invalidId
                            )
                    );

            assertEquals(
                    "AI analysis ID must be positive.",
                    exception.getMessage()
            );
        }
    }

    @Test
    void analysisRemainsAccessibleAfterApproval() {
        AiSuggestionResult result =
                createCompletedAttempt(suggestion);

        markReviewed(
                PurchaseSuggestionStatus.APPROVED
        );

        PurchaseSuggestionAnalysisHistoryItem item =
                historyService.findAnalysis(
                        suggestion.getId(),
                        result.getId()
                );

        assertEquals(result.getId(), item.id());

        assertEquals(
                AiProcessingStatus.COMPLETED,
                item.processingStatus()
        );
    }

    @Test
    void analysisRemainsAccessibleAfterRejection() {
        AiSuggestionResult result =
                createCompletedAttempt(suggestion);

        markReviewed(
                PurchaseSuggestionStatus.REJECTED
        );

        PurchaseSuggestionAnalysisHistoryItem item =
                historyService.findAnalysis(
                        suggestion.getId(),
                        result.getId()
                );

        assertEquals(result.getId(), item.id());

        assertEquals(
                AiProcessingStatus.COMPLETED,
                item.processingStatus()
        );
    }

    @Test
    void invalidStoredConfidenceIsRejected() {
        AiSuggestionResult result = createAttempt(
                suggestion,
                AiProcessingStatus.COMPLETED,
                List.of(
                        Map.of(
                                "code", "TECHNOLOGY_COMPUTING",
                                "name", "Technology & Computing",
                                "confidence", 1.50
                        )
                ),
                List.of()
        );

        entityManager.clear();

        assertThrows(
                IllegalStateException.class,
                () -> historyService.findAnalysis(
                        suggestion.getId(),
                        result.getId()
                )
        );
    }

    @Test
    void invalidStoredDuplicateIdentifierIsRejected() {
        AiSuggestionResult result = createAttempt(
                suggestion,
                AiProcessingStatus.COMPLETED,
                List.of(),
                List.of(
                        Map.of(
                                "titleId", 42.5,
                                "title", "Clean Code",
                                "similarity", 0.95,
                                "reason", "Matching title."
                        )
                )
        );

        entityManager.clear();

        assertThrows(
                IllegalStateException.class,
                () -> historyService.findAnalysis(
                        suggestion.getId(),
                        result.getId()
                )
        );
    }

    @Test
    void malformedUnrelatedAttemptDoesNotPreventIndividualRetrieval() {
        AiSuggestionResult valid =
                createCompletedAttempt(suggestion);

        createAttempt(
                suggestion,
                AiProcessingStatus.COMPLETED,
                List.of(
                        Map.of(
                                "code", "TECHNOLOGY_COMPUTING",
                                "name", "Technology & Computing",
                                "confidence", 2.0
                        )
                ),
                List.of()
        );

        entityManager.clear();

        PurchaseSuggestionAnalysisHistoryItem item =
                historyService.findAnalysis(
                        suggestion.getId(),
                        valid.getId()
                );

        assertEquals(valid.getId(), item.id());

        assertEquals(
                AiProcessingStatus.COMPLETED,
                item.processingStatus()
        );

        assertEquals(
                1,
                item.suggestedCategories().size()
        );
    }

    @Test
    void individualRecommendationListsAreImmutable() {
        AiSuggestionResult result =
                createCompletedAttempt(suggestion);

        entityManager.clear();

        PurchaseSuggestionAnalysisHistoryItem item =
                historyService.findAnalysis(
                        suggestion.getId(),
                        result.getId()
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
    void repeatedReadsDoNotCreateOrModifyAnalysisAttempts() {
        AiSuggestionResult result =
                createCompletedAttempt(suggestion);

        Long resultId = result.getId();

        entityManager.clear();

        PurchaseSuggestionAnalysisHistoryItem first =
                historyService.findAnalysis(
                        suggestion.getId(),
                        resultId
                );

        PurchaseSuggestionAnalysisHistoryItem second =
                historyService.findAnalysis(
                        suggestion.getId(),
                        resultId
                );

        entityManager.flush();
        entityManager.clear();

        List<AiSuggestionResult> attempts =
                aiResultRepository
                        .findByPurchaseSuggestion_IdOrderByCreatedAtDescIdDesc(
                                suggestion.getId()
                        );

        assertEquals(first, second);

        assertEquals(1, attempts.size());

        AiSuggestionResult persisted =
                attempts.getFirst();

        assertEquals(resultId, persisted.getId());

        assertEquals(
                AiProcessingStatus.COMPLETED,
                persisted.getProcessingStatus()
        );

        assertEquals(
                1,
                persisted.getSuggestedCategories().size()
        );

        assertEquals(
                1,
                persisted.getDuplicateCandidates().size()
        );
    }

    @Test
    @WithMockUser(
            username = ADMIN_EMAIL,
            roles = "ADMIN"
    )
    void administratorCanRetrieveIndividualAnalysis() {
        createUser(
                ADMIN_EMAIL,
                "ADMIN"
        );

        AiSuggestionResult result =
                createCompletedAttempt(suggestion);

        entityManager.clear();

        PurchaseSuggestionAnalysisHistoryItem item =
                historyService.findAnalysis(
                        suggestion.getId(),
                        result.getId()
                );

        assertEquals(result.getId(), item.id());
    }

    @Test
    @WithMockUser(
            username = MEMBER_EMAIL,
            roles = "MEMBER"
    )
    void memberCannotRetrieveAnalysisOfOwnSuggestion() {
        AiSuggestionResult result =
                createCompletedAttempt(suggestion);

        assertThrows(
                AccessDeniedException.class,
                () -> historyService.findAnalysis(
                        suggestion.getId(),
                        result.getId()
                )
        );
    }

    @Test
    @WithAnonymousUser
    void anonymousVisitorCannotRetrieveAnalysis() {
        AiSuggestionResult result =
                createCompletedAttempt(suggestion);

        assertThrows(
                AccessDeniedException.class,
                () -> historyService.findAnalysis(
                        suggestion.getId(),
                        result.getId()
                )
        );
    }

    @Test
    void disabledStaffAccountCannotRetrieveAnalysis() {
        AiSuggestionResult result =
                createCompletedAttempt(suggestion);

        librarian.setEnabled(false);

        userRepository.saveAndFlush(librarian);

        entityManager.clear();

        assertThrows(
                AccessDeniedException.class,
                () -> historyService.findAnalysis(
                        suggestion.getId(),
                        result.getId()
                )
        );
    }

    @Test
    @WithMockUser(
            username = "analysis-details-missing@library.test",
            roles = "LIBRARIAN"
    )
    void authenticatedStaffAccountMustExistInDatabase() {
        AiSuggestionResult result =
                createCompletedAttempt(suggestion);

        assertThrows(
                AccessDeniedException.class,
                () -> historyService.findAnalysis(
                        suggestion.getId(),
                        result.getId()
                )
        );
    }

    @Test
    void staleStaffAuthorityCannotRetrieveAnalysis() {
        AiSuggestionResult result =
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
                () -> historyService.findAnalysis(
                        suggestion.getId(),
                        result.getId()
                )
        );
    }

    private AppUser createUser(
            String email,
            String roleName
    ) {
        Role role = roleRepository.findByName(roleName)
                .orElseThrow();

        AppUser user = new AppUser(
                email,
                "test-password-hash",
                "Analysis Details",
                "User"
        );

        user.addRole(role);

        return userRepository.saveAndFlush(user);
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
                        "code", "TECHNOLOGY_COMPUTING",
                        "name", "Technology & Computing",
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

    private void markReviewed(
            PurchaseSuggestionStatus decision
    ) {
        suggestion.setReviewedBy(librarian);

        suggestion.setReviewedAt(
                OffsetDateTime.now(ZoneOffset.UTC)
                        .truncatedTo(ChronoUnit.MICROS)
        );

        suggestion.setReviewNotes(
                "Final human acquisition decision."
        );

        suggestion.setReviewedAiResultId(null);
        suggestion.setConfirmedCategories(List.of());
        suggestion.setConfirmedDuplicates(List.of());
        suggestion.setStatus(decision);

        suggestionRepository.saveAndFlush(suggestion);

        entityManager.clear();
    }

    private void setCreatedAt(
            Long analysisId,
            OffsetDateTime createdAt
    ) {
        int updatedRows = jdbcTemplate.update(
                """
                UPDATE aisuggestionresults
                SET createdat = ?
                WHERE id = ?
                """,
                createdAt,
                analysisId
        );

        assertEquals(1, updatedRows);
    }
}