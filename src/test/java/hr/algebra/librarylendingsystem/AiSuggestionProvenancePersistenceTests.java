
package hr.algebra.librarylendingsystem;

import hr.algebra.librarylendingsystem.domain.AiProcessingStatus;
import hr.algebra.librarylendingsystem.domain.AiProviderType;
import hr.algebra.librarylendingsystem.domain.AiSuggestionResult;
import hr.algebra.librarylendingsystem.domain.AppUser;
import hr.algebra.librarylendingsystem.domain.PurchaseSuggestion;
import hr.algebra.librarylendingsystem.repository.AiSuggestionResultRepository;
import hr.algebra.librarylendingsystem.repository.AppUserRepository;
import hr.algebra.librarylendingsystem.repository.PurchaseSuggestionRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@Transactional
class AiSuggestionProvenancePersistenceTests {

    private static final String MODEL =
            "gemini-3.5-flash-lite";

    private static final String PROMPT_VERSION =
            "acquisition-v1";

    private static final String REPORTED_MODEL =
            "gemini-reported-revision";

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

    private PurchaseSuggestion suggestion;

    @BeforeEach
    void setUp() {

        AppUser member =
                appUserRepository.saveAndFlush(
                        new AppUser(
                                "provenance-test-"
                                        + UUID.randomUUID()
                                        + "@library.test",
                                "test-password-hash",
                                "Provenance",
                                "Test"
                        )
                );

        suggestion =
                suggestionRepository.saveAndFlush(
                        new PurchaseSuggestion(
                                member,
                                "Clean Code",
                                "A book about software development."
                        )
                );
    }

    @Test
    void historicalPendingAttemptCanRetainUnknownProvenance() {

        AiSuggestionResult result =
                saveAndReload(
                        new AiSuggestionResult(
                                suggestion
                        )
                );

        assertUnknownProvenance(result);

        assertThat(result.getProcessingStatus())
                .isEqualTo(AiProcessingStatus.PENDING);
    }

    @Test
    void historicalCompletedAttemptCanRetainUnknownProvenance() {

        AiSuggestionResult result =
                new AiSuggestionResult(suggestion);

        result.setSuggestedCategories(List.of());
        result.setDuplicateCandidates(List.of());

        result.setProcessingStatus(
                AiProcessingStatus.COMPLETED
        );

        result = saveAndReload(result);

        assertUnknownProvenance(result);

        assertThat(result.getProcessingStatus())
                .isEqualTo(AiProcessingStatus.COMPLETED);
    }

    @Test
    void historicalFailedAttemptCanRetainUnknownProvenance() {

        AiSuggestionResult result =
                new AiSuggestionResult(suggestion);

        result.setProcessingStatus(
                AiProcessingStatus.FAILED
        );

        result = saveAndReload(result);

        assertUnknownProvenance(result);

        assertThat(result.getProcessingStatus())
                .isEqualTo(AiProcessingStatus.FAILED);
    }

    @Test
    void stubProviderIsPersistedWithoutModelMetadata() {

        AiSuggestionResult result =
                saveAndReload(
                        new AiSuggestionResult(
                                suggestion,
                                AiProviderType.STUB,
                                null,
                                null
                        )
                );

        assertThat(result.getProvider())
                .isEqualTo(AiProviderType.STUB);

        assertThat(result.getRequestedModel()).isNull();
        assertThat(result.getReportedModel()).isNull();
        assertThat(result.getPromptVersion()).isNull();
    }

    @Test
    void pendingGeminiAttemptPersistsRequestedConfiguration() {

        AiSuggestionResult result =
                saveAndReload(
                        createGeminiResult()
                );

        assertGeminiConfiguration(result);

        assertThat(result.getReportedModel()).isNull();

        assertThat(result.getProcessingStatus())
                .isEqualTo(AiProcessingStatus.PENDING);
    }

