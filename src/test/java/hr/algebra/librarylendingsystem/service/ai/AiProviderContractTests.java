
package hr.algebra.librarylendingsystem.service.ai;

import hr.algebra.librarylendingsystem.domain.AiProviderType;
import hr.algebra.librarylendingsystem.service.ai
        .PurchaseSuggestionAnalysisInput.CategoryCandidate;
import hr.algebra.librarylendingsystem.service.ai
        .PurchaseSuggestionAnalysisInput.CatalogCandidate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AiProviderContractTests {

    private static final String MODEL =
            "gemini-3.5-flash-lite";

    private static final String PROMPT_VERSION =
            "acquisition-v1";

    private PurchaseSuggestionAnalysisInput input;

    private PurchaseSuggestionAnalysisOutput emptyOutput;

    @BeforeEach
    void setUp() {

        input = new PurchaseSuggestionAnalysisInput(
                "Clean Code",
                "A book about Java programming and software.",
                List.of(
                        new CategoryCandidate(
                                "TECHNOLOGY_COMPUTING",
                                "Technology & Computing"
                        )
                ),
                List.of(
                        new CatalogCandidate(
                                42L,
                                "Clean Code",
                                "Robert C. Martin",
                                "9780132350884"
                        )
                )
        );

        emptyOutput =
                new PurchaseSuggestionAnalysisOutput(
                        List.of(),
                        List.of()
                );
    }

    @Test
    void stubMetadataContainsOnlyProviderIdentity() {

        AiProviderMetadata metadata =
                AiProviderMetadata.stub();

        assertThat(metadata.provider())
                .isEqualTo(AiProviderType.STUB);

        assertThat(metadata.requestedModel())
                .isNull();

        assertThat(metadata.promptVersion())
                .isNull();
    }

    @Test
    void geminiMetadataCapturesRequestedConfiguration() {

        AiProviderMetadata metadata =
                AiProviderMetadata.gemini(
                        MODEL,
                        PROMPT_VERSION
                );

        assertThat(metadata.provider())
                .isEqualTo(AiProviderType.GEMINI);

        assertThat(metadata.requestedModel())
                .isEqualTo(MODEL);

        assertThat(metadata.promptVersion())
                .isEqualTo(PROMPT_VERSION);
    }

    @Test
    void metadataRequiresProviderIdentity() {

        assertThatThrownBy(
                () -> new AiProviderMetadata(
                        null,
                        null,
                        null
                )
        ).isInstanceOf(
                IllegalArgumentException.class
        );
    }

    @Test
    void stubMetadataCannotContainRequestedModel() {

        assertThatThrownBy(
                () -> new AiProviderMetadata(
                        AiProviderType.STUB,
                        MODEL,
                        null
                )
        ).isInstanceOf(
                IllegalArgumentException.class
        );
    }

    @Test
    void stubMetadataCannotContainPromptVersion() {

        assertThatThrownBy(
                () -> new AiProviderMetadata(
                        AiProviderType.STUB,
                        null,
                        PROMPT_VERSION
                )
        ).isInstanceOf(
                IllegalArgumentException.class
        );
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
                () -> AiProviderMetadata.gemini(
                        model,
                        PROMPT_VERSION
                )
        ).isInstanceOf(
                IllegalArgumentException.class
        );
    }

    @Test
    void excessiveRequestedModelLengthIsRejected() {

        assertThatThrownBy(
                () -> AiProviderMetadata.gemini(
                        "a".repeat(101),
                        PROMPT_VERSION
                )
        ).isInstanceOf(
                IllegalArgumentException.class
        );
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {
            " ",
            "invalid version",
            "-v1",
            "/acquisition-v1"
    })
    void invalidPromptVersionIsRejected(String version) {

        assertThatThrownBy(
                () -> AiProviderMetadata.gemini(
                        MODEL,
                        version
                )
        ).isInstanceOf(
                IllegalArgumentException.class
        );
    }

    @Test
    void excessivePromptVersionLengthIsRejected() {

        assertThatThrownBy(
                () -> AiProviderMetadata.gemini(
                        MODEL,
                        "a".repeat(51)
                )
        ).isInstanceOf(
                IllegalArgumentException.class
        );
    }

    @Test
    void maximumInitialMetadataLengthsAreAccepted() {

        AiProviderMetadata metadata =
                AiProviderMetadata.gemini(
                        "a".repeat(100),
                        "v".repeat(50)
                );

        assertThat(metadata.requestedModel())
                .hasSize(100);

        assertThat(metadata.promptVersion())
                .hasSize(50);
    }

    @Test
    void executionResultRequiresAnalysisOutput() {

        assertThatThrownBy(
                () -> new AiProviderExecutionResult(
                        null,
                        MODEL
                )
        ).isInstanceOf(
                IllegalArgumentException.class
        );
    }

    @Test
    void executionResultMayHaveUnknownReportedModel() {

        AiProviderExecutionResult result =
                AiProviderExecutionResult
                        .withoutReportedModel(
                                emptyOutput
                        );

        assertThat(result.output())
                .isSameAs(emptyOutput);

        assertThat(result.reportedModel())
                .isNull();
    }

    @Test
    void executionResultPreservesReportedModel() {

        AiProviderExecutionResult result =
                new AiProviderExecutionResult(
                        emptyOutput,
                        "gemini-reported-revision"
                );

        assertThat(result.output())
                .isSameAs(emptyOutput);

        assertThat(result.reportedModel())
                .isEqualTo(
                        "gemini-reported-revision"
                );
    }

    @Test
    void reportedModelMayContainPathSeparator() {

        AiProviderExecutionResult result =
                new AiProviderExecutionResult(
                        emptyOutput,
                        "models/gemini-3.5-flash-lite"
                );

        assertThat(result.reportedModel())
                .isEqualTo(
                        "models/gemini-3.5-flash-lite"
                );
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "",
            " ",
            "invalid model",
            "-gemini",
            "https://example.test/model"
    })
    void invalidReportedModelIsRejected(String model) {

        assertThatThrownBy(
                () -> new AiProviderExecutionResult(
                        emptyOutput,
                        model
                )
        ).isInstanceOf(
                IllegalArgumentException.class
        );
    }

    @Test
    void excessiveReportedModelLengthIsRejected() {

        assertThatThrownBy(
                () -> new AiProviderExecutionResult(
                        emptyOutput,
                        "a".repeat(101)
                )
        ).isInstanceOf(
                IllegalArgumentException.class
        );
    }

    @Test
    void maximumReportedModelLengthIsAccepted() {

        AiProviderExecutionResult result =
                new AiProviderExecutionResult(
                        emptyOutput,
                        "a".repeat(100)
                );

        assertThat(result.reportedModel())
                .hasSize(100);
    }

    @Test
    void stubExplicitlyIdentifiesItself() {

        PurchaseSuggestionAiProvider provider =
                new StubPurchaseSuggestionAiProvider();

        assertThat(provider.metadata())
                .isEqualTo(
                        AiProviderMetadata.stub()
                );
    }

    @Test
    void stubExecutionPreservesExistingRecommendations() {

        PurchaseSuggestionAiProvider provider =
                new StubPurchaseSuggestionAiProvider();

        PurchaseSuggestionAnalysisOutput original =
                provider.analyze(input);

        AiProviderExecutionResult execution =
                provider.execute(input);

        assertThat(execution.output())
                .isEqualTo(original);

        assertThat(execution.reportedModel())
                .isNull();

        assertThat(
                execution.output()
                        .suggestedCategories()
        ).hasSize(1);

        assertThat(
                execution.output()
                        .duplicateCandidates()
        ).hasSize(1);
    }

    @Test
    void stubMetadataRemainsStableAcrossExecutions() {

        PurchaseSuggestionAiProvider provider =
                new StubPurchaseSuggestionAiProvider();

        AiProviderMetadata before =
                provider.metadata();

        provider.execute(input);

        provider.execute(input);

        assertThat(provider.metadata())
                .isEqualTo(before);
    }

    @Test
    void defaultExecutionDelegatesToAnalyzeExactlyOnce() {

        AtomicInteger calls =
                new AtomicInteger();

        PurchaseSuggestionAiProvider provider =
                new PurchaseSuggestionAiProvider() {

                    @Override
                    public AiProviderMetadata metadata() {

                        return AiProviderMetadata.stub();
                    }

                    @Override
                    public PurchaseSuggestionAnalysisOutput analyze(
                            PurchaseSuggestionAnalysisInput suppliedInput
                    ) {

                        assertThat(suppliedInput)
                                .isSameAs(input);

                        calls.incrementAndGet();

                        return emptyOutput;
                    }
                };

        AiProviderExecutionResult result =
                provider.execute(input);

        assertThat(calls.get())
                .isEqualTo(1);

        assertThat(result.output())
                .isSameAs(emptyOutput);

        assertThat(result.reportedModel())
                .isNull();
    }

    @Test
    void defaultExecutionPreservesProviderFailure() {

        IllegalStateException failure =
                new IllegalStateException(
                        "Simulated provider failure."
                );

        PurchaseSuggestionAiProvider provider =
                new PurchaseSuggestionAiProvider() {

                    @Override
                    public AiProviderMetadata metadata() {

                        return AiProviderMetadata.stub();
                    }

                    @Override
                    public PurchaseSuggestionAnalysisOutput analyze(
                            PurchaseSuggestionAnalysisInput suppliedInput
                    ) {

                        throw failure;
                    }
                };

        assertThatThrownBy(
                () -> provider.execute(input)
        ).isSameAs(failure);
    }
}
