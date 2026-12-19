package hr.algebra.librarylendingsystem;

import hr.algebra.librarylendingsystem.domain.AiProcessingStatus;
import hr.algebra.librarylendingsystem.domain.AiSuggestionResult;
import hr.algebra.librarylendingsystem.domain.AppUser;
import hr.algebra.librarylendingsystem.domain.BookTitle;
import hr.algebra.librarylendingsystem.domain.Category;
import hr.algebra.librarylendingsystem.domain.PurchaseSuggestion;
import hr.algebra.librarylendingsystem.domain.PurchaseSuggestionStatus;
import hr.algebra.librarylendingsystem.domain.Role;
import hr.algebra.librarylendingsystem.repository.AiSuggestionResultRepository;
import hr.algebra.librarylendingsystem.repository.AppUserRepository;
import hr.algebra.librarylendingsystem.repository.BookTitleRepository;
import hr.algebra.librarylendingsystem.repository.CategoryRepository;
import hr.algebra.librarylendingsystem.repository.PurchaseSuggestionRepository;
import hr.algebra.librarylendingsystem.repository.RoleRepository;
import hr.algebra.librarylendingsystem.service.PurchaseSuggestionService;
import hr.algebra.librarylendingsystem.service.dto.PurchaseSuggestionCommand;
import hr.algebra.librarylendingsystem.service.dto.PurchaseSuggestionReviewCommand;
import hr.algebra.librarylendingsystem.service.dto.PurchaseSuggestionReviewDetails;
import hr.algebra.librarylendingsystem.service.dto.PurchaseSuggestionReviewDetails.ConfirmationDetails;
import hr.algebra.librarylendingsystem.service.dto.PurchaseSuggestionReviewDetails.ConfirmedCategory;
import hr.algebra.librarylendingsystem.service.dto.PurchaseSuggestionReviewDetails.ConfirmedDuplicate;
import hr.algebra.librarylendingsystem.service.exception.InvalidPurchaseSuggestionException;
import hr.algebra.librarylendingsystem.service.exception.PurchaseSuggestionReviewConflictException;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
@WithMockUser(
        username = "confirmation-review-librarian@library.test",
        roles = "LIBRARIAN"
)
class PurchaseSuggestionConfirmationReviewIntegrationTests {

    private static final String LIBRARIAN_EMAIL =
            "confirmation-review-librarian@library.test";

    @Autowired
    private PurchaseSuggestionService service;

    @Autowired
    private PurchaseSuggestionRepository suggestionRepository;

    @Autowired
    private AiSuggestionResultRepository aiResultRepository;

    @Autowired
    private AppUserRepository userRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private BookTitleRepository bookTitleRepository;

    @Autowired
    private EntityManager entityManager;

    private AppUser member;
    private AppUser librarian;
    private Role librarianRole;
    private PurchaseSuggestion suggestion;
    private Category suggestedCategory;
    private Category alternativeCategory;
    private BookTitle matchingTitle;
    private BookTitle alternativeTitle;

    @BeforeEach
    void setUp() {
        librarianRole = roleRepository
                .findByName("LIBRARIAN")
                .orElseThrow();

        member = createUser(
                "confirmation-member-"
                        + UUID.randomUUID()
                        + "@library.test",
                "MEMBER"
        );

        librarian = createUser(
                LIBRARIAN_EMAIL,
                "LIBRARIAN"
        );

        suggestion = createSuggestion();

        suggestedCategory = createCategory(
                "Technology Subject"
        );

        alternativeCategory = createCategory(
                "Alternative Subject"
        );

        matchingTitle = bookTitleRepository.saveAndFlush(
                new BookTitle(
                        "Clean Code",
                        "Robert Martin"
                )
        );

        alternativeTitle = bookTitleRepository.saveAndFlush(
                new BookTitle(
                        "Design Patterns",
                        "Erich Gamma"
                )
        );
    }

