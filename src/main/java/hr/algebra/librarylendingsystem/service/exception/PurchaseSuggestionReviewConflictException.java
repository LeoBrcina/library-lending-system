package hr.algebra.librarylendingsystem.service.exception;

public class PurchaseSuggestionReviewConflictException
        extends RuntimeException {

    public PurchaseSuggestionReviewConflictException() {
        super("This purchase suggestion has already been reviewed.");
    }
}
