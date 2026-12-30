package hr.algebra.librarylendingsystem;

import hr.algebra.librarylendingsystem.domain.AiProcessingStatus;
import hr.algebra.librarylendingsystem.domain.AiProviderType;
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
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.test.context.support.WithAnonymousUser;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
@WithMockUser(
        username = "analysis-pagination-librarian@library.test",
        roles = "LIBRARIAN"
)
class PurchaseSuggestionAnalysisPaginationIntegrationTests {

    private static final String LIBRARIAN_EMAIL =
            "analysis-pagination-librarian@library.test";

    private static final String ADMIN_EMAIL =
            "analysis-pagination-admin@library.test";

    private static final String MEMBER_EMAIL =
            "analysis-pagination-member@library.test";

    private static final String DISABLED_STAFF_EMAIL =
            "analysis-pagination-disabled@library.test";

    private static final String REQUESTED_MODEL =
            "gemini-3.5-flash-lite";

    private static final String REPORTED_MODEL =
            "gemini-3.5-flash-lite-test";

    private static final String PROMPT_VERSION =
            "acquisition-v1";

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

    private Long suggestionId;
    private Long otherSuggestionId;
    private Long emptySuggestionId;

    private Long newestId;
    private Long firstMatchingTimestampId;
    private Long secondMatchingTimestampId;
    private Long oldestId;
    private Long otherAnalysisId;

    @BeforeEach
    void setUp() {
        createUser(
                LIBRARIAN_EMAIL,
                "LIBRARIAN",
                true
        );

        createUser(
                ADMIN_EMAIL,
                "ADMIN",
                true
        );

        createUser(
                DISABLED_STAFF_EMAIL,
                "LIBRARIAN",
                false
        );

        AppUser member = createUser(
                MEMBER_EMAIL,
                "MEMBER",
                true
        );

        PurchaseSuggestion suggestion =
                createSuggestion(
                        member,
                        "Clean Code"
                );

        PurchaseSuggestion otherSuggestion =
                createSuggestion(
                        member,
                        "Another Suggested Book"
                );

        PurchaseSuggestion emptySuggestion =
                createSuggestion(
                        member,
                        "Unanalyzed Book"
                );

        suggestionId = suggestion.getId();

        otherSuggestionId =
                otherSuggestion.getId();

        emptySuggestionId =
                emptySuggestion.getId();

        AiSuggestionResult newest =
                new AiSuggestionResult(
                        suggestion,
                        AiProviderType.GEMINI,
                        REQUESTED_MODEL,
                        PROMPT_VERSION
                );

        newest.setProcessingStatus(
                AiProcessingStatus.PENDING
        );

        newestId = aiResultRepository
                .saveAndFlush(newest)
                .getId();

        AiSuggestionResult firstMatchingTimestamp =
                new AiSuggestionResult(
                        suggestion,
                        AiProviderType.STUB,
                        null,
                        null
                );

        firstMatchingTimestamp.setProcessingStatus(
                AiProcessingStatus.FAILED
        );

        firstMatchingTimestampId =
                aiResultRepository
                        .saveAndFlush(firstMatchingTimestamp)
                        .getId();

        AiSuggestionResult oldest =
                new AiSuggestionResult(suggestion);

        oldest.setProcessingStatus(
                AiProcessingStatus.COMPLETED
        );

        oldest.setSuggestedCategories(
                List.of()
        );

        oldest.setDuplicateCandidates(
                List.of()
        );

        oldestId = aiResultRepository
                .saveAndFlush(oldest)
                .getId();

        AiSuggestionResult secondMatchingTimestamp =
                new AiSuggestionResult(
                        suggestion,
                        AiProviderType.GEMINI,
                        REQUESTED_MODEL,
                        PROMPT_VERSION
                );

        secondMatchingTimestamp.recordReportedModel(
                REPORTED_MODEL
        );

        secondMatchingTimestamp.setSuggestedCategories(
                categoryPayload()
        );

        secondMatchingTimestamp.setDuplicateCandidates(
                duplicatePayload()
        );

        secondMatchingTimestamp.setProcessingStatus(
                AiProcessingStatus.COMPLETED
        );

        secondMatchingTimestampId =
                aiResultRepository
                        .saveAndFlush(secondMatchingTimestamp)
                        .getId();

        AiSuggestionResult otherAnalysis =
                new AiSuggestionResult(
                        otherSuggestion,
                        AiProviderType.STUB,
                        null,
                        null
                );

        otherAnalysis.setProcessingStatus(
                AiProcessingStatus.COMPLETED
        );

        otherAnalysis.setSuggestedCategories(
                List.of()
        );

        otherAnalysis.setDuplicateCandidates(
                List.of()
        );

        otherAnalysisId = aiResultRepository
                .saveAndFlush(otherAnalysis)
                .getId();

        setCreatedAt(
                oldestId,
                "2026-12-01T10:00:00Z"
        );

        setCreatedAt(
                firstMatchingTimestampId,
                "2026-12-02T10:00:00Z"
        );

        setCreatedAt(
                secondMatchingTimestampId,
                "2026-12-02T10:00:00Z"
        );

        setCreatedAt(
                newestId,
                "2026-12-03T10:00:00Z"
        );

        setCreatedAt(
                otherAnalysisId,
                "2026-12-04T10:00:00Z"
        );

        entityManager.clear();
    }

