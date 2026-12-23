
package hr.algebra.librarylendingsystem.service.ai.gemini;

import hr.algebra.librarylendingsystem.domain.AiProviderType;
import hr.algebra.librarylendingsystem.service.ai.AiProviderExecutionResult;
import hr.algebra.librarylendingsystem.service.ai.AiProviderMetadata;
import hr.algebra.librarylendingsystem.service.ai.PurchaseSuggestionAiProvider;
import hr.algebra.librarylendingsystem.service.ai.PurchaseSuggestionAnalysisInput;
import hr.algebra.librarylendingsystem.service.ai.PurchaseSuggestionAnalysisInput.CatalogCandidate;
import hr.algebra.librarylendingsystem.service.ai.PurchaseSuggestionAnalysisInput.CategoryCandidate;
import hr.algebra.librarylendingsystem.service.ai.PurchaseSuggestionAnalysisOutput;
import hr.algebra.librarylendingsystem.service.ai.PurchaseSuggestionAnalysisOutput.CategoryRecommendation;
import hr.algebra.librarylendingsystem.service.ai.PurchaseSuggestionAnalysisOutput.DuplicateRecommendation;
import hr.algebra.librarylendingsystem.service.ai.gemini.GeminiProviderException.Reason;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.time.Duration;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

class GeminiPurchaseSuggestionAiProviderTests {

    private static final String REQUESTED_MODEL =
            "gemini-3.5-flash-lite";

    private static final String REPORTED_MODEL =
            "gemini-reported-revision";

    private GeminiHttpClient httpClient;

    private GeminiProperties properties;

    private PurchaseSuggestionAiProvider provider;

    private PurchaseSuggestionAnalysisInput input;

    private PurchaseSuggestionAnalysisOutput output;

