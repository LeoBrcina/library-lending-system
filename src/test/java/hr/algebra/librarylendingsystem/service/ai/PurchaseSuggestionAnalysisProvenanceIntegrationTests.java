
package hr.algebra.librarylendingsystem.service.ai;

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
import hr.algebra.librarylendingsystem.service.ai
        .PurchaseSuggestionAnalysisOutput.CategoryRecommendation;
import hr.algebra.librarylendingsystem.service.ai
        .PurchaseSuggestionAnalysisOutput.DuplicateRecommendation;
import hr.algebra.librarylendingsystem.service.dto.PurchaseSuggestionAnalysisResult;
import hr.algebra.librarylendingsystem.service.exception.PurchaseSuggestionAnalysisConflictException;
import hr.algebra.librarylendingsystem.service.exception.PurchaseSuggestionNotFoundException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@SpringBootTest(properties = "library.ai.provider=stub")
@WithMockUser(
        username = "provenance-librarian@library.test",
        roles = "LIBRARIAN"
)
class PurchaseSuggestionAnalysisProvenanceIntegrationTests {

    private static final String REQUESTED_MODEL =
            "gemini-3.5-flash-lite";

    private static final String REPORTED_MODEL =
            "gemini-reported-revision";

    private static final String PROMPT_VERSION =
            "acquisition-v1";

    @Autowired
    private PurchaseSuggestionAnalysisService analysisService;

    @Autowired
    private PurchaseSuggestionRepository suggestionRepository;

    @Autowired
    private AiSuggestionResultRepository aiResultRepository;

    @Autowired
    private AppUserRepository userRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @MockitoBean
    private PurchaseSuggestionAiProvider provider;

    private final List<Long> createdUserIds =
            new ArrayList<>();

    private Long suggestionId;

    private PurchaseSuggestionAnalysisOutput validOutput;

    @BeforeEach
    void setUp() {

        AppUser member = createUser(
                "provenance-member-"
                        + UUID.randomUUID()
                        + "@library.test",
                "MEMBER"
        );

        createUser(
                "provenance-librarian@library.test",
                "LIBRARIAN"
        );

        PurchaseSuggestion suggestion =
                suggestionRepository.saveAndFlush(
                        new PurchaseSuggestion(
                                member,
                                "Clean Code",
                                "A Java programming and software book."
                        )
                );

        suggestionId = suggestion.getId();

        validOutput =
                new PurchaseSuggestionAnalysisOutput(
                        List.of(
                                new CategoryRecommendation(
                                        "TECHNOLOGY_COMPUTING",
                                        0.95
                                )
                        ),
                        List.of()
                );

        when(provider.metadata())
                .thenReturn(geminiMetadata());

        when(provider.execute(any()))
                .thenReturn(
                        new AiProviderExecutionResult(
                                validOutput,
                                REPORTED_MODEL
                        )
                );
    }

    @AfterEach
    void tearDown() {

        if (suggestionId != null) {

            List<Long> analysisIds =
                    aiResultRepository
                            .findByPurchaseSuggestion_IdOrderByCreatedAtDescIdDesc(
                                    suggestionId
                            )
                            .stream()
                            .map(AiSuggestionResult::getId)
                            .toList();

            aiResultRepository.deleteAllById(
                    analysisIds
            );

            suggestionRepository.deleteById(
                    suggestionId
            );
        }

        userRepository.deleteAllById(
                createdUserIds
        );
    }

    @Test
    void pendingAttemptContainsProvenanceBeforeExecution() {

        when(provider.execute(any()))
                .thenAnswer(invocation -> {

                    assertThat(
                            TransactionSynchronizationManager
                                    .isActualTransactionActive()
                    ).isFalse();

                    AiSuggestionResult pending =
                            latestResult();

                    assertThat(
                            pending.getProcessingStatus()
                    ).isEqualTo(
                            AiProcessingStatus.PENDING
                    );

                    assertGeminiMetadata(pending);

                    assertThat(
                            pending.getReportedModel()
                    ).isNull();

                    assertThat(
                            pending.getSuggestedCategories()
                    ).isNull();

                    assertThat(
                            pending.getDuplicateCandidates()
                    ).isNull();

                    return new AiProviderExecutionResult(
                            validOutput,
                            REPORTED_MODEL
                    );
                });

        PurchaseSuggestionAnalysisResult result =
                analysisService.analyze(suggestionId);

        assertThat(result.processingStatus())
                .isEqualTo(
                        AiProcessingStatus.COMPLETED
                );

        verify(provider, times(1)).metadata();

        verify(provider, times(1)).execute(any());
    }

