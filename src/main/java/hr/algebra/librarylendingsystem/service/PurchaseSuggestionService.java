package hr.algebra.librarylendingsystem.service;

import hr.algebra.librarylendingsystem.service.dto.PurchaseSuggestionCommand;
import hr.algebra.librarylendingsystem.service.dto.PurchaseSuggestionSubmission;

public interface PurchaseSuggestionService {

    PurchaseSuggestionSubmission submit(
            PurchaseSuggestionCommand command
    );
}