    @Test
    void shouldPersistCompletedAiConfirmationAndFinalDecision() {
        AiSuggestionResult analysis =
                createCompletedAnalysis(suggestion);

        PurchaseSuggestionReviewDetails result =
                service.review(
                        suggestion.getId(),
                        new PurchaseSuggestionReviewCommand(
                                PurchaseSuggestionStatus.APPROVED,
                                "  Additional copies would be useful.  ",
                                analysis.getId(),
                                List.of(suggestedCategory.getCode()),
                                List.of(matchingTitle.getId())
                        )
                );

        assertEquals(
                PurchaseSuggestionStatus.APPROVED,
                result.status()
        );

        assertEquals(
                librarian.getId(),
                result.reviewedById()
        );

        assertEquals(
                "Additional copies would be useful.",
                result.reviewNotes()
        );

        assertNotNull(result.reviewedAt());

        ConfirmationDetails confirmation =
                result.confirmation();

        assertNotNull(confirmation);

        assertEquals(
                analysis.getId(),
                confirmation.reviewedAiResultId()
        );

        assertEquals(
                List.of(
                        new ConfirmedCategory(
                                suggestedCategory.getCode(),
                                suggestedCategory.getName()
                        )
                ),
                confirmation.confirmedCategories()
        );

        assertEquals(
                List.of(
                        new ConfirmedDuplicate(
                                matchingTitle.getId(),
                                matchingTitle.getTitle()
                        )
                ),
                confirmation.confirmedDuplicates()
        );

        entityManager.flush();
        entityManager.clear();

        PurchaseSuggestionReviewDetails reloaded =
                service.findReviewDetails(suggestion.getId());

        assertEquals(
                confirmation,
                reloaded.confirmation()
        );

        assertEquals(
                result.status(),
                reloaded.status()
        );

        assertEquals(
                result.reviewedAt().toInstant(),
                reloaded.reviewedAt().toInstant()
        );

        assertEquals(
                result.reviewNotes(),
                reloaded.reviewNotes()
        );

        AiSuggestionResult preservedAnalysis =
                aiResultRepository.findById(analysis.getId())
                        .orElseThrow();

        assertEquals(
                AiProcessingStatus.COMPLETED,
                preservedAnalysis.getProcessingStatus()
        );

        assertEquals(
                0.90,
                ((Number) preservedAnalysis
                        .getSuggestedCategories()
                        .getFirst()
                        .get("confidence"))
                        .doubleValue(),
                0.0001
        );

        assertEquals(
                1,
                preservedAnalysis.getDuplicateCandidates().size()
        );

        BookTitle preservedTitle =
                bookTitleRepository.findById(matchingTitle.getId())
                        .orElseThrow();

        assertEquals("Clean Code", preservedTitle.getTitle());
        assertTrue(preservedTitle.isActive());
        assertTrue(preservedTitle.getCopies().isEmpty());
    }

    @Test
    void shouldAllowDismissingAllAiRecommendations() {
        AiSuggestionResult analysis =
                createCompletedAnalysis(suggestion);

        PurchaseSuggestionReviewDetails result =
                service.review(
                        suggestion.getId(),
                        new PurchaseSuggestionReviewCommand(
                                PurchaseSuggestionStatus.REJECTED,
                                "Not required for the collection.",
                                analysis.getId(),
                                List.of(),
                                List.of()
                        )
                );

        assertEquals(
                PurchaseSuggestionStatus.REJECTED,
                result.status()
        );

        assertEquals(
                analysis.getId(),
                result.confirmation().reviewedAiResultId()
        );

        assertTrue(
                result.confirmation().confirmedCategories().isEmpty()
        );

        assertTrue(
                result.confirmation().confirmedDuplicates().isEmpty()
        );

        entityManager.clear();

        PurchaseSuggestionReviewDetails reloaded =
                service.findReviewDetails(suggestion.getId());

        assertEquals(
                result.confirmation(),
                reloaded.confirmation()
        );

        AiSuggestionResult original =
                aiResultRepository.findById(analysis.getId())
                        .orElseThrow();

        assertEquals(
                1,
                original.getSuggestedCategories().size()
        );

        assertEquals(
                1,
                original.getDuplicateCandidates().size()
        );
    }

