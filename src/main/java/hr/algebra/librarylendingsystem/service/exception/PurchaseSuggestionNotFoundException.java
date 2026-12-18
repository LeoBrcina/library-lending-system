package hr.algebra.librarylendingsystem.service.exception;

public class PurchaseSuggestionNotFoundException
        extends RuntimeException {

    public PurchaseSuggestionNotFoundException(Long suggestionId) {
        super("Purchase suggestion not found: " + suggestionId);
    }
}
