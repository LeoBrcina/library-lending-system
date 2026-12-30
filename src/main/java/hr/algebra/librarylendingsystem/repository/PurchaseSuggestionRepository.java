package hr.algebra.librarylendingsystem.repository;

import hr.algebra.librarylendingsystem.domain.PurchaseSuggestion;
import hr.algebra.librarylendingsystem.domain.PurchaseSuggestionStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface PurchaseSuggestionRepository
        extends JpaRepository<PurchaseSuggestion, Long> {

    List<PurchaseSuggestion> findByMember_IdOrderBySubmittedAtDesc(
            Long memberId
    );

    List<PurchaseSuggestion> findByMember_IdOrderBySubmittedAtDescIdDesc(
            Long memberId
    );

    Page<PurchaseSuggestion> findByMember_Id(
            Long memberId,
            Pageable pageable
    );

    Optional<PurchaseSuggestion> findByIdAndMember_Id(
            Long suggestionId,
            Long memberId
    );

    @EntityGraph(attributePaths = "member")
    List<PurchaseSuggestion> findByStatusOrderBySubmittedAtAscIdAsc(
            PurchaseSuggestionStatus status
    );

    @EntityGraph(attributePaths = "member")
    Page<PurchaseSuggestion> findByStatus(
            PurchaseSuggestionStatus status,
            Pageable pageable
    );

    List<PurchaseSuggestion> findByReviewedBy_IdOrderByReviewedAtDesc(
            Long reviewerId
    );

    @EntityGraph(attributePaths = {"member", "reviewedBy"})
    @Query("""
            SELECT suggestion
            FROM PurchaseSuggestion suggestion
            WHERE suggestion.id = :suggestionId
            """)
    Optional<PurchaseSuggestion> findForReviewById(
            @Param("suggestionId") Long suggestionId
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT suggestion
            FROM PurchaseSuggestion suggestion
            WHERE suggestion.id = :suggestionId
            """)
    Optional<PurchaseSuggestion> findByIdForUpdate(
            @Param("suggestionId") Long suggestionId
    );
}