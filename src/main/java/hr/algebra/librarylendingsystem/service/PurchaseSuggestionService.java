package hr.algebra.librarylendingsystem.service;

import hr.algebra.librarylendingsystem.service.dto.PurchaseSuggestionCommand;
import hr.algebra.librarylendingsystem.service.dto.PurchaseSuggestionHistoryItem;
import hr.algebra.librarylendingsystem.service.dto.PurchaseSuggestionReviewCommand;
import hr.algebra.librarylendingsystem.service.dto.PurchaseSuggestionReviewDetails;
import hr.algebra.librarylendingsystem.service.dto.PurchaseSuggestionSubmission;
import org.springframework.data.domain.Page;

import java.util.List;

public interface PurchaseSuggestionService {

    PurchaseSuggestionSubmission submit(
            PurchaseSuggestionCommand command
    );

    List<PurchaseSuggestionHistoryItem> findMySuggestions();

    Page<PurchaseSuggestionHistoryItem> findMySuggestions(
            int page,
            int size
    );

    PurchaseSuggestionHistoryItem findMySuggestion(
            Long suggestionId
    );

    List<PurchaseSuggestionReviewDetails> findPendingForReview();

    Page<PurchaseSuggestionReviewDetails> findPendingForReview(
            int page,
            int size
    );

    PurchaseSuggestionReviewDetails findReviewDetails(
            Long suggestionId
    );

    PurchaseSuggestionReviewDetails review(
            Long suggestionId,
            PurchaseSuggestionReviewCommand command
    );
}