    @BeforeEach
    void setUp() {

        httpClient = mock(GeminiHttpClient.class);

        properties = createProperties(
                REQUESTED_MODEL
        );

        provider =
                new GeminiPurchaseSuggestionAiProvider(
                        httpClient,
                        properties
                );

        input = new PurchaseSuggestionAnalysisInput(
                "Clean Code",
                "A book about software development.",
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

        output = new PurchaseSuggestionAnalysisOutput(
                List.of(
                        new CategoryRecommendation(
                                "TECHNOLOGY_COMPUTING",
                                0.95
                        )
                ),
                List.of(
                        new DuplicateRecommendation(
                                42L,
                                0.98,
                                "Matching title and bibliographic evidence."
                        )
                )
        );
    }

    @Test
    void metadataIdentifiesGeminiAndConfiguredModel() {

        AiProviderMetadata metadata =
                provider.metadata();

        assertThat(metadata.provider())
                .isEqualTo(AiProviderType.GEMINI);

        assertThat(metadata.requestedModel())
                .isEqualTo(REQUESTED_MODEL);

        assertThat(metadata.promptVersion())
                .isEqualTo(
                        GeminiPromptFactory.PROMPT_VERSION
                );

        verifyNoInteractions(httpClient);
    }

    @Test
    void metadataUsesConfiguredModelInsteadOfHardcodedDefault() {

        GeminiPurchaseSuggestionAiProvider alternative =
                new GeminiPurchaseSuggestionAiProvider(
                        httpClient,
                        createProperties(
                                "gemini-alternative-model"
                        )
                );

        assertThat(
                alternative.metadata().requestedModel()
        ).isEqualTo(
                "gemini-alternative-model"
        );

        assertThat(
                provider.metadata().requestedModel()
        ).isEqualTo(
                REQUESTED_MODEL
        );

        verifyNoInteractions(httpClient);
    }

    @Test
    void constructorRequiresHttpClient() {

        assertThatThrownBy(
                () -> new GeminiPurchaseSuggestionAiProvider(
                        null,
                        properties
                )
        ).isInstanceOf(
                NullPointerException.class
        ).hasMessage(
                "Gemini HTTP client is required."
        );

        verifyNoInteractions(httpClient);
    }

    @Test
    void constructorRequiresConfiguration() {

        assertThatThrownBy(
                () -> new GeminiPurchaseSuggestionAiProvider(
                        httpClient,
                        null
                )
        ).isInstanceOf(
                NullPointerException.class
        ).hasMessage(
                "Gemini properties are required."
        );

        verifyNoInteractions(httpClient);
    }

    @Test
    void executeDelegatesOriginalInputAndPreservesOutput() {

        when(httpClient.analyze(input))
                .thenReturn(
                        new GeminiParsedResponse(
                                output,
                                REPORTED_MODEL
                        )
                );

        AiProviderExecutionResult result =
                provider.execute(input);

        assertThat(result.output())
                .isSameAs(output);

        assertThat(result.reportedModel())
                .isEqualTo(REPORTED_MODEL);

        assertThat(result.output().suggestedCategories())
                .containsExactlyElementsOf(
                        output.suggestedCategories()
                );

        assertThat(result.output().duplicateCandidates())
                .containsExactlyElementsOf(
                        output.duplicateCandidates()
                );

        verify(httpClient, times(1))
                .analyze(same(input));

        verifyNoMoreInteractions(httpClient);
    }

    @Test
    void executePreservesMissingReportedModel() {

        when(httpClient.analyze(input))
                .thenReturn(
                        new GeminiParsedResponse(
                                output,
                                null
                        )
                );

        AiProviderExecutionResult result =
                provider.execute(input);

        assertThat(result.output())
                .isSameAs(output);

        assertThat(result.reportedModel())
                .isNull();

        assertThat(
                provider.metadata().requestedModel()
        ).isEqualTo(
                REQUESTED_MODEL
        );

        verify(httpClient, times(1))
                .analyze(input);

        verifyNoMoreInteractions(httpClient);
    }

    @Test
    void reportedModelDoesNotOverwriteRequestedConfiguration() {

        AiProviderMetadata before =
                provider.metadata();

        when(httpClient.analyze(input))
                .thenReturn(
                        new GeminiParsedResponse(
                                output,
                                "models/gemini-reported-revision"
                        )
                );

        AiProviderExecutionResult result =
                provider.execute(input);

        assertThat(result.reportedModel())
                .isEqualTo(
                        "models/gemini-reported-revision"
                );

        assertThat(provider.metadata())
                .isEqualTo(before);

        assertThat(
                provider.metadata().requestedModel()
        ).isEqualTo(
                REQUESTED_MODEL
        );

        verify(httpClient, times(1))
                .analyze(input);

        verifyNoMoreInteractions(httpClient);
    }

    @Test
    void analyzeCompatibilityMethodReturnsRecommendations() {

        when(httpClient.analyze(input))
                .thenReturn(
                        new GeminiParsedResponse(
                                output,
                                REPORTED_MODEL
                        )
                );

        PurchaseSuggestionAnalysisOutput result =
                provider.analyze(input);

        assertThat(result)
                .isSameAs(output);

        verify(httpClient, times(1))
                .analyze(input);

        verifyNoMoreInteractions(httpClient);
    }

    @Test
    void emptyRecommendationsRemainValidOutput() {

        PurchaseSuggestionAnalysisOutput emptyOutput =
                new PurchaseSuggestionAnalysisOutput(
                        List.of(),
                        List.of()
                );

        when(httpClient.analyze(input))
                .thenReturn(
                        new GeminiParsedResponse(
                                emptyOutput,
                                REPORTED_MODEL
                        )
                );

        AiProviderExecutionResult result =
                provider.execute(input);

        assertThat(result.output().suggestedCategories())
                .isEmpty();

        assertThat(result.output().duplicateCandidates())
                .isEmpty();

        assertThat(result.reportedModel())
                .isEqualTo(REPORTED_MODEL);

        verify(httpClient, times(1))
                .analyze(input);

        verifyNoMoreInteractions(httpClient);
    }

    @Test
    void executeRejectsNullInputBeforeHttpExecution() {

        assertThatThrownBy(
                () -> provider.execute(null)
        ).isInstanceOf(
                NullPointerException.class
        ).hasMessage(
                "Analysis input is required."
        );

        verifyNoInteractions(httpClient);
    }

    @Test
    void analyzeRejectsNullInputBeforeHttpExecution() {

        assertThatThrownBy(
                () -> provider.analyze(null)
        ).isInstanceOf(
                NullPointerException.class
        ).hasMessage(
                "Analysis input is required."
        );

        verifyNoInteractions(httpClient);
    }

    @Test
    void nullTransportResponseIsRejected() {

        when(httpClient.analyze(input))
                .thenReturn(null);

        assertThatThrownBy(
                () -> provider.execute(input)
        ).isInstanceOf(
                NullPointerException.class
        ).hasMessage(
                "Gemini response is required."
        );

        verify(httpClient, times(1))
                .analyze(input);

        verifyNoMoreInteractions(httpClient);
    }

    @Test
    void malformedReportedModelIsRejectedByExecutionContract() {

        when(httpClient.analyze(input))
                .thenReturn(
                        new GeminiParsedResponse(
                                output,
                                "invalid model identifier"
                        )
                );

        assertThatThrownBy(
                () -> provider.execute(input)
        ).isInstanceOf(
                IllegalArgumentException.class
        ).hasMessage(
                "Invalid provider-reported model."
        );

        verify(httpClient, times(1))
                .analyze(input);

        verifyNoMoreInteractions(httpClient);
    }

    @ParameterizedTest
    @EnumSource(Reason.class)
    void providerFailuresPropagateWithoutRetryOrFallback(
            Reason reason
    ) {

        GeminiProviderException failure =
                new GeminiProviderException(reason);

        when(httpClient.analyze(input))
                .thenThrow(failure);

        assertThatThrownBy(
                () -> provider.execute(input)
        ).isSameAs(failure);

        verify(httpClient, times(1))
                .analyze(input);

        verifyNoMoreInteractions(httpClient);
    }

    @Test
    void analyzeCompatibilityMethodAlsoPropagatesFailure() {

        GeminiProviderException failure =
                new GeminiProviderException(
                        Reason.TRANSPORT_FAILURE
                );

        when(httpClient.analyze(input))
                .thenThrow(failure);

        assertThatThrownBy(
                () -> provider.analyze(input)
        ).isSameAs(failure);

        verify(httpClient, times(1))
                .analyze(input);

        verifyNoMoreInteractions(httpClient);
    }

    private GeminiProperties createProperties(
            String model
    ) {

        return new GeminiProperties(
                "synthetic-test-api-key",
                model,
                Duration.ofSeconds(5),
                Duration.ofSeconds(30),
                2048,
                2,
                5,
                50
        );
    }
}
