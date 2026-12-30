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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.test.context.support.WithAnonymousUser;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@Transactional
@WithMockUser(
        username = "pagination-member@library.test",
        roles = "MEMBER"
)
class PurchaseSuggestionPaginationIntegrationTests {

    private static final String MEMBER_EMAIL =
            "pagination-member@library.test";

    private static final String OTHER_MEMBER_EMAIL =
            "pagination-other-member@library.test";

    private static final String EMPTY_MEMBER_EMAIL =
            "pagination-empty-member@library.test";

    private static final String DISABLED_MEMBER_EMAIL =
            "pagination-disabled-member@library.test";

    private static final String LIBRARIAN_EMAIL =
            "pagination-librarian@library.test";

    private static final String ADMIN_EMAIL =
            "pagination-admin@library.test";

    private static final String DESCRIPTION =
            "Please consider adding this book to the library.";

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

    private Long oldestId;
    private Long firstMatchingTimestampId;
    private Long secondMatchingTimestampId;
    private Long newestId;
    private Long otherSuggestionId;

    @BeforeEach
    void setUp() {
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

        createUser(
                EMPTY_MEMBER_EMAIL,
                "MEMBER",
                true
        );

        createUser(
                DISABLED_MEMBER_EMAIL,
                "MEMBER",
                false
        );

        AppUser librarian = createUser(
                LIBRARIAN_EMAIL,
                "LIBRARIAN",
                true
        );

        createUser(
                ADMIN_EMAIL,
                "ADMIN",
                true
        );

        PurchaseSuggestion newest = createSuggestion(
                member,
                "Newest Suggestion"
        );

        PurchaseSuggestion firstMatchingTimestamp =
                createSuggestion(
                        member,
                        "First Matching Timestamp"
                );

        PurchaseSuggestion oldest = createSuggestion(
                member,
                "Oldest Suggestion"
        );

        PurchaseSuggestion secondMatchingTimestamp =
                createSuggestion(
                        member,
                        "Second Matching Timestamp"
                );

        PurchaseSuggestion otherSuggestion =
                createSuggestion(
                        otherMember,
                        "Other Member Private Suggestion"
                );

        newestId = newest.getId();

        firstMatchingTimestampId =
                firstMatchingTimestamp.getId();

        oldestId = oldest.getId();

        secondMatchingTimestampId =
                secondMatchingTimestamp.getId();

        otherSuggestionId = otherSuggestion.getId();

        oldest.setReviewedBy(librarian);
        oldest.setReviewedAt(
                OffsetDateTime.parse("2026-12-10T12:00:00Z")
        );
        oldest.setReviewNotes(
                "Approved for future acquisition."
        );
        oldest.setStatus(PurchaseSuggestionStatus.APPROVED);

        firstMatchingTimestamp.setReviewedBy(librarian);
        firstMatchingTimestamp.setReviewedAt(
                OffsetDateTime.parse("2026-12-11T12:00:00Z")
        );
        firstMatchingTimestamp.setReviewNotes(
                "Already available in the catalog."
        );
        firstMatchingTimestamp.setStatus(
                PurchaseSuggestionStatus.REJECTED
        );

        entityManager.flush();

        setSubmittedAt(
                oldestId,
                "2026-12-01T10:00:00Z"
        );

        setSubmittedAt(
                firstMatchingTimestampId,
                "2026-12-02T10:00:00Z"
        );

        setSubmittedAt(
                secondMatchingTimestampId,
                "2026-12-02T10:00:00Z"
        );

        setSubmittedAt(
                newestId,
                "2026-12-03T10:00:00Z"
        );

        setSubmittedAt(
                otherSuggestionId,
                "2026-12-04T10:00:00Z"
        );

        entityManager.clear();
    }

    @Test
    void firstPageReturnsNewestOwnSuggestions() {
        Page<PurchaseSuggestionHistoryItem> result =
                purchaseSuggestionService.findMySuggestions(0, 2);

        assertEquals(
                List.of(
                        newestId,
                        secondMatchingTimestampId
                ),
                ids(result)
        );

        assertEquals(0, result.getNumber());
        assertEquals(2, result.getSize());
        assertEquals(2, result.getNumberOfElements());
        assertEquals(4L, result.getTotalElements());
        assertEquals(2, result.getTotalPages());
        assertTrue(result.isFirst());
        assertFalse(result.isLast());
    }

    @Test
    void secondPageReturnsRemainingOwnSuggestions() {
        Page<PurchaseSuggestionHistoryItem> result =
                purchaseSuggestionService.findMySuggestions(1, 2);

        assertEquals(
                List.of(
                        firstMatchingTimestampId,
                        oldestId
                ),
                ids(result)
        );

        assertEquals(1, result.getNumber());
        assertEquals(2, result.getSize());
        assertEquals(2, result.getNumberOfElements());
        assertEquals(4L, result.getTotalElements());
        assertEquals(2, result.getTotalPages());
        assertFalse(result.isFirst());
        assertTrue(result.isLast());
    }