    @Test
    void shouldPersistIndependentManualSelections() {
        PurchaseSuggestionReviewDetails result =
                service.review(
                        suggestion.getId(),
                        new PurchaseSuggestionReviewCommand(
                                PurchaseSuggestionStatus.APPROVED,
                                "Reviewed manually.",
                                null,
                                List.of(alternativeCategory.getCode()),
                                List.of(alternativeTitle.getId())
                        )
                );

        assertEquals(
                PurchaseSuggestionStatus.APPROVED,
                result.status()
        );

        assertNull(
                result.confirmation().reviewedAiResultId()
        );

        assertEquals(
                List.of(
                        new ConfirmedCategory(
                                alternativeCategory.getCode(),
                                alternativeCategory.getName()
                        )
                ),
                result.confirmation().confirmedCategories()
        );

        assertEquals(
                List.of(
                        new ConfirmedDuplicate(
                                alternativeTitle.getId(),
                                alternativeTitle.getTitle()
                        )
                ),
                result.confirmation().confirmedDuplicates()
        );

        entityManager.clear();

        assertEquals(
                result.confirmation(),
                service.findReviewDetails(suggestion.getId())
                        .confirmation()
        );
    }

    @Test
    void shouldAllowManualReviewWhileAnalysisIsPending() {
        AiSuggestionResult analysis =
                aiResultRepository.saveAndFlush(
                        new AiSuggestionResult(suggestion)
                );

        PurchaseSuggestionReviewDetails result =
                service.review(
                        suggestion.getId(),
                        new PurchaseSuggestionReviewCommand(
                                PurchaseSuggestionStatus.APPROVED,
                                "Independent manual review."
                        )
                );

        assertEquals(
                PurchaseSuggestionStatus.APPROVED,
                result.status()
        );

        assertNotNull(result.confirmation());

        assertNull(
                result.confirmation().reviewedAiResultId()
        );

        assertTrue(
                result.confirmation().confirmedCategories().isEmpty()
        );

        assertTrue(
                result.confirmation().confirmedDuplicates().isEmpty()
        );

        entityManager.clear();

        assertEquals(
                AiProcessingStatus.PENDING,
                aiResultRepository.findById(analysis.getId())
                        .orElseThrow()
                        .getProcessingStatus()
        );

        assertEquals(
                PurchaseSuggestionStatus.APPROVED,
                suggestionRepository.findById(suggestion.getId())
                        .orElseThrow()
                        .getStatus()
        );
    }

    @Test
    void shouldDistinguishLegacyReviewFromExplicitEmptyConfirmation() {
        suggestion.setReviewedBy(librarian);

        suggestion.setReviewedAt(
                OffsetDateTime.now(ZoneOffset.UTC)
                        .truncatedTo(ChronoUnit.MICROS)
        );

        suggestion.setReviewNotes(
                "Historical review."
        );

        suggestion.setStatus(
                PurchaseSuggestionStatus.APPROVED
        );

        suggestionRepository.saveAndFlush(suggestion);

        PurchaseSuggestion newSuggestion =
                createSuggestion();

        service.review(
                newSuggestion.getId(),
                new PurchaseSuggestionReviewCommand(
                        PurchaseSuggestionStatus.APPROVED,
                        null
                )
        );

        entityManager.clear();

        PurchaseSuggestionReviewDetails legacy =
                service.findReviewDetails(suggestion.getId());

        PurchaseSuggestionReviewDetails explicit =
                service.findReviewDetails(newSuggestion.getId());

        assertNull(legacy.confirmation());

        assertNotNull(explicit.confirmation());

        assertTrue(
                explicit.confirmation().confirmedCategories().isEmpty()
        );

        assertTrue(
                explicit.confirmation().confirmedDuplicates().isEmpty()
        );
    }

    @Test
    void shouldRejectForeignAnalysisWithoutRecordingDecision() {
        PurchaseSuggestion anotherSuggestion =
                createSuggestion();

        AiSuggestionResult foreignAnalysis =
                createCompletedAnalysis(anotherSuggestion);

        assertInvalidReview(
                new PurchaseSuggestionReviewCommand(
                        PurchaseSuggestionStatus.APPROVED,
                        "Invalid analysis selection.",
                        foreignAnalysis.getId(),
                        List.of(suggestedCategory.getCode()),
                        List.of()
                )
        );
    }

