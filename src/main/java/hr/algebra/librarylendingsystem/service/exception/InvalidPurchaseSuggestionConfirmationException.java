package hr.algebra.librarylendingsystem.service.exception;

public class InvalidPurchaseSuggestionConfirmationException
        extends InvalidPurchaseSuggestionException {

    public InvalidPurchaseSuggestionConfirmationException(
            String message
    ) {
        super(message);
    }
}