    @Test
    void completedGeminiAttemptPersistsReportedModel() {

        AiSuggestionResult result =
                createGeminiResult();

        result.recordReportedModel(REPORTED_MODEL);

        result.setSuggestedCategories(List.of());
        result.setDuplicateCandidates(List.of());

        result.setProcessingStatus(
                AiProcessingStatus.COMPLETED
        );

        result = saveAndReload(result);

        assertGeminiConfiguration(result);

        assertThat(result.getReportedModel())
                .isEqualTo(REPORTED_MODEL);

        assertThat(result.getProcessingStatus())
                .isEqualTo(AiProcessingStatus.COMPLETED);
    }

    @Test
    void completedGeminiAttemptMayHaveNoReportedModel() {

        AiSuggestionResult result =
                createGeminiResult();

        result.setSuggestedCategories(List.of());
        result.setDuplicateCandidates(List.of());

        result.setProcessingStatus(
                AiProcessingStatus.COMPLETED
        );

        result = saveAndReload(result);

        assertGeminiConfiguration(result);

        assertThat(result.getReportedModel()).isNull();
    }

    @Test
    void failedGeminiAttemptRetainsRequestedConfiguration() {

        AiSuggestionResult result =
                saveAndReload(
                        createGeminiResult()
                );

        result.setProcessingStatus(
                AiProcessingStatus.FAILED
        );

        result = saveAndReload(result);

        assertGeminiConfiguration(result);

        assertThat(result.getReportedModel()).isNull();

        assertThat(result.getProcessingStatus())
                .isEqualTo(AiProcessingStatus.FAILED);
    }

    @Test
    void failedGeminiAttemptMayRetainReportedModel() {

        AiSuggestionResult result =
                createGeminiResult();

        result.recordReportedModel(REPORTED_MODEL);

        result.setProcessingStatus(
                AiProcessingStatus.FAILED
        );

        result = saveAndReload(result);

        assertGeminiConfiguration(result);

        assertThat(result.getReportedModel())
                .isEqualTo(REPORTED_MODEL);

        assertThat(result.getSuggestedCategories())
                .isNull();

        assertThat(result.getDuplicateCandidates())
                .isNull();
    }

    @Test
    void finalizationPreservesPreviouslyRecordedConfiguration() {

        AiSuggestionResult result =
                saveAndReload(
                        createGeminiResult()
                );

        Long originalId = result.getId();

        result.recordReportedModel(REPORTED_MODEL);

        result.setSuggestedCategories(
                List.of(
                        Map.of(
                                "code",
                                "TECHNOLOGY_COMPUTING",
                                "confidence",
                                0.95
                        )
                )
        );

        result.setDuplicateCandidates(List.of());

        result.setProcessingStatus(
                AiProcessingStatus.COMPLETED
        );

        result = saveAndReload(result);

        assertThat(result.getId())
                .isEqualTo(originalId);

        assertGeminiConfiguration(result);

        assertThat(result.getReportedModel())
                .isEqualTo(REPORTED_MODEL);

        assertThat(result.getSuggestedCategories())
                .hasSize(1);

        assertThat(
                result.getSuggestedCategories()
                        .getFirst()
                        .get("code")
        ).isEqualTo("TECHNOLOGY_COMPUTING");
    }

    @Test
    void separateAttemptsRetainIndependentModelSnapshots() {

        AiSuggestionResult first =
                new AiSuggestionResult(
                        suggestion,
                        AiProviderType.GEMINI,
                        "gemini-first-model",
                        "acquisition-v1"
                );

        first.setProcessingStatus(
                AiProcessingStatus.FAILED
        );

        first = aiResultRepository.saveAndFlush(
                first
        );

        AiSuggestionResult second =
                new AiSuggestionResult(
                        suggestion,
                        AiProviderType.GEMINI,
                        "gemini-second-model",
                        "acquisition-v2"
                );

        second.setProcessingStatus(
                AiProcessingStatus.COMPLETED
        );

        second = aiResultRepository.saveAndFlush(
                second
        );

        Long firstId = first.getId();
        Long secondId = second.getId();

        entityManager.clear();

        AiSuggestionResult savedFirst =
                aiResultRepository.findById(firstId)
                        .orElseThrow();

        AiSuggestionResult savedSecond =
                aiResultRepository.findById(secondId)
                        .orElseThrow();

        assertThat(savedFirst.getRequestedModel())
                .isEqualTo("gemini-first-model");

        assertThat(savedFirst.getPromptVersion())
                .isEqualTo("acquisition-v1");

        assertThat(savedSecond.getRequestedModel())
                .isEqualTo("gemini-second-model");

        assertThat(savedSecond.getPromptVersion())
                .isEqualTo("acquisition-v2");
    }

