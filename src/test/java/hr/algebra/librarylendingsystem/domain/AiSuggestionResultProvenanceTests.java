
package hr.algebra.librarylendingsystem.domain;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AiSuggestionResultProvenanceTests {

    private static final String MODEL =
            "gemini-3.5-flash-lite";

    private static final String PROMPT_VERSION =
            "acquisition-v1";

    private PurchaseSuggestion suggestion;

    @BeforeEach
    void setUp() {

        AppUser member = new AppUser(
                "provenance-test@example.com",
                "test-password-hash",
                "Provenance",
                "Test"
        );

        suggestion = new PurchaseSuggestion(
                member,
                "Clean Code",
                "A book about software development."
        );
    }

    @Test
    void legacyConstructorRetainsUnknownProvenance() {

        AiSuggestionResult result =
                new AiSuggestionResult(suggestion);

        assertThat(result.getProvider()).isNull();
        assertThat(result.getRequestedModel()).isNull();
        assertThat(result.getReportedModel()).isNull();
        assertThat(result.getPromptVersion()).isNull();

        assertThat(result.getProcessingStatus())
                .isEqualTo(AiProcessingStatus.PENDING);
    }

    @Test
    void stubProvenanceContainsNoModelOrPromptMetadata() {

        AiSuggestionResult result =
                new AiSuggestionResult(
                        suggestion,
                        AiProviderType.STUB,
                        null,
                        null
                );

        assertThat(result.getProvider())
                .isEqualTo(AiProviderType.STUB);

        assertThat(result.getRequestedModel()).isNull();
        assertThat(result.getReportedModel()).isNull();
        assertThat(result.getPromptVersion()).isNull();
    }

    @Test
    void geminiProvenanceCapturesRequestedConfiguration() {

        AiSuggestionResult result =
                createGeminiResult();

        assertThat(result.getProvider())
                .isEqualTo(AiProviderType.GEMINI);

        assertThat(result.getRequestedModel())
                .isEqualTo(MODEL);

        assertThat(result.getPromptVersion())
                .isEqualTo(PROMPT_VERSION);

        assertThat(result.getReportedModel()).isNull();
    }

    @Test
    void explicitProvenanceRequiresProvider() {

        assertThatThrownBy(
                () -> new AiSuggestionResult(
                        suggestion,
                        null,
                        null,
                        null
                )
        ).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void stubCannotHaveRequestedModel() {

        assertThatThrownBy(
                () -> new AiSuggestionResult(
                        suggestion,
                        AiProviderType.STUB,
                        MODEL,
                        null
                )
        ).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void stubCannotHavePromptVersion() {

        assertThatThrownBy(
                () -> new AiSuggestionResult(
                        suggestion,
                        AiProviderType.STUB,
                        null,
                        PROMPT_VERSION
                )
        ).isInstanceOf(IllegalArgumentException.class);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {
            " ",
            "invalid model",
            "-gemini",
            "models/gemini"
    })
    void invalidRequestedModelIsRejected(String model) {

        assertThatThrownBy(
                () -> new AiSuggestionResult(
                        suggestion,
                        AiProviderType.GEMINI,
                        model,
                        PROMPT_VERSION
                )
        ).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void excessiveRequestedModelLengthIsRejected() {

        assertThatThrownBy(
                () -> new AiSuggestionResult(
                        suggestion,
                        AiProviderType.GEMINI,
                        "a".repeat(101),
                        PROMPT_VERSION
                )
        ).isInstanceOf(IllegalArgumentException.class);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {
            " ",
            "acquisition version 1",
            "/acquisition-v1",
            "-v1"
    })
    void invalidPromptVersionIsRejected(String version) {

        assertThatThrownBy(
                () -> new AiSuggestionResult(
                        suggestion,
                        AiProviderType.GEMINI,
                        MODEL,
                        version
                )
        ).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void excessivePromptVersionLengthIsRejected() {

        assertThatThrownBy(
                () -> new AiSuggestionResult(
                        suggestion,
                        AiProviderType.GEMINI,
                        MODEL,
                        "a".repeat(51)
                )
        ).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void reportedModelDoesNotReplaceRequestedModel() {

        AiSuggestionResult result =
                createGeminiResult();

        result.recordReportedModel(
                "gemini-reported-revision"
        );

        result.setProcessingStatus(
                AiProcessingStatus.COMPLETED
        );

        assertThat(result.getRequestedModel())
                .isEqualTo(MODEL);

        assertThat(result.getReportedModel())
                .isEqualTo("gemini-reported-revision");
    }

    @Test
    void providerReportedModelMayContainPathSeparator() {

        AiSuggestionResult result =
                createGeminiResult();

        result.recordReportedModel(
                "models/gemini-3.5-flash-lite"
        );

        assertThat(result.getReportedModel())
                .isEqualTo(
                        "models/gemini-3.5-flash-lite"
                );
    }

    @Test
    void reportedModelCanRemainUnknownAfterCompletion() {

        AiSuggestionResult result =
                createGeminiResult();

        result.setProcessingStatus(
                AiProcessingStatus.COMPLETED
        );

        assertThat(result.getReportedModel()).isNull();

        assertThat(result.getRequestedModel())
                .isEqualTo(MODEL);
    }

    @Test
    void failedAttemptCanRetainReportedModel() {

        AiSuggestionResult result =
                createGeminiResult();

        result.recordReportedModel(
                "gemini-reported-revision"
        );

        result.setProcessingStatus(
                AiProcessingStatus.FAILED
        );

        assertThat(result.getReportedModel())
                .isEqualTo("gemini-reported-revision");

        assertThat(result.getProvider())
                .isEqualTo(AiProviderType.GEMINI);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {
            " ",
            "invalid model",
            "https://example.test/model"
    })
    void invalidReportedModelIsRejected(String model) {

        AiSuggestionResult result =
                createGeminiResult();

        assertThatThrownBy(
                () -> result.recordReportedModel(model)
        ).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void excessiveReportedModelLengthIsRejected() {

        AiSuggestionResult result =
                createGeminiResult();

        assertThatThrownBy(
                () -> result.recordReportedModel(
                        "a".repeat(101)
                )
        ).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void reportedModelCannotBeRecordedTwice() {

        AiSuggestionResult result =
                createGeminiResult();

        result.recordReportedModel(
                "first-reported-model"
        );

        assertThatThrownBy(
                () -> result.recordReportedModel(
                        "another-reported-model"
                )
        ).isInstanceOf(IllegalStateException.class);

        assertThat(result.getReportedModel())
                .isEqualTo("first-reported-model");
    }

    @Test
    void stubCannotRecordReportedModel() {

        AiSuggestionResult result =
                new AiSuggestionResult(
                        suggestion,
                        AiProviderType.STUB,
                        null,
                        null
                );

        assertThatThrownBy(
                () -> result.recordReportedModel(MODEL)
        ).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void historicalAttemptCannotRecordReportedModel() {

        AiSuggestionResult result =
                new AiSuggestionResult(suggestion);

        assertThatThrownBy(
                () -> result.recordReportedModel(MODEL)
        ).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void completedAttemptCannotAcquireNewReportedModel() {

        AiSuggestionResult result =
                createGeminiResult();

        result.setProcessingStatus(
                AiProcessingStatus.COMPLETED
        );

        assertThatThrownBy(
                () -> result.recordReportedModel(MODEL)
        ).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void failedAttemptCannotAcquireNewReportedModel() {

        AiSuggestionResult result =
                createGeminiResult();

        result.setProcessingStatus(
                AiProcessingStatus.FAILED
        );

        assertThatThrownBy(
                () -> result.recordReportedModel(MODEL)
        ).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void attemptWithReportedModelCannotReturnToPending() {

        AiSuggestionResult result =
                createGeminiResult();

        result.recordReportedModel(MODEL);

        result.setProcessingStatus(
                AiProcessingStatus.COMPLETED
        );

        assertThatThrownBy(
                () -> result.setProcessingStatus(
                        AiProcessingStatus.PENDING
                )
        ).isInstanceOf(IllegalArgumentException.class);

        assertThat(result.getProcessingStatus())
                .isEqualTo(AiProcessingStatus.COMPLETED);
    }

    @Test
    void maximumMetadataLengthsAreAccepted() {

        AiSuggestionResult result =
                new AiSuggestionResult(
                        suggestion,
                        AiProviderType.GEMINI,
                        "a".repeat(100),
                        "v".repeat(50)
                );

        result.recordReportedModel(
                "b".repeat(100)
        );

        result.setProcessingStatus(
                AiProcessingStatus.COMPLETED
        );

        assertThat(result.getRequestedModel())
                .hasSize(100);

        assertThat(result.getReportedModel())
                .hasSize(100);

        assertThat(result.getPromptVersion())
                .hasSize(50);
    }

    private AiSuggestionResult createGeminiResult() {

        return new AiSuggestionResult(
                suggestion,
                AiProviderType.GEMINI,
                MODEL,
                PROMPT_VERSION
        );
    }
}