    @Test
    void shouldRejectUnknownCategoryWithoutRecordingDecision() {
        assertInvalidReview(
                new PurchaseSuggestionReviewCommand(
                        PurchaseSuggestionStatus.APPROVED,
                        "Invalid category selection.",
                        null,
                        List.of("UNKNOWN_CATEGORY"),
                        List.of()
                )
        );
    }

    @Test
    void shouldRejectUnrecommendedDuplicateWithoutRecordingDecision() {
        AiSuggestionResult analysis =
                createCompletedAnalysis(suggestion);

        assertInvalidReview(
                new PurchaseSuggestionReviewCommand(
                        PurchaseSuggestionStatus.APPROVED,
                        "Invalid duplicate selection.",
                        analysis.getId(),
                        List.of(suggestedCategory.getCode()),
                        List.of(alternativeTitle.getId())
                )
        );
    }

    @Test
    void shouldRejectFailedAnalysisWithoutRecordingDecision() {
        AiSuggestionResult failed =
                new AiSuggestionResult(suggestion);

        failed.setProcessingStatus(
                AiProcessingStatus.FAILED
        );

        aiResultRepository.saveAndFlush(failed);

        assertInvalidReview(
                new PurchaseSuggestionReviewCommand(
                        PurchaseSuggestionStatus.REJECTED,
                        "Invalid analysis status.",
                        failed.getId(),
                        List.of(),
                        List.of()
                )
        );
    }

    @Test
    void shouldRejectReviewAfterPersistedStaffRoleIsRemoved() {
        removeLibrarianRole();

        assertThrows(
                AccessDeniedException.class,
                () -> service.review(
                        suggestion.getId(),
                        new PurchaseSuggestionReviewCommand(
                                PurchaseSuggestionStatus.APPROVED,
                                null
                        )
                )
        );

        assertPendingWithoutReview();
    }

    @Test
    void shouldRejectStaffReadsAfterPersistedStaffRoleIsRemoved() {
        removeLibrarianRole();

        assertThrows(
                AccessDeniedException.class,
                () -> service.findPendingForReview()
        );

        assertThrows(
                AccessDeniedException.class,
                () -> service.findReviewDetails(
                        suggestion.getId()
                )
        );
    }

    @Test
    @WithMockUser(
            username = LIBRARIAN_EMAIL,
            roles = "MEMBER"
    )
    void shouldRejectSubmissionWithStaleMemberAuthority() {
        long initialCount = suggestionRepository.count();

        assertThrows(
                AccessDeniedException.class,
                () -> service.submit(
                        new PurchaseSuggestionCommand(
                                "Another Book",
                                "A new purchase suggestion."
                        )
                )
        );

        assertEquals(
                initialCount,
                suggestionRepository.count()
        );
    }

    @Test
    void shouldPreserveHistoricalConfirmationAfterCatalogNamesChange() {
        AiSuggestionResult analysis =
                createCompletedAnalysis(suggestion);

        String originalCategoryName =
                suggestedCategory.getName();

        String originalTitle =
                matchingTitle.getTitle();

        PurchaseSuggestionReviewDetails result =
                service.review(
                        suggestion.getId(),
                        new PurchaseSuggestionReviewCommand(
                                PurchaseSuggestionStatus.APPROVED,
                                "Catalog verified.",
                                analysis.getId(),
                                List.of(suggestedCategory.getCode()),
                                List.of(matchingTitle.getId())
                        )
                );

        suggestedCategory.setName(
                "Renamed Category"
        );

        matchingTitle.setTitle(
                "Updated Catalog Title"
        );

        categoryRepository.saveAndFlush(
                suggestedCategory
        );

        bookTitleRepository.saveAndFlush(
                matchingTitle
        );

        entityManager.clear();

        PurchaseSuggestionReviewDetails reloaded =
                service.findReviewDetails(suggestion.getId());

        assertEquals(
                result.confirmation(),
                reloaded.confirmation()
        );

        assertEquals(
                originalCategoryName,
                reloaded.confirmation()
                        .confirmedCategories()
                        .getFirst()
                        .name()
        );

        assertEquals(
                originalTitle,
                reloaded.confirmation()
                        .confirmedDuplicates()
                        .getFirst()
                        .title()
        );
    }