    @Test
    void completedAttemptPersistsRequestedAndReportedModels() {

        PurchaseSuggestionAnalysisResult result =
                analysisService.analyze(suggestionId);

        assertThat(result.processingStatus())
                .isEqualTo(
                        AiProcessingStatus.COMPLETED
                );

        AiSuggestionResult persisted =
                findResult(result.id());

        assertGeminiMetadata(persisted);

        assertThat(
                persisted.getReportedModel()
        ).isEqualTo(REPORTED_MODEL);

        assertThat(
                persisted.getSuggestedCategories()
        ).hasSize(1);

        assertThat(
                persisted.getSuggestedCategories()
                        .getFirst()
                        .get("name")
        ).isEqualTo("Technology & Computing");

        assertThat(
                persisted.getDuplicateCandidates()
        ).isEmpty();
    }

    @Test
    void completedAttemptMayHaveUnknownReportedModel() {

        when(provider.execute(any()))
                .thenReturn(
                        AiProviderExecutionResult
                                .withoutReportedModel(
                                        validOutput
                                )
                );

        PurchaseSuggestionAnalysisResult result =
                analysisService.analyze(suggestionId);

        AiSuggestionResult persisted =
                findResult(result.id());

        assertThat(
                persisted.getProcessingStatus()
        ).isEqualTo(
                AiProcessingStatus.COMPLETED
        );

        assertGeminiMetadata(persisted);

        assertThat(
                persisted.getReportedModel()
        ).isNull();
    }

    @Test
    void failedExecutionRetainsInitialProvenance() {

        when(provider.execute(any()))
                .thenThrow(
                        new IllegalStateException(
                                "Simulated provider failure."
                        )
                );

        PurchaseSuggestionAnalysisResult result =
                analysisService.analyze(suggestionId);

        assertThat(result.processingStatus())
                .isEqualTo(
                        AiProcessingStatus.FAILED
                );

        assertThat(result.output())
                .isNull();

        AiSuggestionResult persisted =
                findResult(result.id());

        assertGeminiMetadata(persisted);

        assertThat(
                persisted.getReportedModel()
        ).isNull();

        assertNoRecommendations(persisted);
    }

    @Test
    void invalidCategoryRetainsReportedModelWithoutRecommendations() {

        PurchaseSuggestionAnalysisOutput invalidOutput =
                new PurchaseSuggestionAnalysisOutput(
                        List.of(
                                new CategoryRecommendation(
                                        "INVENTED_CATEGORY",
                                        0.95
                                )
                        ),
                        List.of()
                );

        when(provider.execute(any()))
                .thenReturn(
                        new AiProviderExecutionResult(
                                invalidOutput,
                                REPORTED_MODEL
                        )
                );

        PurchaseSuggestionAnalysisResult result =
                analysisService.analyze(suggestionId);

        assertThat(result.processingStatus())
                .isEqualTo(
                        AiProcessingStatus.FAILED
                );

        AiSuggestionResult persisted =
                findResult(result.id());

        assertGeminiMetadata(persisted);

        assertThat(
                persisted.getReportedModel()
        ).isEqualTo(REPORTED_MODEL);

        assertNoRecommendations(persisted);
    }

    @Test
    void invalidDuplicateRetainsReportedModelWithoutRecommendations() {

        PurchaseSuggestionAnalysisOutput invalidOutput =
                new PurchaseSuggestionAnalysisOutput(
                        validOutput.suggestedCategories(),
                        List.of(
                                new DuplicateRecommendation(
                                        Long.MAX_VALUE,
                                        0.95,
                                        "Invented catalog candidate."
                                )
                        )
                );

        when(provider.execute(any()))
                .thenReturn(
                        new AiProviderExecutionResult(
                                invalidOutput,
                                REPORTED_MODEL
                        )
                );

        PurchaseSuggestionAnalysisResult result =
                analysisService.analyze(suggestionId);

        AiSuggestionResult persisted =
                findResult(result.id());

        assertThat(
                persisted.getProcessingStatus()
        ).isEqualTo(
                AiProcessingStatus.FAILED
        );

        assertGeminiMetadata(persisted);

        assertThat(
                persisted.getReportedModel()
        ).isEqualTo(REPORTED_MODEL);

        assertNoRecommendations(persisted);
    }