    @Test
    void historicalAndExplicitProvenanceCanCoexist() {

        AiSuggestionResult historical =
                new AiSuggestionResult(suggestion);

        historical.setProcessingStatus(
                AiProcessingStatus.FAILED
        );

        aiResultRepository.saveAndFlush(historical);

        AiSuggestionResult stub =
                new AiSuggestionResult(
                        suggestion,
                        AiProviderType.STUB,
                        null,
                        null
                );

        stub.setProcessingStatus(
                AiProcessingStatus.COMPLETED
        );

        aiResultRepository.saveAndFlush(stub);

        aiResultRepository.saveAndFlush(
                createGeminiResult()
        );

        entityManager.clear();

        List<AiSuggestionResult> results =
                aiResultRepository
                        .findByPurchaseSuggestion_IdOrderByCreatedAtDescIdDesc(
                                suggestion.getId()
                        );

        assertThat(results)
                .hasSize(3);

        assertThat(results)
                .extracting(
                        AiSuggestionResult::getProvider
                )
                .containsExactlyInAnyOrder(
                        null,
                        AiProviderType.STUB,
                        AiProviderType.GEMINI
                );
    }

    @Test
    void databaseStoresProviderAsReadableString() {

        AiSuggestionResult result =
                aiResultRepository.saveAndFlush(
                        createGeminiResult()
                );

        String storedProvider =
                jdbcTemplate.queryForObject(
                        """
                        SELECT provider
                        FROM aisuggestionresults
                        WHERE id = ?
                        """,
                        String.class,
                        result.getId()
                );

        assertThat(storedProvider)
                .isEqualTo("GEMINI");
    }

    @ParameterizedTest
    @CsvSource(
            nullValues = "NULL",
            value = {
                    "UNKNOWN, NULL, NULL, NULL",
                    "gemini, gemini-model, NULL, acquisition-v1",
                    "NULL, gemini-model, NULL, NULL",
                    "NULL, NULL, reported-model, NULL",
                    "NULL, NULL, NULL, acquisition-v1",
                    "STUB, gemini-model, NULL, NULL",
                    "STUB, NULL, reported-model, NULL",
                    "STUB, NULL, NULL, acquisition-v1",
                    "GEMINI, NULL, NULL, acquisition-v1",
                    "GEMINI, gemini-model, NULL, NULL",
                    "GEMINI, '', NULL, acquisition-v1",
                    "GEMINI, gemini-model, NULL, ''",
                    "GEMINI, 'invalid model', NULL, acquisition-v1",
                    "GEMINI, gemini-model, 'invalid model', acquisition-v1",
                    "GEMINI, gemini-model, NULL, 'invalid version'",
                    "GEMINI, gemini-model, '', acquisition-v1"
            }
    )
    void databaseRejectsInvalidProvenanceCombinations(
            String provider,
            String requestedModel,
            String reportedModel,
            String promptVersion
    ) {

        Long id = createLegacyCompletedResultId();

        assertThatThrownBy(
                () -> jdbcTemplate.update(
                        """
                        UPDATE aisuggestionresults
                        SET provider = ?,
                            requestedmodel = ?,
                            reportedmodel = ?,
                            promptversion = ?
                        WHERE id = ?
                        """,
                        provider,
                        requestedModel,
                        reportedModel,
                        promptVersion,
                        id
                )
        ).isInstanceOf(
                DataIntegrityViolationException.class
        ).hasMessageContaining(
                "ck_aisuggestionresults_provenance"
        );
    }

