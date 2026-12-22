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
import hr.algebra.librarylendingsystem.service.dto.PurchaseSuggestionHistoryItem;
import hr.algebra.librarylendingsystem.service.dto.PurchaseSuggestionSubmission;
import hr.algebra.librarylendingsystem.service.exception.InvalidPurchaseSuggestionException;
import hr.algebra.librarylendingsystem.service.exception.PurchaseSuggestionNotFoundException;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.test.context.support.WithAnonymousUser;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
@WithMockUser(
        username = "member-details-owner@library.test",
        roles = "MEMBER"
)
class PurchaseSuggestionMemberDetailsIntegrationTests {

    private static final String MEMBER_EMAIL =
            "member-details-owner@library.test";

    private static final String OTHER_MEMBER_EMAIL =
            "member-details-other@library.test";

    private static final String LIBRARIAN_EMAIL =
            "member-details-librarian@library.test";

    private static final String ADMIN_EMAIL =
            "member-details-admin@library.test";

    @Autowired
    private PurchaseSuggestionService service;

    @Autowired
    private PurchaseSuggestionRepository suggestionRepository;

    @Autowired
    private AppUserRepository userRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private EntityManager entityManager;

    private AppUser member;
    private AppUser otherMember;
    private AppUser librarian;
    private Role memberRole;

    private PurchaseSuggestion ownSuggestion;
    private PurchaseSuggestion otherSuggestion;

    @BeforeEach
    void setUp() {
        memberRole = roleRepository.findByName("MEMBER")
                .orElseThrow();

        member = createUser(
                MEMBER_EMAIL,
                "MEMBER"
        );

        otherMember = createUser(
                OTHER_MEMBER_EMAIL,
                "MEMBER"
        );

        librarian = createUser(
                LIBRARIAN_EMAIL,
                "LIBRARIAN"
        );

        createUser(
                ADMIN_EMAIL,
                "ADMIN"
        );

        ownSuggestion = createSuggestion(
                member,
                "Clean Code",
                "A book about maintainable software."
        );

        otherSuggestion = createSuggestion(
                otherMember,
                "Design Patterns",
                "A book about reusable software designs."
        );
    }

    @Test
    void memberCanRetrieveOwnPendingSuggestion() {
        entityManager.flush();
        entityManager.clear();

        PurchaseSuggestionHistoryItem result =
                service.findMySuggestion(
                        ownSuggestion.getId()
                );

        assertEquals(
                ownSuggestion.getId(),
                result.id()
        );

        assertEquals(
                "Clean Code",
                result.suggestedTitle()
        );

        assertEquals(
                "A book about maintainable software.",
                result.description()
        );

        assertEquals(
                PurchaseSuggestionStatus.PENDING,
                result.status()
        );

        assertNotNull(result.submittedAt());

        assertEquals(
                ownSuggestion.getSubmittedAt().toInstant(),
                result.submittedAt().toInstant()
        );

        assertNull(result.reviewedAt());
        assertNull(result.reviewNotes());
    }

    @Test
    void memberCanRetrieveOwnApprovedSuggestion() {
        OffsetDateTime reviewedAt = markReviewed(
                ownSuggestion,
                PurchaseSuggestionStatus.APPROVED,
                "Relevant addition to the collection."
        );

        PurchaseSuggestionHistoryItem result =
                service.findMySuggestion(
                        ownSuggestion.getId()
                );

        assertEquals(
                PurchaseSuggestionStatus.APPROVED,
                result.status()
        );

        assertEquals(
                "Relevant addition to the collection.",
                result.reviewNotes()
        );

        assertEquals(
                reviewedAt.toInstant(),
                result.reviewedAt().toInstant()
        );
    }

    @Test
    void memberCanRetrieveOwnRejectedSuggestion() {
        OffsetDateTime reviewedAt = markReviewed(
                ownSuggestion,
                PurchaseSuggestionStatus.REJECTED,
                "Already represented in the collection."
        );

        PurchaseSuggestionHistoryItem result =
                service.findMySuggestion(
                        ownSuggestion.getId()
                );

        assertEquals(
                PurchaseSuggestionStatus.REJECTED,
                result.status()
        );

        assertEquals(
                "Already represented in the collection.",
                result.reviewNotes()
        );

        assertEquals(
                reviewedAt.toInstant(),
                result.reviewedAt().toInstant()
        );
    }

    @Test
    void memberCanRetrieveReviewedSuggestionWithoutNotes() {
        markReviewed(
                ownSuggestion,
                PurchaseSuggestionStatus.REJECTED,
                null
        );

        PurchaseSuggestionHistoryItem result =
                service.findMySuggestion(
                        ownSuggestion.getId()
                );

        assertEquals(
                PurchaseSuggestionStatus.REJECTED,
                result.status()
        );

        assertNotNull(result.reviewedAt());
        assertNull(result.reviewNotes());
    }