    @Test
    void firstPageReturnsNewestAnalysisAttempts() {
        Page<PurchaseSuggestionAnalysisHistoryItem> result =
                historyService.findHistory(
                        suggestionId,
                        0,
                        2
                );

        assertEquals(
                List.of(
                        newestId,
                        secondMatchingTimestampId
                ),
                ids(result)
        );

        assertEquals(0, result.getNumber());
        assertEquals(2, result.getSize());
        assertEquals(2, result.getNumberOfElements());
        assertEquals(4L, result.getTotalElements());
        assertEquals(2, result.getTotalPages());
        assertTrue(result.isFirst());
        assertFalse(result.isLast());
    }

    @Test
    void secondPageReturnsRemainingAnalysisAttempts() {
        Page<PurchaseSuggestionAnalysisHistoryItem> result =
                historyService.findHistory(
                        suggestionId,
                        1,
                        2
                );

        assertEquals(
                List.of(
                        firstMatchingTimestampId,
                        oldestId
                ),
                ids(result)
        );

        assertEquals(1, result.getNumber());
        assertEquals(2, result.getSize());
        assertEquals(2, result.getNumberOfElements());
        assertEquals(4L, result.getTotalElements());
        assertEquals(2, result.getTotalPages());
        assertFalse(result.isFirst());
        assertTrue(result.isLast());
    }

    @Test
    void creationTimestampTakesPriorityOverId() {
        Page<PurchaseSuggestionAnalysisHistoryItem> result =
                historyService.findHistory(
                        suggestionId,
                        0,
                        10
                );

        assertTrue(newestId < oldestId);

        assertEquals(
                List.of(
                        newestId,
                        secondMatchingTimestampId,
                        firstMatchingTimestampId,
                        oldestId
                ),
                ids(result)
        );
    }

    @Test
    void identicalCreationTimestampsUseDescendingId() {
        List<Long> actualOrder = ids(
                historyService.findHistory(
                        suggestionId,
                        0,
                        10
                )
        );

        assertTrue(
                secondMatchingTimestampId
                        > firstMatchingTimestampId
        );

        assertTrue(
                actualOrder.indexOf(secondMatchingTimestampId)
                        < actualOrder.indexOf(firstMatchingTimestampId)
        );
    }

    @Test
    void otherSuggestionsAreExcludedFromContentAndTotals() {
        Page<PurchaseSuggestionAnalysisHistoryItem> result =
                historyService.findHistory(
                        suggestionId,
                        0,
                        2
                );

        assertEquals(4L, result.getTotalElements());

        assertFalse(
                ids(result).contains(otherAnalysisId)
        );

        assertTrue(
                result.getContent()
                        .stream()
                        .allMatch(item ->
                                suggestionId.equals(
                                        item.purchaseSuggestionId()
                                )
                        )
        );
    }

    @Test
    void anotherSuggestionHasIndependentHistory() {
        Page<PurchaseSuggestionAnalysisHistoryItem> result =
                historyService.findHistory(
                        otherSuggestionId,
                        0,
                        10
                );

        assertEquals(
                List.of(otherAnalysisId),
                ids(result)
        );

        assertEquals(1L, result.getTotalElements());
        assertEquals(1, result.getTotalPages());

        assertEquals(
                otherSuggestionId,
                result.getContent()
                        .getFirst()
                        .purchaseSuggestionId()
        );
    }

    @Test
    void historyIncludesAllProcessingStatuses() {
        Page<PurchaseSuggestionAnalysisHistoryItem> result =
                historyService.findHistory(
                        suggestionId,
                        0,
                        10
                );

        assertEquals(
                AiProcessingStatus.PENDING,
                findItem(result, newestId)
                        .processingStatus()
        );

        assertEquals(
                AiProcessingStatus.FAILED,
                findItem(result, firstMatchingTimestampId)
                        .processingStatus()
        );

        assertEquals(
                AiProcessingStatus.COMPLETED,
                findItem(result, secondMatchingTimestampId)
                        .processingStatus()
        );

        assertEquals(
                AiProcessingStatus.COMPLETED,
                findItem(result, oldestId)
                        .processingStatus()
        );
    }

