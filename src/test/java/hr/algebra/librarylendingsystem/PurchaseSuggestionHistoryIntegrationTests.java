package hr.algebra.librarylendingsystem;

import hr.algebra.librarylendingsystem.domain.AppUser;
import hr.algebra.librarylendingsystem.domain.PurchaseSuggestion;
import hr.algebra.librarylendingsystem.domain.PurchaseSuggestionStatus;
import hr.algebra.librarylendingsystem.domain.Role;
import hr.algebra.librarylendingsystem.repository.AppUserRepository;
import hr.algebra.librarylendingsystem.repository.PurchaseSuggestionRepository;
import hr.algebra.librarylendingsystem.repository.RoleRepository;
import hr.algebra.librarylendingsystem.service.PurchaseSuggestionService;
import hr.algebra.librarylendingsystem.service.dto.PurchaseSuggestionHistoryItem;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.test.context.support.WithAnonymousUser;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class PurchaseSuggestionHistoryIntegrationTests {

    private static final String MEMBER_EMAIL =
            "history-member@library.test";

    private static final String OTHER_MEMBER_EMAIL =
            "history-other-member@library.test";

    private static final String LIBRARIAN_EMAIL =
            "history-librarian@library.test";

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

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    @WithMockUser(
            username = MEMBER_EMAIL,
            roles = "MEMBER"
    )
    void shouldReturnCompletePendingSuggestionHistory() {
        AppUser member = createUser(
                MEMBER_EMAIL,
                "MEMBER",
                true
        );

        PurchaseSuggestion suggestion = createSuggestion(
                member,
                "Clean Code"
        );

        OffsetDateTime submittedAt =
                OffsetDateTime.parse("2026-12-01T10:00:00Z");

        setSubmittedAt(
                suggestion.getId(),
                submittedAt
        );

        entityManager.clear();

        List<PurchaseSuggestionHistoryItem> history =
                purchaseSuggestionService.findMySuggestions();

        assertEquals(1, history.size());

        PurchaseSuggestionHistoryItem item =
                history.getFirst();

        assertEquals(suggestion.getId(), item.id());
        assertEquals("Clean Code", item.suggestedTitle());
        assertEquals(
                "Please add this book to the library.",
                item.description()
        );
        assertEquals(
                PurchaseSuggestionStatus.PENDING,
                item.status()
        );
        assertEquals(
                submittedAt.toInstant(),
                item.submittedAt().toInstant()
        );

        assertNull(item.reviewedAt());
        assertNull(item.reviewNotes());
    }

    @Test
    @WithMockUser(
            username = MEMBER_EMAIL,
            roles = "MEMBER"
    )
    void shouldIncludeApprovedAndRejectedSuggestions() {
        AppUser member = createUser(
                MEMBER_EMAIL,
                "MEMBER",
                true
        );

        AppUser librarian = createUser(
                LIBRARIAN_EMAIL,
                "LIBRARIAN",
                true
        );

        PurchaseSuggestion approved = createSuggestion(
                member,
                "Clean Code"
        );

        PurchaseSuggestion rejected = createSuggestion(
                member,
                "Duplicate Book"
        );

        PurchaseSuggestion pending = createSuggestion(
                member,
                "Design Patterns"
        );

        OffsetDateTime reviewedAt =
                OffsetDateTime.parse("2026-12-18T12:00:00Z");

        reviewSuggestion(
                approved,
                librarian,
                PurchaseSuggestionStatus.APPROVED,
                reviewedAt,
                "Approved for future acquisition."
        );

        reviewSuggestion(
                rejected,
                librarian,
                PurchaseSuggestionStatus.REJECTED,
                reviewedAt,
                "The library already has this title."
        );

        entityManager.clear();

        List<PurchaseSuggestionHistoryItem> history =
                purchaseSuggestionService.findMySuggestions();

        assertEquals(3, history.size());

        PurchaseSuggestionHistoryItem approvedItem =
                findHistoryItem(history, approved.getId());

        PurchaseSuggestionHistoryItem rejectedItem =
                findHistoryItem(history, rejected.getId());

        PurchaseSuggestionHistoryItem pendingItem =
                findHistoryItem(history, pending.getId());

        assertEquals(
                PurchaseSuggestionStatus.APPROVED,
                approvedItem.status()
        );

        assertEquals(
                "Approved for future acquisition.",
                approvedItem.reviewNotes()
        );

        assertEquals(
                reviewedAt.toInstant(),
                approvedItem.reviewedAt().toInstant()
        );

        assertEquals(
                PurchaseSuggestionStatus.REJECTED,
                rejectedItem.status()
        );

        assertEquals(
                "The library already has this title.",
                rejectedItem.reviewNotes()
        );

        assertEquals(
                reviewedAt.toInstant(),
                rejectedItem.reviewedAt().toInstant()
        );

        assertEquals(
                PurchaseSuggestionStatus.PENDING,
                pendingItem.status()
        );

        assertNull(pendingItem.reviewedAt());
        assertNull(pendingItem.reviewNotes());
    }

    @Test
    @WithMockUser(
            username = MEMBER_EMAIL,
            roles = "MEMBER"
    )
    void shouldExcludeSuggestionsBelongingToOtherMembers() {
        AppUser member = createUser(
                MEMBER_EMAIL,
                "MEMBER",
                true
        );

        AppUser otherMember = createUser(
                OTHER_MEMBER_EMAIL,
                "MEMBER",
                true
        );

        PurchaseSuggestion ownSuggestion =
                createSuggestion(member, "Clean Code");

        PurchaseSuggestion otherSuggestion =
                createSuggestion(otherMember, "Private Suggestion");

        entityManager.clear();

        List<PurchaseSuggestionHistoryItem> history =
                purchaseSuggestionService.findMySuggestions();

        assertEquals(1, history.size());

        assertEquals(
                ownSuggestion.getId(),
                history.getFirst().id()
        );

        assertTrue(
                history.stream()
                        .noneMatch(item ->
                                item.id().equals(otherSuggestion.getId())
                        )
        );
    }

    @Test
    @WithMockUser(
            username = MEMBER_EMAIL,
            roles = "MEMBER"
    )
    void shouldOrderSuggestionsByNewestSubmissionFirst() {
        AppUser member = createUser(
                MEMBER_EMAIL,
                "MEMBER",
                true
        );

        PurchaseSuggestion newest =
                createSuggestion(member, "Newest Book");

        PurchaseSuggestion oldest =
                createSuggestion(member, "Oldest Book");

        PurchaseSuggestion middle =
                createSuggestion(member, "Middle Book");

        setSubmittedAt(
                newest.getId(),
                OffsetDateTime.parse("2026-12-03T10:00:00Z")
        );

        setSubmittedAt(
                oldest.getId(),
                OffsetDateTime.parse("2026-12-01T10:00:00Z")
        );

        setSubmittedAt(
                middle.getId(),
                OffsetDateTime.parse("2026-12-02T10:00:00Z")
        );

        entityManager.clear();

        List<Long> actualOrder =
                purchaseSuggestionService.findMySuggestions()
                        .stream()
                        .map(PurchaseSuggestionHistoryItem::id)
                        .toList();

        assertEquals(
                List.of(
                        newest.getId(),
                        middle.getId(),
                        oldest.getId()
                ),
                actualOrder
        );
    }

    @Test
    @WithMockUser(
            username = MEMBER_EMAIL,
            roles = "MEMBER"
    )
    void shouldUseDescendingIdWhenSubmissionTimestampsMatch() {
        AppUser member = createUser(
                MEMBER_EMAIL,
                "MEMBER",
                true
        );

        PurchaseSuggestion first =
                createSuggestion(member, "First Book");

        PurchaseSuggestion second =
                createSuggestion(member, "Second Book");

        PurchaseSuggestion third =
                createSuggestion(member, "Third Book");

        OffsetDateTime sameTimestamp =
                OffsetDateTime.parse("2026-12-01T10:00:00Z");

        setSubmittedAt(first.getId(), sameTimestamp);
        setSubmittedAt(second.getId(), sameTimestamp);
        setSubmittedAt(third.getId(), sameTimestamp);

        entityManager.clear();

        List<Long> actualOrder =
                purchaseSuggestionService.findMySuggestions()
                        .stream()
                        .map(PurchaseSuggestionHistoryItem::id)
                        .toList();

        assertEquals(
                List.of(
                        third.getId(),
                        second.getId(),
                        first.getId()
                ),
                actualOrder
        );
    }

    @Test
    @WithMockUser(
            username = MEMBER_EMAIL,
            roles = "MEMBER"
    )
    void shouldReturnEmptyHistoryWhenMemberHasNoSuggestions() {
        createUser(
                MEMBER_EMAIL,
                "MEMBER",
                true
        );

        AppUser otherMember = createUser(
                OTHER_MEMBER_EMAIL,
                "MEMBER",
                true
        );

        createSuggestion(
                otherMember,
                "Another Member's Book"
        );

        entityManager.clear();

        assertTrue(
                purchaseSuggestionService.findMySuggestions()
                        .isEmpty()
        );
    }

    @Test
    @WithAnonymousUser
    void anonymousUserCannotReadMemberHistory() {
        assertThrows(
                AccessDeniedException.class,
                () -> purchaseSuggestionService.findMySuggestions()
        );
    }

    @Test
    @WithMockUser(
            username = LIBRARIAN_EMAIL,
            roles = "LIBRARIAN"
    )
    void librarianWithoutMemberAuthorityCannotReadMemberHistory() {
        createUser(
                LIBRARIAN_EMAIL,
                "LIBRARIAN",
                true
        );

        assertThrows(
                AccessDeniedException.class,
                () -> purchaseSuggestionService.findMySuggestions()
        );
    }

    @Test
    @WithMockUser(
            username = "history-admin@library.test",
            roles = "ADMIN"
    )
    void administratorWithoutMemberAuthorityCannotReadMemberHistory() {
        createUser(
                "history-admin@library.test",
                "ADMIN",
                true
        );

        assertThrows(
                AccessDeniedException.class,
                () -> purchaseSuggestionService.findMySuggestions()
        );
    }

    @Test
    @WithMockUser(
            username = "history-missing-member@library.test",
            roles = "MEMBER"
    )
    void authenticatedMemberMustExistInDatabase() {
        assertThrows(
                AccessDeniedException.class,
                () -> purchaseSuggestionService.findMySuggestions()
        );
    }

    @Test
    @WithMockUser(
            username = MEMBER_EMAIL,
            roles = "MEMBER"
    )
    void disabledMemberCannotReadHistory() {
        AppUser member = createUser(
                MEMBER_EMAIL,
                "MEMBER",
                false
        );

        createSuggestion(
                member,
                "Existing Suggestion"
        );

        entityManager.clear();

        assertThrows(
                AccessDeniedException.class,
                () -> purchaseSuggestionService.findMySuggestions()
        );
    }

    @Test
    @WithMockUser(
            username = MEMBER_EMAIL,
            roles = "MEMBER"
    )
    void staleMemberAuthorityCannotReadHistory() {
        AppUser member = createUser(
                MEMBER_EMAIL,
                "MEMBER",
                true
        );

        createSuggestion(
                member,
                "Existing Suggestion"
        );

        Role memberRole = roleRepository
                .findByName("MEMBER")
                .orElseThrow();

        Role librarianRole = roleRepository
                .findByName("LIBRARIAN")
                .orElseThrow();

        member.removeRole(memberRole);
        member.addRole(librarianRole);

        appUserRepository.saveAndFlush(member);

        entityManager.clear();

        assertThrows(
                AccessDeniedException.class,
                () -> purchaseSuggestionService.findMySuggestions()
        );
    }

    private AppUser createUser(
            String email,
            String roleName,
            boolean enabled
    ) {
        Role role = roleRepository
                .findByName(roleName)
                .orElseThrow();

        AppUser user = new AppUser(
                email,
                "test-password-hash",
                "History",
                "User"
        );

        user.addRole(role);
        user.setEnabled(enabled);

        return appUserRepository.saveAndFlush(user);
    }

    private PurchaseSuggestion createSuggestion(
            AppUser member,
            String title
    ) {
        PurchaseSuggestion suggestion =
                new PurchaseSuggestion(
                        member,
                        title,
                        "Please add this book to the library."
                );

        return purchaseSuggestionRepository
                .saveAndFlush(suggestion);
    }

    private void reviewSuggestion(
            PurchaseSuggestion suggestion,
            AppUser reviewer,
            PurchaseSuggestionStatus status,
            OffsetDateTime reviewedAt,
            String reviewNotes
    ) {
        suggestion.setReviewedBy(reviewer);
        suggestion.setReviewedAt(reviewedAt);
        suggestion.setReviewNotes(reviewNotes);
        suggestion.setStatus(status);

        purchaseSuggestionRepository.saveAndFlush(suggestion);
    }

    private void setSubmittedAt(
            Long suggestionId,
            OffsetDateTime submittedAt
    ) {
        int updatedRows = jdbcTemplate.update(
                """
                UPDATE purchasesuggestions
                SET submittedat = ?
                WHERE id = ?
                """,
                submittedAt,
                suggestionId
        );

        assertEquals(1, updatedRows);
    }

    private PurchaseSuggestionHistoryItem findHistoryItem(
            List<PurchaseSuggestionHistoryItem> history,
            Long suggestionId
    ) {
        return history.stream()
                .filter(item -> item.id().equals(suggestionId))
                .findFirst()
                .orElseThrow();
    }
}