    @Test
    void databaseRejectsReportedModelOnPendingAttempt() {

        AiSuggestionResult result =
                aiResultRepository.saveAndFlush(
                        createGeminiResult()
                );

        assertThatThrownBy(
                () -> jdbcTemplate.update(
                        """
                        UPDATE aisuggestionresults
                        SET reportedmodel = ?
                        WHERE id = ?
                        """,
                        REPORTED_MODEL,
                        result.getId()
                )
        ).isInstanceOf(
                DataIntegrityViolationException.class
        ).hasMessageContaining(
                "ck_aisuggestionresults_reported_model_state"
        );
    }

    @Test
    void prematurelyFlushingReportedModelIsRejected() {

        AiSuggestionResult result =
                aiResultRepository.saveAndFlush(
                        createGeminiResult()
                );

        result.recordReportedModel(
                REPORTED_MODEL
        );

        assertThatThrownBy(
                () -> aiResultRepository.saveAndFlush(
                        result
                )
        ).isInstanceOf(
                DataIntegrityViolationException.class
        ).hasMessageContaining(
                "ck_aisuggestionresults_reported_model_state"
        );
    }

    @Test
    void databaseRejectsExcessiveRequestedModelLength() {

        Long id = createLegacyCompletedResultId();

        assertThatThrownBy(
                () -> jdbcTemplate.update(
                        """
                        UPDATE aisuggestionresults
                        SET provider = 'GEMINI',
                            requestedmodel = ?,
                            promptversion = ?
                        WHERE id = ?
                        """,
                        "a".repeat(101),
                        PROMPT_VERSION,
                        id
                )
        ).isInstanceOf(
                DataIntegrityViolationException.class
        );
    }

    @Test
    void databaseRejectsExcessiveReportedModelLength() {

        Long id = createLegacyCompletedResultId();

        assertThatThrownBy(
                () -> jdbcTemplate.update(
                        """
                        UPDATE aisuggestionresults
                        SET provider = 'GEMINI',
                            requestedmodel = ?,
                            reportedmodel = ?,
                            promptversion = ?
                        WHERE id = ?
                        """,
                        MODEL,
                        "a".repeat(101),
                        PROMPT_VERSION,
                        id
                )
        ).isInstanceOf(
                DataIntegrityViolationException.class
        );
    }

    @Test
    void databaseRejectsExcessivePromptVersionLength() {

        Long id = createLegacyCompletedResultId();

        assertThatThrownBy(
                () -> jdbcTemplate.update(
                        """
                        UPDATE aisuggestionresults
                        SET provider = 'GEMINI',
                            requestedmodel = ?,
                            promptversion = ?
                        WHERE id = ?
                        """,
                        MODEL,
                        "v".repeat(51),
                        id
                )
        ).isInstanceOf(
                DataIntegrityViolationException.class
        );
    }

    private AiSuggestionResult createGeminiResult() {

        return new AiSuggestionResult(
                suggestion,
                AiProviderType.GEMINI,
                MODEL,
                PROMPT_VERSION
        );
    }

    private AiSuggestionResult saveAndReload(
            AiSuggestionResult result
    ) {

        Long id =
                aiResultRepository.saveAndFlush(
                        result
                ).getId();

        entityManager.clear();

        return aiResultRepository.findById(id)
                .orElseThrow();
    }

    private Long createLegacyCompletedResultId() {

        AiSuggestionResult result =
                new AiSuggestionResult(suggestion);

        result.setProcessingStatus(
                AiProcessingStatus.COMPLETED
        );

        return aiResultRepository
                .saveAndFlush(result)
                .getId();
    }

    private void assertUnknownProvenance(
            AiSuggestionResult result
    ) {

        assertThat(result.getProvider()).isNull();
        assertThat(result.getRequestedModel()).isNull();
        assertThat(result.getReportedModel()).isNull();
        assertThat(result.getPromptVersion()).isNull();
    }

    private void assertGeminiConfiguration(
            AiSuggestionResult result
    ) {

        assertThat(result.getProvider())
                .isEqualTo(AiProviderType.GEMINI);

        assertThat(result.getRequestedModel())
                .isEqualTo(MODEL);

        assertThat(result.getPromptVersion())
                .isEqualTo(PROMPT_VERSION);
    }
}
