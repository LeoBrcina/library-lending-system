package hr.algebra.librarylendingsystem.service;

import hr.algebra.librarylendingsystem.domain.AppUser;
import hr.algebra.librarylendingsystem.domain.PurchaseSuggestion;
import hr.algebra.librarylendingsystem.repository.AppUserRepository;
import hr.algebra.librarylendingsystem.repository.PurchaseSuggestionRepository;
import hr.algebra.librarylendingsystem.service.dto.PurchaseSuggestionCommand;
import hr.algebra.librarylendingsystem.service.dto.PurchaseSuggestionSubmission;
import hr.algebra.librarylendingsystem.service.exception.InvalidPurchaseSuggestionException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PurchaseSuggestionServiceImpl
        implements PurchaseSuggestionService {

    private static final int MAX_TITLE_LENGTH = 255;
    private static final int MAX_DESCRIPTION_LENGTH = 4000;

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

    private AppUser findAuthenticatedMember() {
        Authentication authentication = SecurityContextHolder
                .getContext()
                .getAuthentication();

        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {
            throw new AccessDeniedException(
                    "Member authentication is required."
            );
        }

        return appUserRepository
                .findByEmailIgnoreCase(authentication.getName())
                .filter(AppUser::isEnabled)
                .orElseThrow(() -> new AccessDeniedException(
                        "The authenticated member account is unavailable."
                ));
    }
}