    @Test
    void nullExecutionResultProducesFailedAttempt() {

        when(provider.execute(any()))
                .thenReturn(null);

        PurchaseSuggestionAnalysisResult result =
                analysisService.analyze(suggestionId);

        AiSuggestionResult persisted =
                findResult(result.id());

        assertThat(
                persisted.getProcessingStatus()
        ).isEqualTo(
                AiProcessingStatus.FAILED
        );

        assertGeminiMetadata(persisted);

        assertThat(
                persisted.getReportedModel()
        ).isNull();

        assertNoRecommendations(persisted);
    }

    @Test
    void successfulStubAttemptRecordsOnlyStubIdentity() {

        when(provider.metadata())
                .thenReturn(
                        AiProviderMetadata.stub()
                );

        when(provider.execute(any()))
                .thenReturn(
                        AiProviderExecutionResult
                                .withoutReportedModel(
                                        validOutput
                                )
                );

        PurchaseSuggestionAnalysisResult result =
                analysisService.analyze(suggestionId);

        AiSuggestionResult persisted =
                findResult(result.id());

        assertThat(
                persisted.getProcessingStatus()
        ).isEqualTo(
                AiProcessingStatus.COMPLETED
        );

        assertStubMetadata(persisted);

        assertThat(
                persisted.getSuggestedCategories()
        ).hasSize(1);
    }

    @Test
    void failedStubAttemptRetainsStubIdentity() {

        when(provider.metadata())
                .thenReturn(
                        AiProviderMetadata.stub()
                );

        when(provider.execute(any()))
                .thenThrow(
                        new IllegalStateException(
                                "Simulated stub failure."
                        )
                );

        PurchaseSuggestionAnalysisResult result =
                analysisService.analyze(suggestionId);

        AiSuggestionResult persisted =
                findResult(result.id());

        assertThat(
                persisted.getProcessingStatus()
        ).isEqualTo(
                AiProcessingStatus.FAILED
        );

        assertStubMetadata(persisted);

        assertNoRecommendations(persisted);
    }

    @Test
    void stubReturningReportedModelFailsWithoutPersistingIt() {

        when(provider.metadata())
                .thenReturn(
                        AiProviderMetadata.stub()
                );

        PurchaseSuggestionAnalysisResult result =
                analysisService.analyze(suggestionId);

        AiSuggestionResult persisted =
                findResult(result.id());

        assertThat(
                persisted.getProcessingStatus()
        ).isEqualTo(
                AiProcessingStatus.FAILED
        );

        assertStubMetadata(persisted);

        assertNoRecommendations(persisted);
    }

    @Test
    void eachRetryRetainsItsOwnConfigurationSnapshot() {

        when(provider.metadata())
                .thenReturn(
                        AiProviderMetadata.gemini(
                                "gemini-first-model",
                                "acquisition-v1"
                        ),
                        AiProviderMetadata.gemini(
                                "gemini-second-model",
                                "acquisition-v2"
                        )
                );

        when(provider.execute(any()))
                .thenThrow(
                        new IllegalStateException(
                                "Simulated first-attempt failure."
                        )
                )
                .thenReturn(
                        new AiProviderExecutionResult(
                                validOutput,
                                "gemini-second-reported-model"
                        )
                );

        PurchaseSuggestionAnalysisResult first =
                analysisService.analyze(suggestionId);

        PurchaseSuggestionAnalysisResult second =
                analysisService.analyze(suggestionId);

        AiSuggestionResult firstPersisted =
                findResult(first.id());

        AiSuggestionResult secondPersisted =
                findResult(second.id());

        assertThat(firstPersisted.getId())
                .isNotEqualTo(secondPersisted.getId());

        assertThat(
                firstPersisted.getProcessingStatus()
        ).isEqualTo(
                AiProcessingStatus.FAILED
        );

        assertThat(
                firstPersisted.getRequestedModel()
        ).isEqualTo("gemini-first-model");

        assertThat(
                firstPersisted.getPromptVersion()
        ).isEqualTo("acquisition-v1");

        assertThat(
                firstPersisted.getReportedModel()
        ).isNull();

        assertThat(
                secondPersisted.getProcessingStatus()
        ).isEqualTo(
                AiProcessingStatus.COMPLETED
        );

        assertThat(
                secondPersisted.getRequestedModel()
        ).isEqualTo("gemini-second-model");

        assertThat(
                secondPersisted.getPromptVersion()
        ).isEqualTo("acquisition-v2");

        assertThat(
                secondPersisted.getReportedModel()
        ).isEqualTo(
                "gemini-second-reported-model"
        );

        verify(provider, times(2)).metadata();

        verify(provider, times(2)).execute(any());
    }

