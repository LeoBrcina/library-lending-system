package hr.algebra.librarylendingsystem.service.ai.gemini;

import hr.algebra.librarylendingsystem.service.ai.AiProviderExecutionResult;
import hr.algebra.librarylendingsystem.service.ai.AiProviderMetadata;
import hr.algebra.librarylendingsystem.service.ai.PurchaseSuggestionAiProvider;
import hr.algebra.librarylendingsystem.service.ai.PurchaseSuggestionAnalysisInput;
import hr.algebra.librarylendingsystem.service.ai.PurchaseSuggestionAnalysisOutput;

import java.util.Objects;

public class GeminiPurchaseSuggestionAiProvider
        implements PurchaseSuggestionAiProvider {

    private final GeminiHttpClient httpClient;
    private final AiProviderMetadata metadata;

    public GeminiPurchaseSuggestionAiProvider(
            GeminiHttpClient httpClient,
            GeminiProperties properties
    ) {

        this.httpClient = Objects.requireNonNull(
                httpClient,
                "Gemini HTTP client is required."
        );

        Objects.requireNonNull(
                properties,
                "Gemini properties are required."
        );

        this.metadata = AiProviderMetadata.gemini(
                properties.model(),
                GeminiPromptFactory.PROMPT_VERSION
        );
    }

    @Override
    public AiProviderMetadata metadata() {

        return metadata;
    }

    @Override
    public PurchaseSuggestionAnalysisOutput analyze(
            PurchaseSuggestionAnalysisInput input
    ) {

        return execute(input).output();
    }

    @Override
    public AiProviderExecutionResult execute(
            PurchaseSuggestionAnalysisInput input
    ) {

        Objects.requireNonNull(
                input,
                "Analysis input is required."
        );

        GeminiParsedResponse response =
                Objects.requireNonNull(
                        httpClient.analyze(input),
                        "Gemini response is required."
                );

        return new AiProviderExecutionResult(
                response.output(),
                response.reportedModel()
        );
    }
}