package hr.algebra.librarylendingsystem;

import hr.algebra.librarylendingsystem.domain.AiProcessingStatus;
import hr.algebra.librarylendingsystem.domain.AiSuggestionResult;
import hr.algebra.librarylendingsystem.domain.AppUser;
import hr.algebra.librarylendingsystem.domain.BookTitle;
import hr.algebra.librarylendingsystem.domain.PurchaseSuggestion;
import hr.algebra.librarylendingsystem.domain.PurchaseSuggestionStatus;
import hr.algebra.librarylendingsystem.domain.Role;
import hr.algebra.librarylendingsystem.repository.AiSuggestionResultRepository;
import hr.algebra.librarylendingsystem.repository.AppUserRepository;
import hr.algebra.librarylendingsystem.repository.BookTitleRepository;
import hr.algebra.librarylendingsystem.repository.PurchaseSuggestionRepository;
import hr.algebra.librarylendingsystem.repository.RoleRepository;
import hr.algebra.librarylendingsystem.service.PurchaseSuggestionService;
import hr.algebra.librarylendingsystem.service.ai.PurchaseSuggestionAnalysisOutput;
import hr.algebra.librarylendingsystem.service.ai.PurchaseSuggestionAnalysisOutput.CategoryRecommendation;
import hr.algebra.librarylendingsystem.service.ai.PurchaseSuggestionAnalysisService;
import hr.algebra.librarylendingsystem.service.ai.StubPurchaseSuggestionAiProvider;
import hr.algebra.librarylendingsystem.service.dto.PurchaseSuggestionAnalysisResult;
import hr.algebra.librarylendingsystem.service.dto.PurchaseSuggestionReviewCommand;
import hr.algebra.librarylendingsystem.service.exception.InvalidPurchaseSuggestionException;
import hr.algebra.librarylendingsystem.service.exception.PurchaseSuggestionAnalysisConflictException;
import hr.algebra.librarylendingsystem.service.exception.PurchaseSuggestionNotFoundException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.test.context.support.WithAnonymousUser;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.transaction.IllegalTransactionStateException;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@SpringBootTest(properties = "library.ai.provider=stub")
@WithMockUser(
        username = "ai-workflow-librarian@library.test",
        roles = "LIBRARIAN"
)
class PurchaseSuggestionAnalysisWorkflowIntegrationTests {

    @Autowired
    private PurchaseSuggestionAnalysisService analysisService;

    @Autowired
    private PurchaseSuggestionService suggestionService;

    @Autowired
    private PurchaseSuggestionRepository suggestionRepository;

    @Autowired
    private AiSuggestionResultRepository aiResultRepository;

    @Autowired
    private AppUserRepository userRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private BookTitleRepository bookTitleRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @MockitoSpyBean
    private StubPurchaseSuggestionAiProvider provider;

    private final List<Long> createdUserIds =
            new ArrayList<>();

    private Long suggestionId;
    private Long catalogTitleId;
    private Long librarianId;

    private String catalogTitle;

    @BeforeEach
    void setUp() {
        AppUser member = createUser(
                "ai-member-" + UUID.randomUUID()
                        + "@library.test",
                "MEMBER"
        );

        AppUser librarian = createUser(
                "ai-workflow-librarian@library.test",
                "LIBRARIAN"
        );

        librarianId = librarian.getId();

        catalogTitle = UUID.randomUUID()
                .toString()
                .replace("-", "")
                + " Clean Code";

        BookTitle existingTitle =
                bookTitleRepository.saveAndFlush(
                        new BookTitle(
                                catalogTitle,
                                "Robert C. Martin"
                        )
                );

        catalogTitleId = existingTitle.getId();

        PurchaseSuggestion suggestion =
                suggestionRepository.saveAndFlush(
                        new PurchaseSuggestion(
                                member,
                                catalogTitle,
                                "A Java programming and software book."
                        )
                );

        suggestionId = suggestion.getId();
    }

    @AfterEach
    void tearDown() {
        if (suggestionId != null) {
            List<Long> resultIds =
                    aiResultRepository
                            .findByPurchaseSuggestion_IdOrderByCreatedAtDescIdDesc(
                                    suggestionId
                            )
                            .stream()
                            .map(AiSuggestionResult::getId)
                            .toList();

            aiResultRepository.deleteAllById(resultIds);

            suggestionRepository.deleteById(suggestionId);
        }

        if (catalogTitleId != null) {
            bookTitleRepository.deleteById(catalogTitleId);
        }

        userRepository.deleteAllById(createdUserIds);
    }

