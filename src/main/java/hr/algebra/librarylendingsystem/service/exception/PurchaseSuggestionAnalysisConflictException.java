package hr.algebra.librarylendingsystem.service.exception;

public class PurchaseSuggestionAnalysisConflictException
        extends RuntimeException {

    public PurchaseSuggestionAnalysisConflictException(
            String message
    ) {
        super(message);
    }
}
