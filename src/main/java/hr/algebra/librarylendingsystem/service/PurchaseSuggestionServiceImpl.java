package hr.algebra.librarylendingsystem.service;

import hr.algebra.librarylendingsystem.domain.AppUser;
import hr.algebra.librarylendingsystem.domain.PurchaseSuggestion;
import hr.algebra.librarylendingsystem.domain.PurchaseSuggestionStatus;
import hr.algebra.librarylendingsystem.repository.AppUserRepository;
import hr.algebra.librarylendingsystem.repository.PurchaseSuggestionRepository;
import hr.algebra.librarylendingsystem.service.dto.PurchaseSuggestionCommand;
import hr.algebra.librarylendingsystem.service.dto.PurchaseSuggestionConfirmation;
import hr.algebra.librarylendingsystem.service.dto.PurchaseSuggestionHistoryItem;
import hr.algebra.librarylendingsystem.service.dto.PurchaseSuggestionReviewCommand;
import hr.algebra.librarylendingsystem.service.dto.PurchaseSuggestionReviewDetails;
import hr.algebra.librarylendingsystem.service.dto.PurchaseSuggestionReviewDetails.ConfirmationDetails;
import hr.algebra.librarylendingsystem.service.dto.PurchaseSuggestionReviewDetails.ConfirmedCategory;
import hr.algebra.librarylendingsystem.service.dto.PurchaseSuggestionReviewDetails.ConfirmedDuplicate;
import hr.algebra.librarylendingsystem.service.dto.PurchaseSuggestionSubmission;
import hr.algebra.librarylendingsystem.service.exception.InvalidPurchaseSuggestionException;
import hr.algebra.librarylendingsystem.service.exception.PurchaseSuggestionNotFoundException;
import hr.algebra.librarylendingsystem.service.exception.PurchaseSuggestionReviewConflictException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class PurchaseSuggestionServiceImpl
        implements PurchaseSuggestionService {

    private static final int MAX_TITLE_LENGTH = 255;
    private static final int MAX_DESCRIPTION_LENGTH = 4000;
    private static final int MAX_REVIEW_NOTES_LENGTH = 2000;

    private static final Set<String> MEMBER_ROLES =
            Set.of("MEMBER");

    private static final Set<String> STAFF_ROLES =
            Set.of("LIBRARIAN", "ADMIN");

    private static final Sort MEMBER_HISTORY_SORT =
            Sort.by(
                    Sort.Direction.DESC,
                    "submittedAt",
                    "id"
            );

    private static final Sort STAFF_QUEUE_SORT =
            Sort.by(
                    Sort.Direction.ASC,
                    "submittedAt",
                    "id"
            );

    private final PurchaseSuggestionRepository purchaseSuggestionRepository;
    private final AppUserRepository appUserRepository;
    private final PurchaseSuggestionConfirmationResolver confirmationResolver;

    public PurchaseSuggestionServiceImpl(
            PurchaseSuggestionRepository purchaseSuggestionRepository,
            AppUserRepository appUserRepository,
            PurchaseSuggestionConfirmationResolver confirmationResolver
    ) {
        this.purchaseSuggestionRepository =
                purchaseSuggestionRepository;

        this.appUserRepository =
                appUserRepository;

        this.confirmationResolver =
                confirmationResolver;
    }

    @Override
    @PreAuthorize("hasRole('MEMBER')")
    @Transactional
    public PurchaseSuggestionSubmission submit(
            PurchaseSuggestionCommand command
    ) {
        validateCommand(command);

        AppUser member = findAuthenticatedMember();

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
    @PreAuthorize("hasRole('MEMBER')")
    @Transactional(readOnly = true)
    public Page<PurchaseSuggestionHistoryItem> findMySuggestions(
            int page,
            int size
    ) {
        AppUser member = findAuthenticatedMember();

        Pageable pageable = PaginationSupport.fixed(
                page,
                size,
                MEMBER_HISTORY_SORT
        );

        return purchaseSuggestionRepository
                .findByMember_Id(
                        member.getId(),
                        pageable
                )
                .map(this::toHistoryItem);
    }

    @Override
    @PreAuthorize("hasRole('MEMBER')")
    @Transactional(readOnly = true)
    public PurchaseSuggestionHistoryItem findMySuggestion(
            Long suggestionId
    ) {
        validateSuggestionId(suggestionId);

        AppUser member = findAuthenticatedMember();

        PurchaseSuggestion suggestion =
                purchaseSuggestionRepository
                        .findByIdAndMember_Id(
                                suggestionId,
                                member.getId()
                        )
                        .orElseThrow(() ->
                                new PurchaseSuggestionNotFoundException(
                                        suggestionId
                                )
                        );

        return toHistoryItem(suggestion);
    }

    @Override
    @PreAuthorize("hasAnyRole('LIBRARIAN', 'ADMIN')")
    @Transactional(readOnly = true)
    public List<PurchaseSuggestionReviewDetails> findPendingForReview() {
        findAuthenticatedStaff();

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
    public Page<PurchaseSuggestionReviewDetails> findPendingForReview(
            int page,
            int size
    ) {
        findAuthenticatedStaff();

        Pageable pageable = PaginationSupport.fixed(
                page,
                size,
                STAFF_QUEUE_SORT
        );

        return purchaseSuggestionRepository
                .findByStatus(
                        PurchaseSuggestionStatus.PENDING,
                        pageable
                )
                .map(this::toReviewDetails);
    }

    @Override
    @PreAuthorize("hasAnyRole('LIBRARIAN', 'ADMIN')")
    @Transactional(readOnly = true)
    public PurchaseSuggestionReviewDetails findReviewDetails(
            Long suggestionId
    ) {
        validateSuggestionId(suggestionId);

        findAuthenticatedStaff();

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

        AppUser reviewer = findAuthenticatedStaff();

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

        PurchaseSuggestionConfirmation confirmation =
                confirmationResolver.resolve(
                        suggestionId,
                        command.reviewedAiResultId(),
                        command.confirmedCategoryCodes(),
                        command.confirmedDuplicateTitleIds()
                );

        String normalizedNotes = normalizeReviewNotes(
                command.reviewNotes()
        );

        OffsetDateTime reviewedAt =
                OffsetDateTime.now(ZoneOffset.UTC)
                        .truncatedTo(ChronoUnit.MICROS);

        suggestion.setReviewedBy(reviewer);
        suggestion.setReviewedAt(reviewedAt);
        suggestion.setReviewNotes(normalizedNotes);

        suggestion.setReviewedAiResultId(
                confirmation.reviewedAiResultId()
        );

        suggestion.setConfirmedCategories(
                confirmation.confirmedCategories()
        );

        suggestion.setConfirmedDuplicates(
                confirmation.confirmedDuplicates()
        );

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
                suggestion.getReviewNotes(),
                toConfirmationDetails(suggestion)
        );
    }

    private ConfirmationDetails toConfirmationDetails(
            PurchaseSuggestion suggestion
    ) {
        List<Map<String, Object>> categories =
                suggestion.getConfirmedCategories();

        List<Map<String, Object>> duplicates =
                suggestion.getConfirmedDuplicates();

        if (categories == null && duplicates == null) {
            return null;
        }

        if (categories == null || duplicates == null) {
            throw new IllegalStateException(
                    "Stored confirmation data is incomplete."
            );
        }

        List<ConfirmedCategory> confirmedCategories =
                categories.stream()
                        .map(category -> new ConfirmedCategory(
                                requiredSnapshotText(category, "code"),
                                requiredSnapshotText(category, "name")
                        ))
                        .toList();

        List<ConfirmedDuplicate> confirmedDuplicates =
                duplicates.stream()
                        .map(duplicate -> new ConfirmedDuplicate(
                                requiredSnapshotIdentifier(
                                        duplicate,
                                        "titleId"
                                ),
                                requiredSnapshotText(
                                        duplicate,
                                        "title"
                                )
                        ))
                        .toList();

        return new ConfirmationDetails(
                suggestion.getReviewedAiResultId(),
                confirmedCategories,
                confirmedDuplicates
        );
    }

    private String requiredSnapshotText(
            Map<String, Object> snapshot,
            String key
    ) {
        Object value = snapshot == null
                ? null
                : snapshot.get(key);

        if (!(value instanceof String text)
                || text.isBlank()) {

            throw new IllegalStateException(
                    "Invalid stored confirmation text: " + key
            );
        }

        return text;
    }

    private Long requiredSnapshotIdentifier(
            Map<String, Object> snapshot,
            String key
    ) {
        Object value = snapshot == null
                ? null
                : snapshot.get(key);

        if (!(value instanceof Number number)) {
            throw new IllegalStateException(
                    "Invalid stored confirmation identifier: " + key
            );
        }

        try {
            long identifier = new BigDecimal(
                    number.toString()
            ).longValueExact();

            if (identifier <= 0) {
                throw new IllegalStateException(
                        "Invalid stored confirmation identifier: " + key
                );
            }

            return identifier;

        } catch (ArithmeticException
                 | NumberFormatException exception) {

            throw new IllegalStateException(
                    "Invalid stored confirmation identifier: " + key,
                    exception
            );
        }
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
                && command.decision()
                != PurchaseSuggestionStatus.REJECTED) {

            throw new InvalidPurchaseSuggestionException(
                    "Review decision must be APPROVED or REJECTED."
            );
        }

        String notes = command.reviewNotes();

        if (notes != null
                && notes.trim().length()
                > MAX_REVIEW_NOTES_LENGTH) {

            throw new InvalidPurchaseSuggestionException(
                    "Review notes must not exceed "
                            + MAX_REVIEW_NOTES_LENGTH
                            + " characters."
            );
        }

        if (command.confirmedCategoryCodes() == null) {
            throw new InvalidPurchaseSuggestionException(
                    "Confirmed categories must be provided."
            );
        }

        if (command.confirmedDuplicateTitleIds() == null) {
            throw new InvalidPurchaseSuggestionException(
                    "Confirmed duplicate titles must be provided."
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
        return findAuthenticatedAccountWithRoles(
                MEMBER_ROLES,
                "The authenticated member account is unavailable."
        );
    }

    private AppUser findAuthenticatedStaff() {
        return findAuthenticatedAccountWithRoles(
                STAFF_ROLES,
                "The authenticated staff account is unavailable."
        );
    }

    private AppUser findAuthenticatedAccountWithRoles(
            Set<String> allowedRoles,
            String denialMessage
    ) {
        Authentication authentication = requireAuthentication();

        return appUserRepository
                .findWithRolesByEmailIgnoreCase(
                        authentication.getName()
                )
                .filter(AppUser::isEnabled)
                .filter(user -> user.getRoles()
                        .stream()
                        .anyMatch(role ->
                                allowedRoles.contains(role.getName())
                        ))
                .orElseThrow(() ->
                        new AccessDeniedException(denialMessage)
                );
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