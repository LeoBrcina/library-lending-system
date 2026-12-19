package hr.algebra.librarylendingsystem.service;

import hr.algebra.librarylendingsystem.domain.AppUser;
import hr.algebra.librarylendingsystem.domain.PurchaseSuggestion;
import hr.algebra.librarylendingsystem.domain.PurchaseSuggestionStatus;
import hr.algebra.librarylendingsystem.repository.AppUserRepository;
import hr.algebra.librarylendingsystem.repository.PurchaseSuggestionRepository;
import hr.algebra.librarylendingsystem.service.dto.PurchaseSuggestionCommand;
import hr.algebra.librarylendingsystem.service.dto.PurchaseSuggestionHistoryItem;
import hr.algebra.librarylendingsystem.service.dto.PurchaseSuggestionReviewCommand;
import hr.algebra.librarylendingsystem.service.dto.PurchaseSuggestionReviewDetails;
import hr.algebra.librarylendingsystem.service.dto.PurchaseSuggestionSubmission;
import hr.algebra.librarylendingsystem.service.exception.InvalidPurchaseSuggestionException;
import hr.algebra.librarylendingsystem.service.exception.PurchaseSuggestionNotFoundException;
import hr.algebra.librarylendingsystem.service.exception.PurchaseSuggestionReviewConflictException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
public class PurchaseSuggestionServiceImpl
        implements PurchaseSuggestionService {

    private static final int MAX_TITLE_LENGTH = 255;
    private static final int MAX_DESCRIPTION_LENGTH = 4000;
    private static final int MAX_REVIEW_NOTES_LENGTH = 2000;

    private final PurchaseSuggestionRepository purchaseSuggestionRepository;
    private final AppUserRepository appUserRepository;

    public PurchaseSuggestionServiceImpl(
            PurchaseSuggestionRepository purchaseSuggestionRepository,
            AppUserRepository appUserRepository
    ) {
        this.purchaseSuggestionRepository = purchaseSuggestionRepository;
        this.appUserRepository = appUserRepository;
    }

    @Override
    @PreAuthorize("hasRole('MEMBER')")
    @Transactional
    public PurchaseSuggestionSubmission submit(
            PurchaseSuggestionCommand command
    ) {
        validateCommand(command);

        AppUser member = findAuthenticatedAccount();

        PurchaseSuggestion suggestion = new PurchaseSuggestion(
                member,
                command.suggestedTitle(),
                command.description()
        );

        PurchaseSuggestion saved =
                purchaseSuggestionRepository.saveAndFlush(suggestion);

        return new PurchaseSuggestionSubmission(
                saved.getId(),
                saved.getSuggestedTitle(),
                saved.getDescription(),
                saved.getStatus(),
                saved.getSubmittedAt()
        );
    }

    @Override
    @PreAuthorize("hasRole('MEMBER')")
    @Transactional(readOnly = true)
    public List<PurchaseSuggestionHistoryItem> findMySuggestions() {
        AppUser member = findAuthenticatedMember();

        return purchaseSuggestionRepository
                .findByMember_IdOrderBySubmittedAtDescIdDesc(
                        member.getId()
                )
                .stream()
                .map(this::toHistoryItem)
                .toList();
    }

    @Override
    @PreAuthorize("hasAnyRole('LIBRARIAN', 'ADMIN')")
    @Transactional(readOnly = true)
    public List<PurchaseSuggestionReviewDetails> findPendingForReview() {
        return purchaseSuggestionRepository
                .findByStatusOrderBySubmittedAtAscIdAsc(
                        PurchaseSuggestionStatus.PENDING
                )
                .stream()
                .map(this::toReviewDetails)
                .toList();
    }

    @Override
    @PreAuthorize("hasAnyRole('LIBRARIAN', 'ADMIN')")
    @Transactional(readOnly = true)
    public PurchaseSuggestionReviewDetails findReviewDetails(
            Long suggestionId
    ) {
        validateSuggestionId(suggestionId);

        PurchaseSuggestion suggestion =
                purchaseSuggestionRepository
                        .findForReviewById(suggestionId)
                        .orElseThrow(() ->
                                new PurchaseSuggestionNotFoundException(
                                        suggestionId
                                )
                        );

        return toReviewDetails(suggestion);
    }

    @Override
    @PreAuthorize("hasAnyRole('LIBRARIAN', 'ADMIN')")
    @Transactional
    public PurchaseSuggestionReviewDetails review(
            Long suggestionId,
            PurchaseSuggestionReviewCommand command
    ) {
        validateSuggestionId(suggestionId);
        validateReviewCommand(command);

        AppUser reviewer = findAuthenticatedAccount();

        PurchaseSuggestion suggestion =
                purchaseSuggestionRepository
                        .findByIdForUpdate(suggestionId)
                        .orElseThrow(() ->
                                new PurchaseSuggestionNotFoundException(
                                        suggestionId
                                )
                        );

        if (suggestion.getStatus()
                != PurchaseSuggestionStatus.PENDING) {
            throw new PurchaseSuggestionReviewConflictException();
        }

        String normalizedNotes = normalizeReviewNotes(
                command.reviewNotes()
        );

        OffsetDateTime reviewedAt =
                OffsetDateTime.now(ZoneOffset.UTC)
                        .truncatedTo(ChronoUnit.MICROS);

        suggestion.setReviewedBy(reviewer);
        suggestion.setReviewedAt(reviewedAt);
        suggestion.setReviewNotes(normalizedNotes);
        suggestion.setStatus(command.decision());

        PurchaseSuggestion saved =
                purchaseSuggestionRepository.saveAndFlush(suggestion);

        return toReviewDetails(saved);
    }

    private PurchaseSuggestionHistoryItem toHistoryItem(
            PurchaseSuggestion suggestion
    ) {
        return new PurchaseSuggestionHistoryItem(
                suggestion.getId(),
                suggestion.getSuggestedTitle(),
                suggestion.getDescription(),
                suggestion.getStatus(),
                suggestion.getSubmittedAt(),
                suggestion.getReviewedAt(),
                suggestion.getReviewNotes()
        );
    }

    private PurchaseSuggestionReviewDetails toReviewDetails(
            PurchaseSuggestion suggestion
    ) {
        AppUser member = suggestion.getMember();
        AppUser reviewer = suggestion.getReviewedBy();

        return new PurchaseSuggestionReviewDetails(
                suggestion.getId(),
                member.getId(),
                member.getEmail(),
                suggestion.getSuggestedTitle(),
                suggestion.getDescription(),
                suggestion.getStatus(),
                suggestion.getSubmittedAt(),
                reviewer == null ? null : reviewer.getId(),
                reviewer == null ? null : reviewer.getEmail(),
                suggestion.getReviewedAt(),
                suggestion.getReviewNotes()
        );
    }

    private void validateCommand(
            PurchaseSuggestionCommand command
    ) {
        if (command == null) {
            throw new InvalidPurchaseSuggestionException(
                    "Purchase suggestion details are required."
            );
        }

        validateRequiredText(
                command.suggestedTitle(),
                MAX_TITLE_LENGTH,
                "Suggested title"
        );

        validateRequiredText(
                command.description(),
                MAX_DESCRIPTION_LENGTH,
                "Description"
        );
    }

    private void validateRequiredText(
            String value,
            int maximumLength,
            String fieldName
    ) {
        if (value == null || value.isBlank()) {
            throw new InvalidPurchaseSuggestionException(
                    fieldName + " is required."
            );
        }

        if (value.trim().length() > maximumLength) {
            throw new InvalidPurchaseSuggestionException(
                    fieldName + " must not exceed "
                            + maximumLength + " characters."
            );
        }
    }

    private void validateSuggestionId(Long suggestionId) {
        if (suggestionId == null || suggestionId <= 0) {
            throw new InvalidPurchaseSuggestionException(
                    "Purchase suggestion ID must be positive."
            );
        }
    }

    private void validateReviewCommand(
            PurchaseSuggestionReviewCommand command
    ) {
        if (command == null) {
            throw new InvalidPurchaseSuggestionException(
                    "Review details are required."
            );
        }

        if (command.decision() != PurchaseSuggestionStatus.APPROVED
                && command.decision() != PurchaseSuggestionStatus.REJECTED) {
            throw new InvalidPurchaseSuggestionException(
                    "Review decision must be APPROVED or REJECTED."
            );
        }

        String notes = command.reviewNotes();

        if (notes != null
                && notes.trim().length() > MAX_REVIEW_NOTES_LENGTH) {
            throw new InvalidPurchaseSuggestionException(
                    "Review notes must not exceed "
                            + MAX_REVIEW_NOTES_LENGTH + " characters."
            );
        }
    }

    private String normalizeReviewNotes(String notes) {
        if (notes == null || notes.isBlank()) {
            return null;
        }

        return notes.trim();
    }

    private AppUser findAuthenticatedMember() {
        Authentication authentication = requireAuthentication();

        return appUserRepository
                .findWithRolesByEmailIgnoreCase(
                        authentication.getName()
                )
                .filter(AppUser::isEnabled)
                .filter(user -> user.getRoles()
                        .stream()
                        .anyMatch(role ->
                                "MEMBER".equals(role.getName())
                        ))
                .orElseThrow(() -> new AccessDeniedException(
                        "The authenticated member account is unavailable."
                ));
    }

    private AppUser findAuthenticatedAccount() {
        Authentication authentication = requireAuthentication();

        return appUserRepository
                .findByEmailIgnoreCase(authentication.getName())
                .filter(AppUser::isEnabled)
                .orElseThrow(() -> new AccessDeniedException(
                        "The authenticated account is unavailable."
                ));
    }

    private Authentication requireAuthentication() {
        Authentication authentication = SecurityContextHolder
                .getContext()
                .getAuthentication();

        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {
            throw new AccessDeniedException(
                    "An authenticated account is required."
            );
        }

        return authentication;
    }
}