    @Test
    void shouldCompleteAndPersistAnalysisOutsideProviderTransaction() {
        doAnswer(invocation -> {
            assertFalse(
                    TransactionSynchronizationManager
                            .isActualTransactionActive(),
                    "The provider must execute outside a transaction."
            );

            AiSuggestionResult pending = latestResult();

            assertEquals(
                    AiProcessingStatus.PENDING,
                    pending.getProcessingStatus()
            );

            assertNull(pending.getSuggestedCategories());
            assertNull(pending.getDuplicateCandidates());

            return invocation.callRealMethod();

        }).when(provider).analyze(any());

        PurchaseSuggestionAnalysisResult result =
                analysisService.analyze(suggestionId);

        assertEquals(
                AiProcessingStatus.COMPLETED,
                result.processingStatus()
        );

        assertEquals(
                suggestionId,
                result.purchaseSuggestionId()
        );

        assertNotNull(result.id());
        assertNotNull(result.createdAt());
        assertNotNull(result.output());

        assertTrue(
                result.output()
                        .suggestedCategories()
                        .stream()
                        .anyMatch(category ->
                                "TECHNOLOGY_COMPUTING"
                                        .equals(category.code())
                        )
        );

        assertTrue(
                result.output()
                        .duplicateCandidates()
                        .stream()
                        .anyMatch(candidate ->
                                catalogTitleId.equals(
                                        candidate.titleId()
                                )
                        )
        );

        AiSuggestionResult persisted =
                aiResultRepository.findById(result.id())
                        .orElseThrow();

        assertEquals(
                AiProcessingStatus.COMPLETED,
                persisted.getProcessingStatus()
        );

        Map<String, Object> category =
                persisted.getSuggestedCategories()
                        .stream()
                        .filter(item ->
                                "TECHNOLOGY_COMPUTING"
                                        .equals(item.get("code"))
                        )
                        .findFirst()
                        .orElseThrow();

        assertEquals(
                "Technology & Computing",
                category.get("name")
        );

        assertEquals(
                0.90,
                ((Number) category.get("confidence"))
                        .doubleValue(),
                0.0001
        );

        Map<String, Object> duplicate =
                persisted.getDuplicateCandidates()
                        .stream()
                        .filter(item ->
                                ((Number) item.get("titleId"))
                                        .longValue()
                                        == catalogTitleId
                        )
                        .findFirst()
                        .orElseThrow();

        assertEquals(catalogTitle, duplicate.get("title"));

        assertEquals(
                1.0,
                ((Number) duplicate.get("similarity"))
                        .doubleValue(),
                0.0001
        );

        assertEquals(
                "Normalized titles match.",
                duplicate.get("reason")
        );

        assertEquals(
                PurchaseSuggestionStatus.PENDING,
                currentSuggestion().getStatus()
        );

        assertNull(currentSuggestion().getReviewedBy());
    }

    @Test
    void shouldPersistFailureAndAllowExplicitRetry() {
        doThrow(
                new IllegalStateException(
                        "Simulated provider failure."
                )
        )
                .doCallRealMethod()
                .when(provider)
                .analyze(any());

        PurchaseSuggestionAnalysisResult failed =
                analysisService.analyze(suggestionId);

        assertEquals(
                AiProcessingStatus.FAILED,
                failed.processingStatus()
        );

        assertNull(failed.output());

        AiSuggestionResult persistedFailure =
                aiResultRepository.findById(failed.id())
                        .orElseThrow();

        assertNull(
                persistedFailure.getSuggestedCategories()
        );

        assertNull(
                persistedFailure.getDuplicateCandidates()
        );

        assertEquals(
                PurchaseSuggestionStatus.PENDING,
                currentSuggestion().getStatus()
        );

        PurchaseSuggestionAnalysisResult retried =
                analysisService.analyze(suggestionId);

        assertEquals(
                AiProcessingStatus.COMPLETED,
                retried.processingStatus()
        );

        assertNotEquals(failed.id(), retried.id());

        List<AiSuggestionResult> history =
                aiResultRepository
                        .findByPurchaseSuggestion_IdOrderByCreatedAtDescIdDesc(
                                suggestionId
                        );

        assertEquals(2, history.size());

        assertEquals(
                AiProcessingStatus.COMPLETED,
                history.get(0).getProcessingStatus()
        );

        assertEquals(
                AiProcessingStatus.FAILED,
                history.get(1).getProcessingStatus()
        );
    }

