package hr.algebra.librarylendingsystem;

import hr.algebra.librarylendingsystem.domain.AppUser;
import hr.algebra.librarylendingsystem.domain.PurchaseSuggestion;
import hr.algebra.librarylendingsystem.domain.PurchaseSuggestionStatus;
import hr.algebra.librarylendingsystem.domain.Role;
import hr.algebra.librarylendingsystem.repository.AppUserRepository;
import hr.algebra.librarylendingsystem.repository.PurchaseSuggestionRepository;
import hr.algebra.librarylendingsystem.repository.RoleRepository;
import hr.algebra.librarylendingsystem.service.PurchaseSuggestionService;
import hr.algebra.librarylendingsystem.service.dto.PurchaseSuggestionReviewCommand;
import hr.algebra.librarylendingsystem.service.dto.PurchaseSuggestionReviewDetails;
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
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
@WithMockUser(
        username = "queue-pagination-librarian@library.test",
        roles = "LIBRARIAN"
)
class StaffAcquisitionPaginationIntegrationTests {

    private static final String LIBRARIAN_EMAIL =
            "queue-pagination-librarian@library.test";

    private static final String ADMIN_EMAIL =
            "queue-pagination-admin@library.test";

    private static final String MEMBER_EMAIL =
            "queue-pagination-member@library.test";

    private static final String OTHER_MEMBER_EMAIL =
            "queue-pagination-other-member@library.test";

    private static final String DISABLED_STAFF_EMAIL =
            "queue-pagination-disabled@library.test";

    private static final String DESCRIPTION =
            "Please consider this title for the library.";

    private static final Comparator<PurchaseSuggestion>
            QUEUE_ORDER = Comparator
            .comparing(
                    (PurchaseSuggestion suggestion) ->
                            suggestion.getSubmittedAt().toInstant()
            )
            .thenComparing(PurchaseSuggestion::getId);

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

    private long baselinePendingCount;

    private Long memberId;
    private Long otherMemberId;

    private Long oldestId;
    private Long firstMatchingTimestampId;
    private Long secondMatchingTimestampId;
    private Long newestId;

    private Long approvedId;
    private Long rejectedId;

    private List<Long> expectedOrder;

    @BeforeEach
    void setUp() {
        List<PurchaseSuggestion> existingPending =
                purchaseSuggestionRepository
                        .findByStatusOrderBySubmittedAtAscIdAsc(
                                PurchaseSuggestionStatus.PENDING
                        );

        baselinePendingCount = existingPending.size();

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

        createUser(
                DISABLED_STAFF_EMAIL,
                "LIBRARIAN",
                false
        );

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

        memberId = member.getId();
        otherMemberId = otherMember.getId();

        PurchaseSuggestion newest = createSuggestion(
                member,
                "Newest Queue Suggestion"
        );

        PurchaseSuggestion firstMatchingTimestamp =
                createSuggestion(
                        member,
                        "First Matching Timestamp"
                );

        PurchaseSuggestion oldest = createSuggestion(
                member,
                "Oldest Queue Suggestion"
        );

        PurchaseSuggestion secondMatchingTimestamp =
                createSuggestion(
                        otherMember,
                        "Second Matching Timestamp"
                );

        PurchaseSuggestion approved = createSuggestion(
                member,
                "Approved Suggestion"
        );

        PurchaseSuggestion rejected = createSuggestion(
                otherMember,
                "Rejected Suggestion"
        );

        newestId = newest.getId();

        firstMatchingTimestampId =
                firstMatchingTimestamp.getId();

        oldestId = oldest.getId();

        secondMatchingTimestampId =
                secondMatchingTimestamp.getId();

        approvedId = approved.getId();
        rejectedId = rejected.getId();

        markReviewed(
                approved,
                librarian,
                PurchaseSuggestionStatus.APPROVED
        );

        markReviewed(
                rejected,
                librarian,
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
                approvedId,
                "2026-11-29T10:00:00Z"
        );

        setSubmittedAt(
                rejectedId,
                "2026-11-30T10:00:00Z"
        );

        entityManager.clear();

        List<PurchaseSuggestion> expectedSuggestions =
                new ArrayList<>(existingPending);

        expectedSuggestions.add(
                purchaseSuggestionRepository
                        .findById(oldestId)
                        .orElseThrow()
        );

        expectedSuggestions.add(
                purchaseSuggestionRepository
                        .findById(firstMatchingTimestampId)
                        .orElseThrow()
        );

        expectedSuggestions.add(
                purchaseSuggestionRepository
                        .findById(secondMatchingTimestampId)
                        .orElseThrow()
        );

        expectedSuggestions.add(
                purchaseSuggestionRepository
                        .findById(newestId)
                        .orElseThrow()
        );

        expectedOrder = expectedSuggestions.stream()
                .sorted(QUEUE_ORDER)
                .map(PurchaseSuggestion::getId)
                .toList();

        entityManager.clear();
    }