    @Test
    void memberCannotRetrieveAnotherMembersPendingSuggestion() {
        entityManager.flush();
        entityManager.clear();

        PurchaseSuggestionNotFoundException exception =
                assertThrows(
                        PurchaseSuggestionNotFoundException.class,
                        () -> service.findMySuggestion(
                                otherSuggestion.getId()
                        )
                );

        assertEquals(
                "Purchase suggestion not found: "
                        + otherSuggestion.getId(),
                exception.getMessage()
        );
    }

    @Test
    void memberCannotRetrieveAnotherMembersReviewedSuggestion() {
        markReviewed(
                otherSuggestion,
                PurchaseSuggestionStatus.APPROVED,
                "Approved for the other member."
        );

        assertThrows(
                PurchaseSuggestionNotFoundException.class,
                () -> service.findMySuggestion(
                        otherSuggestion.getId()
                )
        );
    }

    @Test
    @WithMockUser(
            username = OTHER_MEMBER_EMAIL,
            roles = "MEMBER"
    )
    void ownershipIsDeterminedFromAuthenticatedMember() {
        PurchaseSuggestionHistoryItem result =
                service.findMySuggestion(
                        otherSuggestion.getId()
                );

        assertEquals(
                otherSuggestion.getId(),
                result.id()
        );

        assertEquals(
                "Design Patterns",
                result.suggestedTitle()
        );

        assertThrows(
                PurchaseSuggestionNotFoundException.class,
                () -> service.findMySuggestion(
                        ownSuggestion.getId()
                )
        );
    }

    @Test
    void missingSuggestionUsesSameNotFoundException() {
        Long missingId = Long.MAX_VALUE;

        PurchaseSuggestionNotFoundException exception =
                assertThrows(
                        PurchaseSuggestionNotFoundException.class,
                        () -> service.findMySuggestion(
                                missingId
                        )
                );

        assertEquals(
                "Purchase suggestion not found: " + missingId,
                exception.getMessage()
        );
    }

    @Test
    void shouldRejectNullSuggestionIdentifier() {
        assertThrows(
                InvalidPurchaseSuggestionException.class,
                () -> service.findMySuggestion(null)
        );
    }

    @Test
    void shouldRejectZeroSuggestionIdentifier() {
        assertThrows(
                InvalidPurchaseSuggestionException.class,
                () -> service.findMySuggestion(0L)
        );
    }

    @Test
    void shouldRejectNegativeSuggestionIdentifier() {
        assertThrows(
                InvalidPurchaseSuggestionException.class,
                () -> service.findMySuggestion(-1L)
        );
    }

    @Test
    @WithAnonymousUser
    void anonymousVisitorCannotRetrieveSuggestion() {
        assertThrows(
                AccessDeniedException.class,
                () -> service.findMySuggestion(
                        ownSuggestion.getId()
                )
        );
    }

    @Test
    @WithMockUser(
            username = LIBRARIAN_EMAIL,
            roles = "LIBRARIAN"
    )
    void librarianWithoutMemberRoleCannotUseMemberDetails() {
        assertThrows(
                AccessDeniedException.class,
                () -> service.findMySuggestion(
                        ownSuggestion.getId()
                )
        );
    }

    @Test
    @WithMockUser(
            username = ADMIN_EMAIL,
            roles = "ADMIN"
    )
    void administratorWithoutMemberRoleCannotUseMemberDetails() {
        assertThrows(
                AccessDeniedException.class,
                () -> service.findMySuggestion(
                        ownSuggestion.getId()
                )
        );
    }

    @Test
    @WithMockUser(
            username = "missing-member-details@library.test",
            roles = "MEMBER"
    )
    void authenticatedMemberMustExistInDatabase() {
        assertThrows(
                AccessDeniedException.class,
                () -> service.findMySuggestion(
                        ownSuggestion.getId()
                )
        );
    }

    @Test
    void disabledMemberCannotRetrieveOwnSuggestion() {
        member.setEnabled(false);

        userRepository.saveAndFlush(member);

        entityManager.clear();

        assertThrows(
                AccessDeniedException.class,
                () -> service.findMySuggestion(
                        ownSuggestion.getId()
                )
        );
    }

    @Test
    void staleMemberAuthorityCannotRetrieveOwnSuggestion() {
        member.removeRole(memberRole);

        member.addRole(
                roleRepository.findByName("LIBRARIAN")
                        .orElseThrow()
        );

        userRepository.saveAndFlush(member);

        entityManager.clear();

        assertThrows(
                AccessDeniedException.class,
                () -> service.findMySuggestion(
                        ownSuggestion.getId()
                )
        );
    }

