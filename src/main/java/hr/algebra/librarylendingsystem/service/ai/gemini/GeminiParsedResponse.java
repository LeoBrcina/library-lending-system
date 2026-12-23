package hr.algebra.librarylendingsystem.service.ai.gemini;

import hr.algebra.librarylendingsystem.service.ai.PurchaseSuggestionAnalysisOutput;

import java.util.Objects;

public record GeminiParsedResponse(

        PurchaseSuggestionAnalysisOutput output,

        String reportedModel

) {

    public GeminiParsedResponse {

        Objects.requireNonNull(
                output,
                "Analysis output is required."
        );
    }
}