    @Test
    void firstPageReturnsOldestPendingSuggestions() {
        Page<PurchaseSuggestionReviewDetails> result =
                purchaseSuggestionService.findPendingForReview(0, 2);

        assertEquals(
                expectedOrder.subList(0, 2),
                ids(result)
        );

        assertEquals(0, result.getNumber());
        assertEquals(2, result.getSize());
        assertEquals(2, result.getNumberOfElements());
        assertEquals(expectedTotal(), result.getTotalElements());

        assertEquals(
                expectedPageCount(2),
                result.getTotalPages()
        );

        assertTrue(result.isFirst());
        assertFalse(result.isLast());
    }

    @Test
    void secondPageReturnsNextPendingSuggestions() {
        Page<PurchaseSuggestionReviewDetails> result =
                purchaseSuggestionService.findPendingForReview(1, 2);

        assertEquals(
                expectedOrder.subList(2, 4),
                ids(result)
        );

        assertEquals(1, result.getNumber());
        assertEquals(2, result.getSize());
        assertEquals(expectedTotal(), result.getTotalElements());

        assertEquals(
                expectedPageCount(2),
                result.getTotalPages()
        );

        assertFalse(result.isFirst());

        assertEquals(
                expectedTotal() <= 4,
                result.isLast()
        );
    }

    @Test
    void allPagesPreserveGlobalOrderingWithoutDuplicates() {
        List<PurchaseSuggestionReviewDetails> results =
                readEntirePaginatedQueue(2);

        List<Long> actualOrder = results.stream()
                .map(PurchaseSuggestionReviewDetails::id)
                .toList();

        assertEquals(
                expectedOrder,
                actualOrder
        );

        assertEquals(
                expectedTotal(),
                actualOrder.size()
        );

        assertEquals(
                actualOrder.size(),
                actualOrder.stream().distinct().count()
        );
    }

    @Test
    void olderSubmissionTakesPriorityOverLowerId() {
        List<Long> actualOrder = readEntirePaginatedQueue(10)
                .stream()
                .map(PurchaseSuggestionReviewDetails::id)
                .toList();

        assertTrue(oldestId > newestId);

        assertTrue(
                actualOrder.indexOf(oldestId)
                        < actualOrder.indexOf(newestId)
        );
    }

    @Test
    void identicalSubmissionTimestampsUseAscendingId() {
        List<Long> actualOrder = readEntirePaginatedQueue(10)
                .stream()
                .map(PurchaseSuggestionReviewDetails::id)
                .toList();

        assertTrue(
                firstMatchingTimestampId
                        < secondMatchingTimestampId
        );

        assertTrue(
                actualOrder.indexOf(firstMatchingTimestampId)
                        < actualOrder.indexOf(secondMatchingTimestampId)
        );
    }

    @Test
    void approvedAndRejectedSuggestionsAreExcludedFromContentAndTotals() {
        List<PurchaseSuggestionReviewDetails> results =
                readEntirePaginatedQueue(10);

        assertEquals(
                expectedTotal(),
                results.size()
        );

        assertTrue(
                results.stream()
                        .allMatch(item ->
                                item.status()
                                        == PurchaseSuggestionStatus.PENDING
                        )
        );

        assertTrue(
                results.stream()
                        .noneMatch(item ->
                                approvedId.equals(item.id())
                                        || rejectedId.equals(item.id())
                        )
        );
    }

    @Test
    void queueContainsPendingSuggestionsFromDifferentMembers() {
        List<PurchaseSuggestionReviewDetails> results =
                readEntirePaginatedQueue(10);

        PurchaseSuggestionReviewDetails firstMemberItem =
                findItem(results, oldestId);

        PurchaseSuggestionReviewDetails secondMemberItem =
                findItem(results, secondMatchingTimestampId);

        assertEquals(
                memberId,
                firstMemberItem.memberId()
        );

        assertEquals(
                MEMBER_EMAIL,
                firstMemberItem.memberEmail()
        );

        assertEquals(
                otherMemberId,
                secondMemberItem.memberId()
        );

        assertEquals(
                OTHER_MEMBER_EMAIL,
                secondMemberItem.memberEmail()
        );
    }