    @Test
    void memberWithAdditionalStaffRoleCanRetrieveOwnSuggestion() {
        member.addRole(
                roleRepository.findByName("LIBRARIAN")
                        .orElseThrow()
        );

        userRepository.saveAndFlush(member);

        entityManager.clear();

        PurchaseSuggestionHistoryItem result =
                service.findMySuggestion(
                        ownSuggestion.getId()
                );

        assertEquals(
                ownSuggestion.getId(),
                result.id()
        );
    }

    @Test
    void memberCanRetrieveNewlySubmittedSuggestion() {
        PurchaseSuggestionSubmission submitted =
                service.submit(
                        new PurchaseSuggestionCommand(
                                "Effective Java",
                                "Useful Java programming guidance."
                        )
                );

        entityManager.flush();
        entityManager.clear();

        PurchaseSuggestionHistoryItem result =
                service.findMySuggestion(
                        submitted.id()
                );

        assertEquals(
                submitted.id(),
                result.id()
        );

        assertEquals(
                submitted.suggestedTitle(),
                result.suggestedTitle()
        );

        assertEquals(
                submitted.description(),
                result.description()
        );

        assertEquals(
                submitted.status(),
                result.status()
        );

        assertEquals(
                submitted.submittedAt().toInstant(),
                result.submittedAt().toInstant()
        );

        assertNull(result.reviewedAt());
        assertNull(result.reviewNotes());
    }

    @Test
    void individualDetailsMatchMemberHistoryItem() {
        markReviewed(
                ownSuggestion,
                PurchaseSuggestionStatus.APPROVED,
                "Approved after review."
        );

        PurchaseSuggestionHistoryItem details =
                service.findMySuggestion(
                        ownSuggestion.getId()
                );

        PurchaseSuggestionHistoryItem historyItem =
                service.findMySuggestions()
                        .stream()
                        .filter(item ->
                                item.id().equals(
                                        ownSuggestion.getId()
                                )
                        )
                        .findFirst()
                        .orElseThrow();

        assertEquals(
                historyItem,
                details
        );
    }

    @Test
    void retrievingSuggestionDoesNotModifyPersistedData() {
        Long suggestionId = ownSuggestion.getId();

        long initialCount = suggestionRepository.count();

        entityManager.flush();
        entityManager.clear();

        PurchaseSuggestionHistoryItem first =
                service.findMySuggestion(suggestionId);

        PurchaseSuggestionHistoryItem second =
                service.findMySuggestion(suggestionId);

        entityManager.flush();
        entityManager.clear();

        PurchaseSuggestion persisted =
                suggestionRepository.findById(suggestionId)
                        .orElseThrow();

        assertEquals(first, second);

        assertEquals(
                initialCount,
                suggestionRepository.count()
        );

        assertEquals(
                PurchaseSuggestionStatus.PENDING,
                persisted.getStatus()
        );

        assertNull(persisted.getReviewedBy());
        assertNull(persisted.getReviewedAt());
        assertNull(persisted.getReviewNotes());
        assertNull(persisted.getReviewedAiResultId());
        assertNull(persisted.getConfirmedCategories());
        assertNull(persisted.getConfirmedDuplicates());
    }

    private AppUser createUser(
            String email,
            String roleName
    ) {
        Role role = roleRepository.findByName(roleName)
                .orElseThrow();

        AppUser user = new AppUser(
                email,
                "test-password-hash",
                "Member Details",
                "Test User"
        );

        user.addRole(role);

        return userRepository.saveAndFlush(user);
    }

    private PurchaseSuggestion createSuggestion(
            AppUser owner,
            String title,
            String description
    ) {
        return suggestionRepository.saveAndFlush(
                new PurchaseSuggestion(
                        owner,
                        title,
                        description
                )
        );
    }

    private OffsetDateTime markReviewed(
            PurchaseSuggestion suggestion,
            PurchaseSuggestionStatus decision,
            String notes
    ) {
        OffsetDateTime reviewedAt =
                OffsetDateTime.now(ZoneOffset.UTC)
                        .truncatedTo(ChronoUnit.MICROS);

        suggestion.setReviewedBy(librarian);
        suggestion.setReviewedAt(reviewedAt);
        suggestion.setReviewNotes(notes);
        suggestion.setReviewedAiResultId(null);
        suggestion.setConfirmedCategories(List.of());
        suggestion.setConfirmedDuplicates(List.of());
        suggestion.setStatus(decision);

        suggestionRepository.saveAndFlush(suggestion);

        entityManager.clear();

        return reviewedAt;
    }
}