    @Test
    void staleAttemptPreservesConfigurationAndRejectsLateMetadata() {

        AtomicBoolean firstExecution =
                new AtomicBoolean(true);

        when(provider.metadata())
                .thenReturn(
                        AiProviderMetadata.gemini(
                                "gemini-original-model",
                                "acquisition-v1"
                        ),
                        AiProviderMetadata.gemini(
                                "gemini-replacement-model",
                                "acquisition-v2"
                        )
                );

        when(provider.execute(any()))
                .thenAnswer(invocation -> {

                    if (firstExecution.getAndSet(false)) {

                        AiSuggestionResult stale =
                                latestResult();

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
                                analysisService.analyze(
                                        suggestionId
                                );

                        assertThat(
                                replacement.processingStatus()
                        ).isEqualTo(
                                AiProcessingStatus.COMPLETED
                        );

                        return new AiProviderExecutionResult(
                                validOutput,
                                "gemini-late-reported-model"
                        );
                    }

                    return new AiProviderExecutionResult(
                            validOutput,
                            "gemini-replacement-reported-model"
                    );
                });

        PurchaseSuggestionAnalysisResult expired =
                analysisService.analyze(suggestionId);

        assertThat(expired.processingStatus())
                .isEqualTo(
                        AiProcessingStatus.FAILED
                );

        assertThat(expired.output())
                .isNull();

        AiSuggestionResult stale =
                findResult(expired.id());

        AiSuggestionResult replacement =
                latestResult();

        assertThat(stale.getId())
                .isNotEqualTo(replacement.getId());

        assertThat(
                stale.getRequestedModel()
        ).isEqualTo(
                "gemini-original-model"
        );

        assertThat(
                stale.getPromptVersion()
        ).isEqualTo("acquisition-v1");

        assertThat(
                stale.getReportedModel()
        ).isNull();

        assertNoRecommendations(stale);

        assertThat(
                replacement.getRequestedModel()
        ).isEqualTo(
                "gemini-replacement-model"
        );

        assertThat(
                replacement.getPromptVersion()
        ).isEqualTo("acquisition-v2");

        assertThat(
                replacement.getReportedModel()
        ).isEqualTo(
                "gemini-replacement-reported-model"
        );

        assertThat(
                replacement.getProcessingStatus()
        ).isEqualTo(
                AiProcessingStatus.COMPLETED
        );
    }

    @Test
    void staleHistoricalAttemptRemainsWithoutInventedProvenance() {

        PurchaseSuggestion suggestion =
                suggestionRepository.findById(
                        suggestionId
                ).orElseThrow();

        AiSuggestionResult historical =
                aiResultRepository.saveAndFlush(
                        new AiSuggestionResult(
                                suggestion
                        )
                );

        jdbcTemplate.update(
                """
                UPDATE aisuggestionresults
                SET createdat =
                    CURRENT_TIMESTAMP
                    - INTERVAL '6 minutes'
                WHERE id = ?
                """,
                historical.getId()
        );

        PurchaseSuggestionAnalysisResult result =
                analysisService.analyze(suggestionId);

        AiSuggestionResult recovered =
                findResult(historical.getId());

        assertThat(
                recovered.getProcessingStatus()
        ).isEqualTo(
                AiProcessingStatus.FAILED
        );

        assertThat(recovered.getProvider())
                .isNull();

        assertThat(recovered.getRequestedModel())
                .isNull();

        assertThat(recovered.getReportedModel())
                .isNull();

        assertThat(recovered.getPromptVersion())
                .isNull();

        assertGeminiMetadata(
                findResult(result.id())
        );
    }

    @Test
    void missingProviderMetadataPreventsAttemptCreation() {

        when(provider.metadata())
                .thenReturn(null);

        assertThatThrownBy(
                () -> analysisService.analyze(
                        suggestionId
                )
        )
                .isInstanceOf(
                        NullPointerException.class
                )
                .hasMessage(
                        "AI provider metadata is required."
                );

        assertNoAnalysisCreated();

        verify(provider, never()).execute(any());
    }

    @Test
    void metadataFailurePreventsAttemptCreation() {

        when(provider.metadata())
                .thenThrow(
                        new IllegalStateException(
                                "Simulated metadata failure."
                        )
                );

        assertThatThrownBy(
                () -> analysisService.analyze(
                        suggestionId
                )
        ).isInstanceOf(
                IllegalStateException.class
        );

        assertNoAnalysisCreated();

        verify(provider, never()).execute(any());
    }

