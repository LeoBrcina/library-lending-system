package hr.algebra.librarylendingsystem.service.ai;

public interface PurchaseSuggestionAiProvider {

    AiProviderMetadata metadata();

    PurchaseSuggestionAnalysisOutput analyze(
            PurchaseSuggestionAnalysisInput input
    );

    default AiProviderExecutionResult execute(
            PurchaseSuggestionAnalysisInput input
    ) {

        return AiProviderExecutionResult
                .withoutReportedModel(
                        analyze(input)
                );
    }
}