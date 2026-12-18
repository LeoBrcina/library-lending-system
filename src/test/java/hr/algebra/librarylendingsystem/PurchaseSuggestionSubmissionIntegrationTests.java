package hr.algebra.librarylendingsystem;

import hr.algebra.librarylendingsystem.domain.AppUser;
import hr.algebra.librarylendingsystem.domain.PurchaseSuggestion;
import hr.algebra.librarylendingsystem.domain.PurchaseSuggestionStatus;
import hr.algebra.librarylendingsystem.domain.Role;
import hr.algebra.librarylendingsystem.repository.AppUserRepository;
import hr.algebra.librarylendingsystem.repository.PurchaseSuggestionRepository;
import hr.algebra.librarylendingsystem.repository.RoleRepository;
import hr.algebra.librarylendingsystem.service.PurchaseSuggestionService;
import hr.algebra.librarylendingsystem.service.dto.PurchaseSuggestionCommand;
import hr.algebra.librarylendingsystem.service.dto.PurchaseSuggestionSubmission;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.test.context.support.WithAnonymousUser;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class PurchaseSuggestionSubmissionIntegrationTests {

    @Autowired
    private PurchaseSuggestionService purchaseSuggestionService;

    @Autowired
    private PurchaseSuggestionRepository purchaseSuggestionRepository;

    @Autowired
    private AppUserRepository appUserRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    @WithMockUser(
            username = "submission-member@library.test",
            roles = "MEMBER"
    )
    void memberCanSubmitAndPersistSuggestion() {
        AppUser member = createMember(
                "submission-member@library.test",
                true
        );

        PurchaseSuggestionSubmission result =
                purchaseSuggestionService.submit(
                        validCommand()
                );

        assertNotNull(result.id());
        assertNotNull(result.submittedAt());

        assertEquals(
                PurchaseSuggestionStatus.PENDING,
                result.status()
        );

        entityManager.flush();
        entityManager.clear();

        PurchaseSuggestion persisted =
                purchaseSuggestionRepository
                        .findById(result.id())
                        .orElseThrow();

        assertEquals(
                member.getId(),
                persisted.getMember().getId()
        );

        assertEquals(
                "Clean Code",
                persisted.getSuggestedTitle()
        );

        assertEquals(
                "Please add this book to the library.",
                persisted.getDescription()
        );

        assertEquals(
                PurchaseSuggestionStatus.PENDING,
                persisted.getStatus()
        );

        assertNull(persisted.getReviewedBy());
        assertNull(persisted.getReviewedAt());
    }

    @Test
    @WithMockUser(
            username = "librarian@library.test",
            roles = "LIBRARIAN"
    )
    void librarianWithoutMemberRoleCannotSubmit() {
        assertThrows(
                AccessDeniedException.class,
                () -> purchaseSuggestionService.submit(
                        validCommand()
                )
        );
    }

    @Test
    @WithMockUser(
            username = "admin@library.test",
            roles = "ADMIN"
    )
    void administratorWithoutMemberRoleCannotSubmit() {
        assertThrows(
                AccessDeniedException.class,
                () -> purchaseSuggestionService.submit(
                        validCommand()
                )
        );
    }

    @Test
    @WithAnonymousUser
    void anonymousUserCannotSubmit() {
        assertThrows(
                AccessDeniedException.class,
                () -> purchaseSuggestionService.submit(
                        validCommand()
                )
        );
    }

    @Test
    @WithMockUser(
            username = "missing-submission-member@library.test",
            roles = "MEMBER"
    )
    void authenticatedMemberMustExistInDatabase() {
        assertThrows(
                AccessDeniedException.class,
                () -> purchaseSuggestionService.submit(
                        validCommand()
                )
        );
    }

    @Test
    @WithMockUser(
            username = "disabled-submission-member@library.test",
            roles = "MEMBER"
    )
    void disabledMemberCannotSubmit() {
        createMember(
                "disabled-submission-member@library.test",
                false
        );

        assertThrows(
                AccessDeniedException.class,
                () -> purchaseSuggestionService.submit(
                        validCommand()
                )
        );
    }

    private AppUser createMember(
            String email,
            boolean enabled
    ) {
        Role memberRole = roleRepository
                .findByName("MEMBER")
                .orElseThrow();

        AppUser member = new AppUser(
                email,
                "test-password-hash",
                "Submission",
                "Member"
        );

        member.addRole(memberRole);
        member.setEnabled(enabled);

        return appUserRepository.saveAndFlush(member);
    }

    private PurchaseSuggestionCommand validCommand() {
        return new PurchaseSuggestionCommand(
                "Clean Code",
                "Please add this book to the library."
        );
    }
}