    @Test
    void staffFacingSuggestionDetailsArePreserved() {
        PurchaseSuggestionReviewDetails item = findItem(
                readEntirePaginatedQueue(10),
                oldestId
        );

        assertEquals(
                "Oldest Queue Suggestion",
                item.suggestedTitle()
        );

        assertEquals(
                DESCRIPTION,
                item.description()
        );

        assertEquals(
                PurchaseSuggestionStatus.PENDING,
                item.status()
        );

        assertEquals(
                OffsetDateTime.parse("2026-12-01T10:00:00Z")
                        .toInstant(),
                item.submittedAt().toInstant()
        );

        assertEquals(
                memberId,
                item.memberId()
        );

        assertEquals(
                MEMBER_EMAIL,
                item.memberEmail()
        );

        assertNull(item.reviewedById());
        assertNull(item.reviewedByEmail());
        assertNull(item.reviewedAt());
        assertNull(item.reviewNotes());
        assertNull(item.confirmation());
    }

    @Test
    void pageBeyondAvailableQueuePreservesTotalCount() {
        int page = expectedPageCount(2) + 10;

        Page<PurchaseSuggestionReviewDetails> result =
                purchaseSuggestionService.findPendingForReview(
                        page,
                        2
                );

        assertTrue(result.isEmpty());
        assertEquals(page, result.getNumber());
        assertEquals(2, result.getSize());
        assertEquals(expectedTotal(), result.getTotalElements());

        assertEquals(
                expectedPageCount(2),
                result.getTotalPages()
        );

        assertFalse(result.isFirst());
        assertTrue(result.isLast());
    }

    @Test
    void lastPagePreservesCorrectMetadata() {
        int pageSize = 3;

        int totalPages =
                expectedPageCount(pageSize);

        int lastPage = totalPages - 1;

        Page<PurchaseSuggestionReviewDetails> result =
                purchaseSuggestionService.findPendingForReview(
                        lastPage,
                        pageSize
                );

        int start = lastPage * pageSize;

        assertEquals(
                expectedOrder.subList(
                        start,
                        expectedOrder.size()
                ),
                ids(result)
        );

        assertEquals(lastPage, result.getNumber());
        assertEquals(pageSize, result.getSize());
        assertEquals(expectedTotal(), result.getTotalElements());
        assertEquals(totalPages, result.getTotalPages());
        assertTrue(result.isLast());
    }

    @Test
    void maximumPageSizeIsAccepted() {
        Page<PurchaseSuggestionReviewDetails> result =
                purchaseSuggestionService.findPendingForReview(
                        0,
                        100
                );

        assertEquals(100, result.getSize());

        assertEquals(
                Math.min(expectedTotal(), 100),
                result.getNumberOfElements()
        );

        assertEquals(
                expectedTotal(),
                result.getTotalElements()
        );
    }

    @Test
    void reviewingSuggestionRemovesItFromQueueAndTotals() {
        purchaseSuggestionService.review(
                oldestId,
                new PurchaseSuggestionReviewCommand(
                        PurchaseSuggestionStatus.APPROVED,
                        "Approved after manual review."
                )
        );

        entityManager.flush();
        entityManager.clear();

        Page<PurchaseSuggestionReviewDetails> result =
                purchaseSuggestionService.findPendingForReview(
                        0,
                        10
                );

        assertEquals(
                expectedTotal() - 1,
                result.getTotalElements()
        );

        assertFalse(
                ids(result).contains(oldestId)
        );

        assertEquals(
                PurchaseSuggestionStatus.APPROVED,
                purchaseSuggestionService
                        .findReviewDetails(oldestId)
                        .status()
        );
    }

    @Test
    void emptyQueueReturnsEmptyPageWithZeroTotals() {
        AppUser librarian = appUserRepository
                .findWithRolesByEmailIgnoreCase(LIBRARIAN_EMAIL)
                .orElseThrow();

        List<PurchaseSuggestion> pending =
                purchaseSuggestionRepository
                        .findByStatusOrderBySubmittedAtAscIdAsc(
                                PurchaseSuggestionStatus.PENDING
                        );

        for (PurchaseSuggestion suggestion : pending) {
            markReviewed(
                    suggestion,
                    librarian,
                    PurchaseSuggestionStatus.REJECTED
            );
        }

        entityManager.flush();
        entityManager.clear();

        Page<PurchaseSuggestionReviewDetails> result =
                purchaseSuggestionService.findPendingForReview(
                        0,
                        10
                );

        assertTrue(result.isEmpty());
        assertEquals(0L, result.getTotalElements());
        assertEquals(0, result.getTotalPages());
        assertTrue(result.isFirst());
        assertTrue(result.isLast());
    }