    @Test
    void shouldPreventSecondReviewFromOverwritingConfirmation() {
        AiSuggestionResult analysis =
                createCompletedAnalysis(suggestion);

        PurchaseSuggestionReviewDetails original =
                service.review(
                        suggestion.getId(),
                        new PurchaseSuggestionReviewCommand(
                                PurchaseSuggestionStatus.APPROVED,
                                "Original decision.",
                                analysis.getId(),
                                List.of(suggestedCategory.getCode()),
                                List.of(matchingTitle.getId())
                        )
                );

        assertThrows(
                PurchaseSuggestionReviewConflictException.class,
                () -> service.review(
                        suggestion.getId(),
                        new PurchaseSuggestionReviewCommand(
                                PurchaseSuggestionStatus.REJECTED,
                                "Attempted replacement.",
                                null,
                                List.of(alternativeCategory.getCode()),
                                List.of()
                        )
                )
        );

        entityManager.clear();

        PurchaseSuggestion persisted =
                suggestionRepository.findById(suggestion.getId())
                        .orElseThrow();

        assertEquals(
                PurchaseSuggestionStatus.APPROVED,
                persisted.getStatus()
        );

        assertEquals(
                "Original decision.",
                persisted.getReviewNotes()
        );

        assertEquals(
                original.confirmation().reviewedAiResultId(),
                persisted.getReviewedAiResultId()
        );

        assertEquals(
                suggestedCategory.getCode(),
                persisted.getConfirmedCategories()
                        .getFirst()
                        .get("code")
        );

        assertEquals(
                matchingTitle.getId().longValue(),
                ((Number) persisted.getConfirmedDuplicates()
                        .getFirst()
                        .get("titleId"))
                        .longValue()
        );
    }

    private void assertInvalidReview(
            PurchaseSuggestionReviewCommand command
    ) {
        assertThrows(
                InvalidPurchaseSuggestionException.class,
                () -> service.review(
                        suggestion.getId(),
                        command
                )
        );

        assertPendingWithoutReview();
    }

    private void assertPendingWithoutReview() {
        entityManager.clear();

        PurchaseSuggestion persisted =
                suggestionRepository.findById(suggestion.getId())
                        .orElseThrow();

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

    private void removeLibrarianRole() {
        librarian.removeRole(librarianRole);

        librarian.addRole(
                roleRepository.findByName("MEMBER")
                        .orElseThrow()
        );

        userRepository.saveAndFlush(librarian);

        entityManager.clear();
    }

    private AppUser createUser(
            String email,
            String roleName
    ) {
        AppUser user = new AppUser(
                email,
                "test-password-hash",
                "Confirmation",
                "User"
        );

        user.addRole(
                roleRepository.findByName(roleName)
                        .orElseThrow()
        );

        return userRepository.saveAndFlush(user);
    }

    private PurchaseSuggestion createSuggestion() {
        return suggestionRepository.saveAndFlush(
                new PurchaseSuggestion(
                        member,
                        "Clean Code",
                        "A book about software development."
                )
        );
    }

    private Category createCategory(String name) {
        return categoryRepository.saveAndFlush(
                new Category(
                        "CONFIRM-" + UUID.randomUUID(),
                        name
                )
        );
    }

    private AiSuggestionResult createCompletedAnalysis(
            PurchaseSuggestion owner
    ) {
        AiSuggestionResult analysis =
                new AiSuggestionResult(owner);

        analysis.setProcessingStatus(
                AiProcessingStatus.COMPLETED
        );

        analysis.setSuggestedCategories(
                List.of(
                        Map.of(
                                "code", suggestedCategory.getCode(),
                                "name", suggestedCategory.getName(),
                                "confidence", 0.90
                        )
                )
        );

        analysis.setDuplicateCandidates(
                List.of(
                        Map.of(
                                "titleId", matchingTitle.getId(),
                                "title", matchingTitle.getTitle(),
                                "similarity", 0.95,
                                "reason", "Matching title and subject."
                        )
                )
        );

        return aiResultRepository.saveAndFlush(analysis);
    }
}