    @Test
    void submissionTimestampTakesPriorityOverId() {
        Page<PurchaseSuggestionHistoryItem> result =
                purchaseSuggestionService.findMySuggestions(0, 10);

        assertEquals(
                List.of(
                        newestId,
                        secondMatchingTimestampId,
                        firstMatchingTimestampId,
                        oldestId
                ),
                ids(result)
        );
    }

    @Test
    void identicalSubmissionTimestampsUseDescendingId() {
        Page<PurchaseSuggestionHistoryItem> result =
                purchaseSuggestionService.findMySuggestions(0, 10);

        List<Long> actualOrder = ids(result);

        assertTrue(
                secondMatchingTimestampId
                        > firstMatchingTimestampId
        );

        assertTrue(
                actualOrder.indexOf(secondMatchingTimestampId)
                        < actualOrder.indexOf(firstMatchingTimestampId)
        );
    }

    @Test
    void otherMembersSuggestionsAreExcludedFromContentAndTotals() {
        Page<PurchaseSuggestionHistoryItem> result =
                purchaseSuggestionService.findMySuggestions(0, 10);

        assertEquals(4L, result.getTotalElements());

        assertFalse(
                ids(result).contains(otherSuggestionId)
        );

        assertTrue(
                result.getContent()
                        .stream()
                        .noneMatch(item ->
                                "Other Member Private Suggestion"
                                        .equals(item.suggestedTitle())
                        )
        );
    }

    @Test
    @WithMockUser(
            username = OTHER_MEMBER_EMAIL,
            roles = "MEMBER"
    )
    void anotherMemberOnlySeesTheirOwnSuggestions() {
        Page<PurchaseSuggestionHistoryItem> result =
                purchaseSuggestionService.findMySuggestions(0, 10);

        assertEquals(
                List.of(otherSuggestionId),
                ids(result)
        );

        assertEquals(1L, result.getTotalElements());
        assertEquals(1, result.getTotalPages());
    }

    @Test
    void pendingApprovedAndRejectedSuggestionsRemainVisible() {
        Page<PurchaseSuggestionHistoryItem> result =
                purchaseSuggestionService.findMySuggestions(0, 10);

        PurchaseSuggestionHistoryItem newest =
                findItem(result, newestId);

        PurchaseSuggestionHistoryItem approved =
                findItem(result, oldestId);

        PurchaseSuggestionHistoryItem rejected =
                findItem(
                        result,
                        firstMatchingTimestampId
                );

        assertEquals(
                PurchaseSuggestionStatus.PENDING,
                newest.status()
        );

        assertNull(newest.reviewedAt());
        assertNull(newest.reviewNotes());

        assertEquals(
                PurchaseSuggestionStatus.APPROVED,
                approved.status()
        );

        assertEquals(
                "Approved for future acquisition.",
                approved.reviewNotes()
        );

        assertEquals(
                OffsetDateTime.parse("2026-12-10T12:00:00Z")
                        .toInstant(),
                approved.reviewedAt().toInstant()
        );

        assertEquals(
                PurchaseSuggestionStatus.REJECTED,
                rejected.status()
        );

        assertEquals(
                "Already available in the catalog.",
                rejected.reviewNotes()
        );

        assertEquals(
                OffsetDateTime.parse("2026-12-11T12:00:00Z")
                        .toInstant(),
                rejected.reviewedAt().toInstant()
        );
    }

    @Test
    void historyItemPreservesSuggestionDetails() {
        Page<PurchaseSuggestionHistoryItem> result =
                purchaseSuggestionService.findMySuggestions(0, 1);

        PurchaseSuggestionHistoryItem item =
                result.getContent().getFirst();

        assertEquals(newestId, item.id());

        assertEquals(
                "Newest Suggestion",
                item.suggestedTitle()
        );

        assertEquals(
                DESCRIPTION,
                item.description()
        );

        assertEquals(
                OffsetDateTime.parse("2026-12-03T10:00:00Z")
                        .toInstant(),
                item.submittedAt().toInstant()
        );
    }

    @Test
    void pageBeyondAvailableHistoryPreservesOwnTotal() {
        Page<PurchaseSuggestionHistoryItem> result =
                purchaseSuggestionService.findMySuggestions(20, 2);

        assertTrue(result.isEmpty());
        assertEquals(20, result.getNumber());
        assertEquals(2, result.getSize());
        assertEquals(4L, result.getTotalElements());
        assertEquals(2, result.getTotalPages());
        assertFalse(result.isFirst());
        assertTrue(result.isLast());
    }

    @Test
    @WithMockUser(
            username = EMPTY_MEMBER_EMAIL,
            roles = "MEMBER"
    )
    void memberWithoutSuggestionsReceivesEmptyPage() {
        Page<PurchaseSuggestionHistoryItem> result =
                purchaseSuggestionService.findMySuggestions(0, 10);

        assertTrue(result.isEmpty());
        assertEquals(0L, result.getTotalElements());
        assertEquals(0, result.getTotalPages());
        assertTrue(result.isFirst());
        assertTrue(result.isLast());
    }

