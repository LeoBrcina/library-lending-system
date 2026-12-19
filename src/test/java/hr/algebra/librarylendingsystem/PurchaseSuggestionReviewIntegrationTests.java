package hr.algebra.librarylendingsystem;

import hr.algebra.librarylendingsystem.domain.AiProcessingStatus;
import hr.algebra.librarylendingsystem.domain.AiSuggestionResult;
import hr.algebra.librarylendingsystem.domain.AppUser;
import hr.algebra.librarylendingsystem.domain.PurchaseSuggestion;
import hr.algebra.librarylendingsystem.domain.PurchaseSuggestionStatus;
import hr.algebra.librarylendingsystem.domain.Role;
import hr.algebra.librarylendingsystem.repository.AiSuggestionResultRepository;
import hr.algebra.librarylendingsystem.repository.AppUserRepository;
import hr.algebra.librarylendingsystem.repository.PurchaseSuggestionRepository;
import hr.algebra.librarylendingsystem.repository.RoleRepository;
import hr.algebra.librarylendingsystem.service.PurchaseSuggestionService;
import hr.algebra.librarylendingsystem.service.dto.PurchaseSuggestionReviewCommand;
import hr.algebra.librarylendingsystem.service.dto.PurchaseSuggestionReviewDetails;
import hr.algebra.librarylendingsystem.service.exception.PurchaseSuggestionNotFoundException;
import hr.algebra.librarylendingsystem.service.exception.PurchaseSuggestionReviewConflictException;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.test.context.support.WithAnonymousUser;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class PurchaseSuggestionReviewIntegrationTests {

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
    private EntityManager entityManager;

    @Test
    @WithMockUser(
            username = "review-librarian@library.test",
            roles = "LIBRARIAN"
    )
    void librarianCanApproveSuggestion() {
        AppUser member = createUser(
                uniqueEmail("member"),
                "MEMBER",
                true
        );

        AppUser librarian = createUser(
                "review-librarian@library.test",
                "LIBRARIAN",
                true
        );

        PurchaseSuggestion suggestion = createSuggestion(member);

        PurchaseSuggestionReviewDetails result = service.review(
                suggestion.getId(),
                new PurchaseSuggestionReviewCommand(
                        PurchaseSuggestionStatus.APPROVED,
                        "  Catalog verified.  "
                )
        );

        assertEquals(
                PurchaseSuggestionStatus.APPROVED,
                result.status()
        );

        assertEquals(librarian.getId(), result.reviewedById());
        assertEquals("Catalog verified.", result.reviewNotes());
        assertNotNull(result.reviewedAt());

        assertNotNull(result.confirmation());
        assertNull(result.confirmation().reviewedAiResultId());

        assertTrue(
                result.confirmation().confirmedCategories().isEmpty()
        );

        assertTrue(
                result.confirmation().confirmedDuplicates().isEmpty()
        );

        entityManager.flush();
        entityManager.clear();

        PurchaseSuggestion persisted = suggestionRepository
                .findForReviewById(suggestion.getId())
                .orElseThrow();

        assertEquals(
                PurchaseSuggestionStatus.APPROVED,
                persisted.getStatus()
        );

        assertEquals(
                librarian.getId(),
                persisted.getReviewedBy().getId()
        );

        assertEquals(
                "Catalog verified.",
                persisted.getReviewNotes()
        );

        assertEquals(
                result.reviewedAt().toInstant(),
                persisted.getReviewedAt().toInstant()
        );

        assertEquals(
                member.getId(),
                persisted.getMember().getId()
        );

        assertNotNull(persisted.getConfirmedCategories());
        assertNotNull(persisted.getConfirmedDuplicates());
        assertTrue(persisted.getConfirmedCategories().isEmpty());
        assertTrue(persisted.getConfirmedDuplicates().isEmpty());
    }

    @Test
    @WithMockUser(
            username = "review-admin@library.test",
            roles = "ADMIN"
    )
    void administratorCanRejectSuggestion() {
        AppUser member = createUser(
                uniqueEmail("member"),
                "MEMBER",
                true
        );

        AppUser administrator = createUser(
                "review-admin@library.test",
                "ADMIN",
                true
        );

        PurchaseSuggestion suggestion = createSuggestion(member);

        PurchaseSuggestionReviewDetails result = service.review(
                suggestion.getId(),
                new PurchaseSuggestionReviewCommand(
                        PurchaseSuggestionStatus.REJECTED,
                        null
                )
        );

        assertEquals(
                PurchaseSuggestionStatus.REJECTED,
                result.status()
        );

        assertEquals(
                administrator.getId(),
                result.reviewedById()
        );

        assertNull(result.reviewNotes());
        assertNotNull(result.reviewedAt());
        assertNotNull(result.confirmation());
    }

    @Test
    @WithMockUser(
            username = "review-librarian@library.test",
            roles = "LIBRARIAN"
    )
    void failedAiAnalysisDoesNotBlockManualReview() {
        AppUser member = createUser(
                uniqueEmail("member"),
                "MEMBER",
                true
        );

        createUser(
                "review-librarian@library.test",
                "LIBRARIAN",
                true
        );

        PurchaseSuggestion suggestion = createSuggestion(member);

        AiSuggestionResult failedAnalysis =
                new AiSuggestionResult(suggestion);

        failedAnalysis.setProcessingStatus(
                AiProcessingStatus.FAILED
        );

        aiResultRepository.saveAndFlush(failedAnalysis);

        PurchaseSuggestionReviewDetails reviewed = service.review(
                suggestion.getId(),
                new PurchaseSuggestionReviewCommand(
                        PurchaseSuggestionStatus.APPROVED,
                        "Reviewed manually."
                )
        );

        assertEquals(
                PurchaseSuggestionStatus.APPROVED,
                reviewed.status()
        );

        assertNotNull(reviewed.confirmation());
        assertNull(reviewed.confirmation().reviewedAiResultId());

        assertEquals(
                AiProcessingStatus.FAILED,
                aiResultRepository.findById(
                        failedAnalysis.getId()
                ).orElseThrow().getProcessingStatus()
        );
    }

    @Test
    @WithMockUser(
            username = "review-librarian@library.test",
            roles = "LIBRARIAN"
    )
    void shouldRejectSecondDecision() {
        AppUser member = createUser(
                uniqueEmail("member"),
                "MEMBER",
                true
        );

        createUser(
                "review-librarian@library.test",
                "LIBRARIAN",
                true
        );

        PurchaseSuggestion suggestion = createSuggestion(member);

        service.review(
                suggestion.getId(),
                new PurchaseSuggestionReviewCommand(
                        PurchaseSuggestionStatus.APPROVED,
                        "First decision."
                )
        );

        assertThrows(
                PurchaseSuggestionReviewConflictException.class,
                () -> service.review(
                        suggestion.getId(),
                        new PurchaseSuggestionReviewCommand(
                                PurchaseSuggestionStatus.REJECTED,
                                "Second decision."
                        )
                )
        );

        assertEquals(
                PurchaseSuggestionStatus.APPROVED,
                suggestionRepository.findById(
                        suggestion.getId()
                ).orElseThrow().getStatus()
        );
    }

    @Test
    @WithMockUser(
            username = "review-librarian@library.test",
            roles = "LIBRARIAN"
    )
    void staffCanListPendingSuggestionsAndReadDetails() {
        createUser(
                "review-librarian@library.test",
                "LIBRARIAN",
                true
        );

        AppUser member = createUser(
                uniqueEmail("member"),
                "MEMBER",
                true
        );

        PurchaseSuggestion suggestion = createSuggestion(member);

        List<PurchaseSuggestionReviewDetails> pending =
                service.findPendingForReview();

        assertTrue(
                pending.stream()
                        .anyMatch(item ->
                                item.id().equals(suggestion.getId())
                        )
        );

        PurchaseSuggestionReviewDetails details =
                service.findReviewDetails(suggestion.getId());

        assertEquals(member.getId(), details.memberId());

        assertEquals(
                suggestion.getSuggestedTitle(),
                details.suggestedTitle()
        );

        assertNull(details.confirmation());
    }

    @Test
    @WithMockUser(roles = "MEMBER")
    void memberCannotReviewSuggestions() {
        assertThrows(
                AccessDeniedException.class,
                () -> service.review(
                        1L,
                        new PurchaseSuggestionReviewCommand(
                                PurchaseSuggestionStatus.APPROVED,
                                null
                        )
                )
        );
    }

    @Test
    @WithMockUser(roles = "MEMBER")
    void memberCannotAccessStaffReviewQueueOrDetails() {
        assertThrows(
                AccessDeniedException.class,
                () -> service.findPendingForReview()
        );

        assertThrows(
                AccessDeniedException.class,
                () -> service.findReviewDetails(1L)
        );
    }

    @Test
    @WithAnonymousUser
    void anonymousUserCannotReviewSuggestions() {
        assertThrows(
                AccessDeniedException.class,
                () -> service.review(
                        1L,
                        new PurchaseSuggestionReviewCommand(
                                PurchaseSuggestionStatus.REJECTED,
                                null
                        )
                )
        );
    }

    @Test
    @WithMockUser(
            username = "review-librarian@library.test",
            roles = "LIBRARIAN"
    )
    void missingSuggestionProducesNotFound() {
        createUser(
                "review-librarian@library.test",
                "LIBRARIAN",
                true
        );

        assertThrows(
                PurchaseSuggestionNotFoundException.class,
                () -> service.review(
                        Long.MAX_VALUE,
                        new PurchaseSuggestionReviewCommand(
                                PurchaseSuggestionStatus.APPROVED,
                                null
                        )
                )
        );
    }

    @Test
    @WithMockUser(
            username = "disabled-reviewer@library.test",
            roles = "LIBRARIAN"
    )
    void disabledReviewerCannotDecide() {
        AppUser member = createUser(
                uniqueEmail("member"),
                "MEMBER",
                true
        );

        createUser(
                "disabled-reviewer@library.test",
                "LIBRARIAN",
                false
        );

        PurchaseSuggestion suggestion = createSuggestion(member);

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

        assertEquals(
                PurchaseSuggestionStatus.PENDING,
                suggestion.getStatus()
        );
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
                "Review",
                "User"
        );

        user.addRole(role);
        user.setEnabled(enabled);

        return userRepository.saveAndFlush(user);
    }

    private PurchaseSuggestion createSuggestion(AppUser member) {
        return suggestionRepository.saveAndFlush(
                new PurchaseSuggestion(
                        member,
                        "Suggested Book " + UUID.randomUUID(),
                        "Please consider adding this book."
                )
        );
    }

    private String uniqueEmail(String prefix) {
        return prefix + "-" + UUID.randomUUID()
                + "@library.test";
    }
}