package hr.algebra.librarylendingsystem.service.exception;

public class PurchaseSuggestionAnalysisNotFoundException
        extends RuntimeException {

    public PurchaseSuggestionAnalysisNotFoundException(
            Long suggestionId,
            Long analysisId
    ) {
        super(
                "AI analysis " + analysisId
                        + " not found for purchase suggestion "
                        + suggestionId + "."
        );
    }
}