    @Test
    void shouldPersistFailureForInvalidProviderOutput() {
        doReturn(
                new PurchaseSuggestionAnalysisOutput(
                        List.of(
                                new CategoryRecommendation(
                                        "INVENTED_CATEGORY",
                                        0.95
                                )
                        ),
                        List.of()
                )
        ).when(provider).analyze(any());

        PurchaseSuggestionAnalysisResult result =
                analysisService.analyze(suggestionId);

        assertEquals(
                AiProcessingStatus.FAILED,
                result.processingStatus()
        );

        assertNull(result.output());

        AiSuggestionResult persisted = latestResult();

        assertNull(persisted.getSuggestedCategories());
        assertNull(persisted.getDuplicateCandidates());

        assertEquals(
                PurchaseSuggestionStatus.PENDING,
                currentSuggestion().getStatus()
        );
    }

    @Test
    void shouldRejectAnotherAnalysisWhileAttemptIsPending() {
        doAnswer(invocation -> {
            assertThrows(
                    PurchaseSuggestionAnalysisConflictException.class,
                    () -> analysisService.analyze(suggestionId)
            );

            return invocation.callRealMethod();

        }).when(provider).analyze(any());

        PurchaseSuggestionAnalysisResult result =
                analysisService.analyze(suggestionId);

        assertEquals(
                AiProcessingStatus.COMPLETED,
                result.processingStatus()
        );

        assertEquals(
                1,
                aiResultRepository
                        .findByPurchaseSuggestion_IdOrderByCreatedAtDescIdDesc(
                                suggestionId
                        )
                        .size()
        );
    }

    @Test
    void shouldRecoverStaleAttemptWithoutAcceptingLateResult() {
        AtomicBoolean firstInvocation =
                new AtomicBoolean(true);

        doAnswer(invocation -> {
            if (firstInvocation.getAndSet(false)) {
                AiSuggestionResult stale = latestResult();

                jdbcTemplate.update(
                        """
                        UPDATE aisuggestionresults
                        SET createdat =
                            CURRENT_TIMESTAMP
                            - INTERVAL '6 minutes'
                        WHERE id = ?
                        """,
                        stale.getId()
                );

                PurchaseSuggestionAnalysisResult replacement =
                        analysisService.analyze(suggestionId);

                assertEquals(
                        AiProcessingStatus.COMPLETED,
                        replacement.processingStatus()
                );

                assertNotEquals(
                        stale.getId(),
                        replacement.id()
                );
            }

            return invocation.callRealMethod();

        }).when(provider).analyze(any());

        PurchaseSuggestionAnalysisResult expired =
                analysisService.analyze(suggestionId);

        assertEquals(
                AiProcessingStatus.FAILED,
                expired.processingStatus()
        );

        assertNull(expired.output());

        List<AiSuggestionResult> history =
                aiResultRepository
                        .findByPurchaseSuggestion_IdOrderByCreatedAtDescIdDesc(
                                suggestionId
                        );

        assertEquals(2, history.size());

        assertEquals(
                AiProcessingStatus.COMPLETED,
                history.get(0).getProcessingStatus()
        );

        assertEquals(
                AiProcessingStatus.FAILED,
                history.get(1).getProcessingStatus()
        );

        assertEquals(expired.id(), history.get(1).getId());
        assertNull(history.get(1).getSuggestedCategories());
        assertNull(history.get(1).getDuplicateCandidates());
    }

    @Test
    void shouldAllowManualReviewWhileAnalysisIsRunning() {
        doAnswer(invocation -> {
            suggestionService.review(
                    suggestionId,
                    new PurchaseSuggestionReviewCommand(
                            PurchaseSuggestionStatus.APPROVED,
                            "Reviewed independently of AI."
                    )
            );

            return invocation.callRealMethod();

        }).when(provider).analyze(any());

        PurchaseSuggestionAnalysisResult analysis =
                analysisService.analyze(suggestionId);

        assertEquals(
                AiProcessingStatus.COMPLETED,
                analysis.processingStatus()
        );

        PurchaseSuggestion reviewed =
                currentSuggestion();

        assertEquals(
                PurchaseSuggestionStatus.APPROVED,
                reviewed.getStatus()
        );

        assertEquals(
                "Reviewed independently of AI.",
                reviewed.getReviewNotes()
        );

        assertNotNull(reviewed.getReviewedAt());
    }

