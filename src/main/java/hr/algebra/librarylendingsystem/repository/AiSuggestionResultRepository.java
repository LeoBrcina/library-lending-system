package hr.algebra.librarylendingsystem.repository;

import hr.algebra.librarylendingsystem.domain.AiProcessingStatus;
import hr.algebra.librarylendingsystem.domain.AiSuggestionResult;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AiSuggestionResultRepository
        extends JpaRepository<AiSuggestionResult, Long> {

    List<AiSuggestionResult> findByPurchaseSuggestion_IdOrderByCreatedAtDescIdDesc(
            Long purchaseSuggestionId
    );

    Page<AiSuggestionResult> findByPurchaseSuggestion_Id(
            Long purchaseSuggestionId,
            Pageable pageable
    );

    Optional<AiSuggestionResult> findFirstByPurchaseSuggestion_IdOrderByCreatedAtDescIdDesc(
            Long purchaseSuggestionId
    );

    Optional<AiSuggestionResult> findByIdAndPurchaseSuggestion_Id(
            Long analysisId,
            Long purchaseSuggestionId
    );

    List<AiSuggestionResult> findByProcessingStatus(
            AiProcessingStatus processingStatus
    );
}