    @Test
    void completedGeminiAnalysisPreservesRecommendationsAndProvenance() {
        Page<PurchaseSuggestionAnalysisHistoryItem> result =
                historyService.findHistory(
                        suggestionId,
                        0,
                        10
                );

        PurchaseSuggestionAnalysisHistoryItem item =
                findItem(
                        result,
                        secondMatchingTimestampId
                );

        assertEquals(
                AiProviderType.GEMINI,
                item.provider()
        );

        assertEquals(
                REQUESTED_MODEL,
                item.requestedModel()
        );

        assertEquals(
                REPORTED_MODEL,
                item.reportedModel()
        );

        assertEquals(
                PROMPT_VERSION,
                item.promptVersion()
        );

        assertEquals(
                OffsetDateTime.parse("2026-12-02T10:00:00Z")
                        .toInstant(),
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
    void pendingGeminiAnalysisPreservesKnownProvenance() {
        Page<PurchaseSuggestionAnalysisHistoryItem> result =
                historyService.findHistory(
                        suggestionId,
                        0,
                        10
                );

        PurchaseSuggestionAnalysisHistoryItem item =
                findItem(result, newestId);

        assertEquals(
                AiProcessingStatus.PENDING,
                item.processingStatus()
        );

        assertEquals(
                AiProviderType.GEMINI,
                item.provider()
        );

        assertEquals(
                REQUESTED_MODEL,
                item.requestedModel()
        );

        assertEquals(
                PROMPT_VERSION,
                item.promptVersion()
        );

        assertNull(item.reportedModel());

        assertTrue(item.suggestedCategories().isEmpty());
        assertTrue(item.duplicateCandidates().isEmpty());
    }

    @Test
    void failedStubAnalysisPreservesProviderWithoutModelMetadata() {
        Page<PurchaseSuggestionAnalysisHistoryItem> result =
                historyService.findHistory(
                        suggestionId,
                        0,
                        10
                );

        PurchaseSuggestionAnalysisHistoryItem item =
                findItem(
                        result,
                        firstMatchingTimestampId
                );

        assertEquals(
                AiProcessingStatus.FAILED,
                item.processingStatus()
        );

        assertEquals(
                AiProviderType.STUB,
                item.provider()
        );

        assertNull(item.requestedModel());
        assertNull(item.reportedModel());
        assertNull(item.promptVersion());

        assertTrue(item.suggestedCategories().isEmpty());
        assertTrue(item.duplicateCandidates().isEmpty());
    }

    @Test
    void historicalAnalysisRetainsNullProvenance() {
        Page<PurchaseSuggestionAnalysisHistoryItem> result =
                historyService.findHistory(
                        suggestionId,
                        0,
                        10
                );

        PurchaseSuggestionAnalysisHistoryItem item =
                findItem(result, oldestId);

        assertEquals(
                AiProcessingStatus.COMPLETED,
                item.processingStatus()
        );

        assertNull(item.provider());
        assertNull(item.requestedModel());
        assertNull(item.reportedModel());
        assertNull(item.promptVersion());

        assertTrue(item.suggestedCategories().isEmpty());
        assertTrue(item.duplicateCandidates().isEmpty());
    }

    @Test
    void nonCompletedAnalysisDoesNotExposeStoredRecommendations() {
        AiSuggestionResult failed = aiResultRepository
                .findById(firstMatchingTimestampId)
                .orElseThrow();

        failed.setSuggestedCategories(
                categoryPayload()
        );

        failed.setDuplicateCandidates(
                duplicatePayload()
        );

        aiResultRepository.saveAndFlush(failed);

        entityManager.clear();

        Page<PurchaseSuggestionAnalysisHistoryItem> result =
                historyService.findHistory(
                        suggestionId,
                        0,
                        10
                );

        PurchaseSuggestionAnalysisHistoryItem item =
                findItem(
                        result,
                        firstMatchingTimestampId
                );

        assertEquals(
                AiProcessingStatus.FAILED,
                item.processingStatus()
        );

        assertTrue(item.suggestedCategories().isEmpty());
        assertTrue(item.duplicateCandidates().isEmpty());
    }

    @Test
    void pageBeyondAvailableHistoryPreservesScopedTotals() {
        Page<PurchaseSuggestionAnalysisHistoryItem> result =
                historyService.findHistory(
                        suggestionId,
                        20,
                        2
                );

        assertTrue(result.isEmpty());

        assertEquals(20, result.getNumber());
        assertEquals(2, result.getSize());
        assertEquals(4L, result.getTotalElements());
        assertEquals(2, result.getTotalPages());
        assertFalse(result.isFirst());
        assertTrue(result.isLast());
    }

    @Test
    void existingSuggestionWithoutAnalysesReturnsEmptyPage() {
        Page<PurchaseSuggestionAnalysisHistoryItem> result =
                historyService.findHistory(
                        emptySuggestionId,
                        0,
                        10
                );

        assertTrue(result.isEmpty());

        assertEquals(0, result.getNumber());
        assertEquals(10, result.getSize());
        assertEquals(0L, result.getTotalElements());
        assertEquals(0, result.getTotalPages());
        assertTrue(result.isFirst());
        assertTrue(result.isLast());
    }

    @Test
    void maximumPageSizeIsAccepted() {
        Page<PurchaseSuggestionAnalysisHistoryItem> result =
                historyService.findHistory(
                        suggestionId,
                        0,
                        100
                );

        assertEquals(100, result.getSize());
        assertEquals(4, result.getNumberOfElements());
        assertEquals(4L, result.getTotalElements());
        assertTrue(result.isLast());
    }

    @Test
    void missingSuggestionProducesNotFoundException() {
        assertThrows(
                PurchaseSuggestionNotFoundException.class,
                () -> historyService.findHistory(
                        Long.MAX_VALUE,
                        0,
                        10
                )
        );
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(longs = {-1L, 0L})
    void invalidSuggestionIdentifierIsRejected(
            Long invalidSuggestionId
    ) {
        assertThrows(
                InvalidPurchaseSuggestionException.class,
                () -> historyService.findHistory(
                        invalidSuggestionId,
                        0,
                        10
                )
        );
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, 0, 101})
    void invalidPageSizeIsRejected(int size) {
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> historyService.findHistory(
                        suggestionId,
                        0,
                        size
                )
        );

        assertEquals(
                "Page size must be between 1 and 100.",
                exception.getMessage()
        );
    }

    @Test
    void negativePageIsRejected() {
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> historyService.findHistory(
                        suggestionId,
                        -1,
                        10
                )
        );

        assertEquals(
                "Page number cannot be negative.",
                exception.getMessage()
        );
    }