    @Test
    void shouldRejectAnalysisForAlreadyReviewedSuggestion() {
        suggestionService.review(
                suggestionId,
                new PurchaseSuggestionReviewCommand(
                        PurchaseSuggestionStatus.REJECTED,
                        "Already reviewed."
                )
        );

        assertThrows(
                PurchaseSuggestionAnalysisConflictException.class,
                () -> analysisService.analyze(suggestionId)
        );

        assertNoAnalysisCreated();

        verify(provider, never()).analyze(any());
    }

    @Test
    @WithMockUser(roles = "MEMBER")
    void memberCannotInitiateAnalysis() {
        assertThrows(
                AccessDeniedException.class,
                () -> analysisService.analyze(suggestionId)
        );

        assertNoAnalysisCreated();
    }

    @Test
    @WithAnonymousUser
    void anonymousUserCannotInitiateAnalysis() {
        assertThrows(
                AccessDeniedException.class,
                () -> analysisService.analyze(suggestionId)
        );

        assertNoAnalysisCreated();
    }

    @Test
    void disabledStaffAccountCannotInitiateAnalysis() {
        AppUser librarian = userRepository
                .findById(librarianId)
                .orElseThrow();

        librarian.setEnabled(false);

        userRepository.saveAndFlush(librarian);

        assertThrows(
                AccessDeniedException.class,
                () -> analysisService.analyze(suggestionId)
        );

        assertNoAnalysisCreated();
    }

    @Test
    @WithMockUser(
            username = "ai-workflow-nonstaff@library.test",
            roles = "LIBRARIAN"
    )
    void accountMustStillHavePersistedStaffRole() {
        createUser(
                "ai-workflow-nonstaff@library.test",
                "MEMBER"
        );

        assertThrows(
                AccessDeniedException.class,
                () -> analysisService.analyze(suggestionId)
        );

        assertNoAnalysisCreated();
    }

    @Test
    void shouldRejectMissingSuggestion() {
        assertThrows(
                PurchaseSuggestionNotFoundException.class,
                () -> analysisService.analyze(Long.MAX_VALUE)
        );

        verify(provider, never()).analyze(any());
    }

    @Test
    void shouldRejectInvalidSuggestionIdentifiers() {
        assertThrows(
                InvalidPurchaseSuggestionException.class,
                () -> analysisService.analyze(null)
        );

        assertThrows(
                InvalidPurchaseSuggestionException.class,
                () -> analysisService.analyze(0L)
        );

        assertThrows(
                InvalidPurchaseSuggestionException.class,
                () -> analysisService.analyze(-1L)
        );

        assertNoAnalysisCreated();
    }

    @Test
    @WithMockUser(
            username = "ai-workflow-admin@library.test",
            roles = "ADMIN"
    )
    void administratorCanInitiateAnalysis() {
        createUser(
                "ai-workflow-admin@library.test",
                "ADMIN"
        );

        PurchaseSuggestionAnalysisResult result =
                analysisService.analyze(suggestionId);

        assertEquals(
                AiProcessingStatus.COMPLETED,
                result.processingStatus()
        );
    }

    @Test
    void shouldRejectInvocationInsideExistingTransaction() {
        TransactionTemplate transactionTemplate =
                new TransactionTemplate(transactionManager);

        transactionTemplate.executeWithoutResult(status ->
                assertThrows(
                        IllegalTransactionStateException.class,
                        () -> analysisService.analyze(suggestionId)
                )
        );

        assertNoAnalysisCreated();

        verify(provider, never()).analyze(any());
    }

    private AiSuggestionResult latestResult() {
        return aiResultRepository
                .findFirstByPurchaseSuggestion_IdOrderByCreatedAtDescIdDesc(
                        suggestionId
                )
                .orElseThrow();
    }

    private PurchaseSuggestion currentSuggestion() {
        return suggestionRepository
                .findById(suggestionId)
                .orElseThrow();
    }

    private void assertNoAnalysisCreated() {
        assertTrue(
                aiResultRepository
                        .findByPurchaseSuggestion_IdOrderByCreatedAtDescIdDesc(
                                suggestionId
                        )
                        .isEmpty()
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
                "AI Workflow",
                "User"
        );

        user.addRole(role);

        AppUser saved =
                userRepository.saveAndFlush(user);

        createdUserIds.add(saved.getId());

        return saved;
    }
}