    @Test
    @WithMockUser(
            username = ADMIN_EMAIL,
            roles = "ADMIN"
    )
    void administratorCanRetrievePaginatedQueue() {
        Page<PurchaseSuggestionReviewDetails> result =
                purchaseSuggestionService.findPendingForReview(
                        0,
                        2
                );

        assertEquals(
                expectedOrder.subList(0, 2),
                ids(result)
        );

        assertEquals(
                expectedTotal(),
                result.getTotalElements()
        );
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, 0, 101})
    void invalidPageSizeIsRejected(int size) {
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> purchaseSuggestionService
                        .findPendingForReview(0, size)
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
                        .findPendingForReview(-1, 10)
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
                () -> purchaseSuggestionService
                        .findPendingForReview(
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
    void anonymousUserCannotRetrievePaginatedQueue() {
        assertThrows(
                AccessDeniedException.class,
                () -> purchaseSuggestionService
                        .findPendingForReview(0, 10)
        );
    }

    @Test
    @WithMockUser(
            username = MEMBER_EMAIL,
            roles = "MEMBER"
    )
    void memberCannotRetrieveStaffQueue() {
        assertThrows(
                AccessDeniedException.class,
                () -> purchaseSuggestionService
                        .findPendingForReview(0, 10)
        );
    }

    @Test
    @WithMockUser(
            username = DISABLED_STAFF_EMAIL,
            roles = "LIBRARIAN"
    )
    void disabledStaffAccountCannotRetrieveQueue() {
        assertThrows(
                AccessDeniedException.class,
                () -> purchaseSuggestionService
                        .findPendingForReview(0, 10)
        );
    }

    @Test
    @WithMockUser(
            username = "queue-pagination-missing@library.test",
            roles = "ADMIN"
    )
    void missingStaffAccountCannotRetrieveQueue() {
        assertThrows(
                AccessDeniedException.class,
                () -> purchaseSuggestionService
                        .findPendingForReview(0, 10)
        );
    }

    @Test
    @WithMockUser(
            username = MEMBER_EMAIL,
            roles = "LIBRARIAN"
    )
    void staleStaffRoleCannotBypassDatabaseRoleValidation() {
        assertThrows(
                AccessDeniedException.class,
                () -> purchaseSuggestionService
                        .findPendingForReview(0, 10)
        );
    }

    @Test
    void existingUnpaginatedQueueRemainsCompatible() {
        List<PurchaseSuggestionReviewDetails> original =
                purchaseSuggestionService.findPendingForReview();

        List<PurchaseSuggestionReviewDetails> paginated =
                readEntirePaginatedQueue(10);

        assertEquals(
                original,
                paginated
        );
    }

    private long expectedTotal() {
        return baselinePendingCount + 4;
    }

    private int expectedPageCount(int size) {
        return (int) (
                (expectedTotal() + size - 1) / size
        );
    }

    private List<Long> ids(
            Page<PurchaseSuggestionReviewDetails> result
    ) {
        return result.getContent()
                .stream()
                .map(PurchaseSuggestionReviewDetails::id)
                .toList();
    }

    private List<PurchaseSuggestionReviewDetails>
    readEntirePaginatedQueue(int size) {

        List<PurchaseSuggestionReviewDetails> results =
                new ArrayList<>();

        int totalPages = expectedPageCount(size);

        for (int page = 0; page < totalPages; page++) {
            Page<PurchaseSuggestionReviewDetails> result =
                    purchaseSuggestionService.findPendingForReview(
                            page,
                            size
                    );

            assertEquals(
                    expectedTotal(),
                    result.getTotalElements()
            );

            assertEquals(
                    totalPages,
                    result.getTotalPages()
            );

            results.addAll(result.getContent());
        }

        return results;
    }

    private PurchaseSuggestionReviewDetails findItem(
            List<PurchaseSuggestionReviewDetails> items,
            Long suggestionId
    ) {
        return items.stream()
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
                "Queue",
                "Pagination"
        );

        user.addRole(role);
        user.setEnabled(enabled);

        return appUserRepository.saveAndFlush(user);
    }

    private PurchaseSuggestion createSuggestion(
            AppUser member,
            String title
    ) {
        return purchaseSuggestionRepository.saveAndFlush(
                new PurchaseSuggestion(
                        member,
                        title,
                        DESCRIPTION
                )
        );
    }

    private void markReviewed(
            PurchaseSuggestion suggestion,
            AppUser reviewer,
            PurchaseSuggestionStatus status
    ) {
        suggestion.setReviewedBy(reviewer);

        suggestion.setReviewedAt(
                OffsetDateTime.now()
        );

        suggestion.setReviewNotes(
                "Reviewed for pagination test."
        );

        suggestion.setStatus(status);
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