    @Test
    void excessivePageOffsetIsRejected() {
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> historyService.findHistory(
                        suggestionId,
                        Integer.MAX_VALUE,
                        100
                )
        );

        assertEquals(
                "Page offset exceeds the supported range.",
                exception.getMessage()
        );
    }

    @ParameterizedTest
    @EnumSource(
            value = PurchaseSuggestionStatus.class,
            names = {"APPROVED", "REJECTED"}
    )
    void analysisHistoryRemainsAvailableAfterReview(
            PurchaseSuggestionStatus status
    ) {
        PurchaseSuggestion suggestion =
                suggestionRepository
                        .findById(suggestionId)
                        .orElseThrow();

        AppUser librarian = userRepository
                .findWithRolesByEmailIgnoreCase(
                        LIBRARIAN_EMAIL
                )
                .orElseThrow();

        suggestion.setReviewedBy(librarian);

        suggestion.setReviewedAt(
                OffsetDateTime.now()
        );

        suggestion.setReviewNotes(
                "Reviewed for pagination test."
        );

        suggestion.setStatus(status);

        suggestionRepository.saveAndFlush(suggestion);

        entityManager.clear();

        Page<PurchaseSuggestionAnalysisHistoryItem> result =
                historyService.findHistory(
                        suggestionId,
                        0,
                        10
                );

        assertEquals(4L, result.getTotalElements());

        assertEquals(
                List.of(
                        newestId,
                        secondMatchingTimestampId,
                        firstMatchingTimestampId,
                        oldestId
                ),
                ids(result)
        );
    }

    @Test
    void completePaginationTraversalMatchesExistingHistory() {
        List<PurchaseSuggestionAnalysisHistoryItem> original =
                historyService.findHistory(suggestionId);

        List<PurchaseSuggestionAnalysisHistoryItem> paginated =
                new ArrayList<>();

        Page<PurchaseSuggestionAnalysisHistoryItem> first =
                historyService.findHistory(
                        suggestionId,
                        0,
                        2
                );

        Page<PurchaseSuggestionAnalysisHistoryItem> second =
                historyService.findHistory(
                        suggestionId,
                        1,
                        2
                );

        paginated.addAll(first.getContent());
        paginated.addAll(second.getContent());

        assertEquals(original, paginated);

        assertEquals(
                paginated.size(),
                paginated.stream()
                        .map(PurchaseSuggestionAnalysisHistoryItem::id)
                        .distinct()
                        .count()
        );
    }

    @Test
    void repeatedReadsDoNotCreateOrModifyAnalysisAttempts() {
        List<PurchaseSuggestionAnalysisHistoryItem> before =
                historyService.findHistory(suggestionId);

        Page<PurchaseSuggestionAnalysisHistoryItem> first =
                historyService.findHistory(
                        suggestionId,
                        0,
                        10
                );

        Page<PurchaseSuggestionAnalysisHistoryItem> second =
                historyService.findHistory(
                        suggestionId,
                        0,
                        10
                );

        entityManager.flush();
        entityManager.clear();

        List<PurchaseSuggestionAnalysisHistoryItem> after =
                historyService.findHistory(suggestionId);

        assertEquals(
                first.getContent(),
                second.getContent()
        );

        assertEquals(before, after);

        assertEquals(4, after.size());
    }

    @Test
    @WithMockUser(
            username = ADMIN_EMAIL,
            roles = "ADMIN"
    )
    void administratorCanRetrievePaginatedHistory() {
        Page<PurchaseSuggestionAnalysisHistoryItem> result =
                historyService.findHistory(
                        suggestionId,
                        0,
                        2
                );

        assertEquals(
                List.of(
                        newestId,
                        secondMatchingTimestampId
                ),
                ids(result)
        );

        assertEquals(4L, result.getTotalElements());
    }

    @Test
    @WithAnonymousUser
    void anonymousUserCannotRetrievePaginatedHistory() {
        assertThrows(
                AccessDeniedException.class,
                () -> historyService.findHistory(
                        suggestionId,
                        0,
                        10
                )
        );
    }

    @Test
    @WithMockUser(
            username = MEMBER_EMAIL,
            roles = "MEMBER"
    )
    void memberCannotRetrievePaginatedHistory() {
        assertThrows(
                AccessDeniedException.class,
                () -> historyService.findHistory(
                        suggestionId,
                        0,
                        10
                )
        );
    }

    @Test
    @WithMockUser(
            username = DISABLED_STAFF_EMAIL,
            roles = "LIBRARIAN"
    )
    void disabledStaffAccountCannotRetrieveHistory() {
        assertThrows(
                AccessDeniedException.class,
                () -> historyService.findHistory(
                        suggestionId,
                        0,
                        10
                )
        );
    }

    @Test
    @WithMockUser(
            username = "analysis-pagination-missing@library.test",
            roles = "ADMIN"
    )
    void missingStaffAccountCannotRetrieveHistory() {
        assertThrows(
                AccessDeniedException.class,
                () -> historyService.findHistory(
                        suggestionId,
                        0,
                        10
                )
        );
    }

    @Test
    @WithMockUser(
            username = MEMBER_EMAIL,
            roles = "LIBRARIAN"
    )
    void staleStaffRoleCannotBypassDatabaseRoleValidation() {
        assertThrows(
                AccessDeniedException.class,
                () -> historyService.findHistory(
                        suggestionId,
                        0,
                        10
                )
        );
    }

    private List<Long> ids(
            Page<PurchaseSuggestionAnalysisHistoryItem> result
    ) {
        return result.getContent()
                .stream()
                .map(PurchaseSuggestionAnalysisHistoryItem::id)
                .toList();
    }

    private PurchaseSuggestionAnalysisHistoryItem findItem(
            Page<PurchaseSuggestionAnalysisHistoryItem> result,
            Long analysisId
    ) {
        return result.getContent()
                .stream()
                .filter(item ->
                        analysisId.equals(item.id())
                )
                .findFirst()
                .orElseThrow();
    }

    private AppUser createUser(
            String email,
            String roleName,
            boolean enabled
    ) {
        Role role = roleRepository.findByName(roleName)
                .orElseThrow();

        AppUser user = new AppUser(
                email,
                "test-password-hash",
                "Analysis",
                "Pagination"
        );

        user.addRole(role);
        user.setEnabled(enabled);

        return userRepository.saveAndFlush(user);
    }

    private PurchaseSuggestion createSuggestion(
            AppUser member,
            String title
    ) {
        return suggestionRepository.saveAndFlush(
                new PurchaseSuggestion(
                        member,
                        title,
                        "Please consider adding this book."
                )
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
            String timestamp
    ) {
        int updatedRows = jdbcTemplate.update(
                """
                UPDATE aisuggestionresults
                SET createdat = ?
                WHERE id = ?
                """,
                OffsetDateTime.parse(timestamp),
                resultId
        );

        assertEquals(1, updatedRows);
    }
}