    @Test
    void maximumPageSizeIsAccepted() {
        Page<PurchaseSuggestionHistoryItem> result =
                purchaseSuggestionService.findMySuggestions(0, 100);

        assertEquals(100, result.getSize());
        assertEquals(4, result.getNumberOfElements());
        assertEquals(4L, result.getTotalElements());
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, 0, 101})
    void invalidPageSizeIsRejected(int size) {
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> purchaseSuggestionService
                        .findMySuggestions(0, size)
        );

        assertEquals(
                "Page size must be between 1 and 100.",
                exception.getMessage()
        );
    }

    @Test
    void negativePageIsRejected() {
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> purchaseSuggestionService
                        .findMySuggestions(-1, 10)
        );

        assertEquals(
                "Page number cannot be negative.",
                exception.getMessage()
        );
    }

    @Test
    void excessivePageOffsetIsRejected() {
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> purchaseSuggestionService.findMySuggestions(
                        Integer.MAX_VALUE,
                        100
                )
        );

        assertEquals(
                "Page offset exceeds the supported range.",
                exception.getMessage()
        );
    }

    @Test
    @WithAnonymousUser
    void anonymousUserCannotReadPaginatedHistory() {
        assertThrows(
                AccessDeniedException.class,
                () -> purchaseSuggestionService
                        .findMySuggestions(0, 10)
        );
    }

    @Test
    @WithMockUser(
            username = LIBRARIAN_EMAIL,
            roles = "LIBRARIAN"
    )
    void librarianCannotReadMemberHistory() {
        assertThrows(
                AccessDeniedException.class,
                () -> purchaseSuggestionService
                        .findMySuggestions(0, 10)
        );
    }

    @Test
    @WithMockUser(
            username = ADMIN_EMAIL,
            roles = "ADMIN"
    )
    void administratorCannotReadMemberHistory() {
        assertThrows(
                AccessDeniedException.class,
                () -> purchaseSuggestionService
                        .findMySuggestions(0, 10)
        );
    }

    @Test
    @WithMockUser(
            username = DISABLED_MEMBER_EMAIL,
            roles = "MEMBER"
    )
    void disabledDatabaseAccountCannotReadHistory() {
        assertThrows(
                AccessDeniedException.class,
                () -> purchaseSuggestionService
                        .findMySuggestions(0, 10)
        );
    }

    @Test
    @WithMockUser(
            username = "pagination-missing-member@library.test",
            roles = "MEMBER"
    )
    void missingDatabaseAccountCannotReadHistory() {
        assertThrows(
                AccessDeniedException.class,
                () -> purchaseSuggestionService
                        .findMySuggestions(0, 10)
        );
    }

    @Test
    @WithMockUser(
            username = LIBRARIAN_EMAIL,
            roles = "MEMBER"
    )
    void staleMemberRoleCannotBypassDatabaseRoleValidation() {
        assertThrows(
                AccessDeniedException.class,
                () -> purchaseSuggestionService
                        .findMySuggestions(0, 10)
        );
    }

    @Test
    void existingUnpaginatedHistoryRemainsCompatible() {
        List<PurchaseSuggestionHistoryItem> original =
                purchaseSuggestionService.findMySuggestions();

        Page<PurchaseSuggestionHistoryItem> paginated =
                purchaseSuggestionService.findMySuggestions(0, 10);

        assertEquals(
                original,
                paginated.getContent()
        );
    }

    private List<Long> ids(
            Page<PurchaseSuggestionHistoryItem> result
    ) {
        return result.getContent()
                .stream()
                .map(PurchaseSuggestionHistoryItem::id)
                .toList();
    }

    private PurchaseSuggestionHistoryItem findItem(
            Page<PurchaseSuggestionHistoryItem> result,
            Long suggestionId
    ) {
        return result.getContent()
                .stream()
                .filter(item ->
                        suggestionId.equals(item.id())
                )
                .findFirst()
                .orElseThrow();
    }

    private AppUser createUser(
            String email,
            String roleName,
            boolean enabled
    ) {
        Role role = roleRepository.findByName(roleName)
                .orElseThrow();

        AppUser user = new AppUser(
                email,
                "test-password-hash",
                "Pagination",
                "Test"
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
                        DESCRIPTION
                );

        return purchaseSuggestionRepository
                .saveAndFlush(suggestion);
    }

    private void setSubmittedAt(
            Long suggestionId,
            String timestamp
    ) {
        jdbcTemplate.update(
                """
                UPDATE purchasesuggestions
                SET submittedat = ?
                WHERE id = ?
                """,
                OffsetDateTime.parse(timestamp),
                suggestionId
        );
    }
}