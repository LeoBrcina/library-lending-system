package hr.algebra.librarylendingsystem.service.ai;

public interface PurchaseSuggestionAiProvider {

    PurchaseSuggestionAnalysisOutput analyze(
            PurchaseSuggestionAnalysisInput input
    );
}