    @Test
    void pendingConflictDoesNotReadProviderMetadata() {

        PurchaseSuggestion suggestion =
                suggestionRepository.findById(
                        suggestionId
                ).orElseThrow();

        AiSuggestionResult pending =
                aiResultRepository.saveAndFlush(
                        new AiSuggestionResult(
                                suggestion,
                                AiProviderType.GEMINI,
                                REQUESTED_MODEL,
                                PROMPT_VERSION
                        )
                );

        assertThatThrownBy(
                () -> analysisService.analyze(
                        suggestionId
                )
        ).isInstanceOf(
                PurchaseSuggestionAnalysisConflictException.class
        );

        verify(provider, never()).metadata();

        verify(provider, never()).execute(any());

        AiSuggestionResult persisted =
                findResult(pending.getId());

        assertThat(
                persisted.getProcessingStatus()
        ).isEqualTo(
                AiProcessingStatus.PENDING
        );

        assertGeminiMetadata(persisted);
    }

    @Test
    void nonexistentSuggestionDoesNotReadProviderMetadata() {

        assertThatThrownBy(
                () -> analysisService.analyze(
                        Long.MAX_VALUE
                )
        ).isInstanceOf(
                PurchaseSuggestionNotFoundException.class
        );

        verify(provider, never()).metadata();

        verify(provider, never()).execute(any());

        assertNoAnalysisCreated();
    }

    @Test
    @WithMockUser(roles = "MEMBER")
    void unauthorizedRequestDoesNotReadProviderMetadata() {

        assertThatThrownBy(
                () -> analysisService.analyze(
                        suggestionId
                )
        ).isInstanceOf(
                AccessDeniedException.class
        );

        verify(provider, never()).metadata();

        verify(provider, never()).execute(any());

        assertNoAnalysisCreated();
    }

    @Test
    void analysisProvenanceDoesNotChangeHumanReviewState() {

        analysisService.analyze(suggestionId);

        PurchaseSuggestion suggestion =
                suggestionRepository.findById(
                        suggestionId
                ).orElseThrow();

        assertThat(suggestion.getStatus())
                .isEqualTo(
                        PurchaseSuggestionStatus.PENDING
                );

        assertThat(suggestion.getReviewedBy())
                .isNull();

        assertThat(suggestion.getReviewedAt())
                .isNull();

        assertThat(suggestion.getReviewedAiResultId())
                .isNull();

        assertThat(suggestion.getConfirmedCategories())
                .isNull();

        assertThat(suggestion.getConfirmedDuplicates())
                .isNull();
    }

    private AiProviderMetadata geminiMetadata() {

        return AiProviderMetadata.gemini(
                REQUESTED_MODEL,
                PROMPT_VERSION
        );
    }

    private AiSuggestionResult findResult(Long id) {

        return aiResultRepository.findById(id)
                .orElseThrow();
    }

    private AiSuggestionResult latestResult() {

        return aiResultRepository
                .findFirstByPurchaseSuggestion_IdOrderByCreatedAtDescIdDesc(
                        suggestionId
                )
                .orElseThrow();
    }

    private void assertGeminiMetadata(
            AiSuggestionResult result
    ) {

        assertThat(result.getProvider())
                .isEqualTo(
                        AiProviderType.GEMINI
                );

        assertThat(result.getRequestedModel())
                .isEqualTo(REQUESTED_MODEL);

        assertThat(result.getPromptVersion())
                .isEqualTo(PROMPT_VERSION);
    }

    private void assertStubMetadata(
            AiSuggestionResult result
    ) {

        assertThat(result.getProvider())
                .isEqualTo(
                        AiProviderType.STUB
                );

        assertThat(result.getRequestedModel())
                .isNull();

        assertThat(result.getReportedModel())
                .isNull();

        assertThat(result.getPromptVersion())
                .isNull();
    }

    private void assertNoRecommendations(
            AiSuggestionResult result
    ) {

        assertThat(
                result.getSuggestedCategories()
        ).isNull();

        assertThat(
                result.getDuplicateCandidates()
        ).isNull();
    }

    private void assertNoAnalysisCreated() {

        assertThat(
                aiResultRepository
                        .findByPurchaseSuggestion_IdOrderByCreatedAtDescIdDesc(
                                suggestionId
                        )
        ).isEmpty();
    }

    private AppUser createUser(
            String email,
            String roleName
    ) {

        Role role =
                roleRepository.findByName(roleName)
                        .orElseThrow();

        AppUser user = new AppUser(
                email,
                "test-password-hash",
                "Provenance",
                "Test"
        );

        user.addRole(role);

        AppUser saved =
                userRepository.saveAndFlush(user);

        createdUserIds.add(saved.getId());

        return saved;
    }
}
