package hr.algebra.librarylendingsystem;

import hr.algebra.librarylendingsystem.domain.AppUser;
import hr.algebra.librarylendingsystem.domain.PurchaseSuggestion;
import hr.algebra.librarylendingsystem.domain.PurchaseSuggestionStatus;
import hr.algebra.librarylendingsystem.domain.Role;
import hr.algebra.librarylendingsystem.repository.AppUserRepository;
import hr.algebra.librarylendingsystem.repository.PurchaseSuggestionRepository;
import hr.algebra.librarylendingsystem.service.PurchaseSuggestionConfirmationResolver;
import hr.algebra.librarylendingsystem.service.PurchaseSuggestionServiceImpl;
import hr.algebra.librarylendingsystem.service.dto.PurchaseSuggestionConfirmation;
import hr.algebra.librarylendingsystem.service.dto.PurchaseSuggestionReviewCommand;
import hr.algebra.librarylendingsystem.service.dto.PurchaseSuggestionReviewDetails;
import hr.algebra.librarylendingsystem.service.exception.InvalidPurchaseSuggestionException;
import hr.algebra.librarylendingsystem.service.exception.PurchaseSuggestionNotFoundException;
import hr.algebra.librarylendingsystem.service.exception.PurchaseSuggestionReviewConflictException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class PurchaseSuggestionReviewServiceTests {

    private static final String REVIEWER_EMAIL =
            "reviewer@library.test";

    private PurchaseSuggestionRepository suggestionRepository;
    private AppUserRepository appUserRepository;
    private PurchaseSuggestionConfirmationResolver confirmationResolver;
    private PurchaseSuggestionServiceImpl service;
    private PurchaseSuggestion suggestion;
    private AppUser reviewer;
    private Role librarianRole;

    @BeforeEach
    void setUp() {
        suggestionRepository =
                mock(PurchaseSuggestionRepository.class);

        appUserRepository =
                mock(AppUserRepository.class);

        confirmationResolver =
                mock(PurchaseSuggestionConfirmationResolver.class);

        service = new PurchaseSuggestionServiceImpl(
                suggestionRepository,
                appUserRepository,
                confirmationResolver
        );

        AppUser member = new AppUser(
                "member@library.test",
                "stored-hash",
                "Test",
                "Member"
        );

        ReflectionTestUtils.setField(member, "id", 11L);

        reviewer = new AppUser(
                REVIEWER_EMAIL,
                "stored-hash",
                "Test",
                "Reviewer"
        );

        ReflectionTestUtils.setField(reviewer, "id", 22L);

        librarianRole = new Role("LIBRARIAN");
        reviewer.addRole(librarianRole);

        suggestion = new PurchaseSuggestion(
                member,
                "Clean Code",
                "Please add this book."
        );

        ReflectionTestUtils.setField(suggestion, "id", 33L);
        ReflectionTestUtils.setField(
                suggestion,
                "submittedAt",
                OffsetDateTime.parse("2026-12-18T16:00:00Z")
        );

        when(appUserRepository.findWithRolesByEmailIgnoreCase(REVIEWER_EMAIL))
                .thenReturn(Optional.of(reviewer));

        when(suggestionRepository.findByIdForUpdate(33L))
                .thenReturn(Optional.of(suggestion));

        when(suggestionRepository.saveAndFlush(
                any(PurchaseSuggestion.class)
        )).thenAnswer(invocation -> invocation.getArgument(0));

        when(confirmationResolver.resolve(
                33L,
                null,
                List.of(),
                List.of()
        )).thenReturn(
                new PurchaseSuggestionConfirmation(
                        null,
                        List.of(),
                        List.of()
                )
        );

        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(
                        REVIEWER_EMAIL,
                        "unused",
                        List.of(
                                new SimpleGrantedAuthority(
                                        "ROLE_LIBRARIAN"
                                )
                        )
                )
        );
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void shouldApproveSuggestionAndRecordReviewer() {
        PurchaseSuggestionReviewDetails result =
                service.review(
                        33L,
                        new PurchaseSuggestionReviewCommand(
                                PurchaseSuggestionStatus.APPROVED,
                                "  Catalog checked.  "
                        )
                );

        assertEquals(
                PurchaseSuggestionStatus.APPROVED,
                result.status()
        );

        assertEquals(22L, result.reviewedById());
        assertEquals(REVIEWER_EMAIL, result.reviewedByEmail());
        assertEquals("Catalog checked.", result.reviewNotes());
        assertNotNull(result.reviewedAt());

        assertEquals(
                PurchaseSuggestionStatus.APPROVED,
                suggestion.getStatus()
        );

        assertSame(reviewer, suggestion.getReviewedBy());

        assertNotNull(result.confirmation());
        assertNull(result.confirmation().reviewedAiResultId());
        assertTrue(
                result.confirmation().confirmedCategories().isEmpty()
        );
        assertTrue(
                result.confirmation().confirmedDuplicates().isEmpty()
        );

        InOrder order = inOrder(
                suggestionRepository,
                confirmationResolver
        );

        order.verify(suggestionRepository)
                .findByIdForUpdate(33L);

        order.verify(confirmationResolver)
                .resolve(
                        33L,
                        null,
                        List.of(),
                        List.of()
                );

        order.verify(suggestionRepository)
                .saveAndFlush(suggestion);
    }

    @Test
    void shouldRejectSuggestionWithoutNotes() {
        PurchaseSuggestionReviewDetails result =
                service.review(
                        33L,
                        new PurchaseSuggestionReviewCommand(
                                PurchaseSuggestionStatus.REJECTED,
                                null
                        )
                );

        assertEquals(
                PurchaseSuggestionStatus.REJECTED,
                result.status()
        );

        assertNull(result.reviewNotes());
        assertNotNull(result.reviewedAt());
        assertNotNull(result.confirmation());
    }

    @Test
    void shouldConvertBlankNotesToNull() {
        PurchaseSuggestionReviewDetails result =
                service.review(
                        33L,
                        new PurchaseSuggestionReviewCommand(
                                PurchaseSuggestionStatus.APPROVED,
                                "   "
                        )
                );

        assertNull(result.reviewNotes());
    }

    @Test
    void shouldAcceptMaximumNoteLength() {
        String notes = "A".repeat(2000);

        PurchaseSuggestionReviewDetails result =
                service.review(
                        33L,
                        new PurchaseSuggestionReviewCommand(
                                PurchaseSuggestionStatus.APPROVED,
                                notes
                        )
                );

        assertEquals(notes, result.reviewNotes());
    }

    @Test
    void shouldFindPendingSuggestions() {
        when(suggestionRepository
                .findByStatusOrderBySubmittedAtAscIdAsc(
                        PurchaseSuggestionStatus.PENDING
                ))
                .thenReturn(List.of(suggestion));

        List<PurchaseSuggestionReviewDetails> results =
                service.findPendingForReview();

        assertEquals(1, results.size());
        assertEquals(33L, results.getFirst().id());

        assertEquals(
                "member@library.test",
                results.getFirst().memberEmail()
        );

        assertNull(results.getFirst().confirmation());
    }

    @Test
    void shouldFindReviewDetails() {
        when(suggestionRepository.findForReviewById(33L))
                .thenReturn(Optional.of(suggestion));

        PurchaseSuggestionReviewDetails result =
                service.findReviewDetails(33L);

        assertEquals(33L, result.id());
        assertEquals("Clean Code", result.suggestedTitle());

        assertEquals(
                PurchaseSuggestionStatus.PENDING,
                result.status()
        );

        assertNull(result.reviewedById());
        assertNull(result.confirmation());
    }

    @Test
    void shouldRejectNullCommand() {
        assertInvalidReview(33L, null);
    }

    @Test
    void shouldRejectNullDecision() {
        assertInvalidReview(
                33L,
                new PurchaseSuggestionReviewCommand(
                        null,
                        "Some notes"
                )
        );
    }

    @Test
    void shouldRejectPendingAsFinalDecision() {
        assertInvalidReview(
                33L,
                new PurchaseSuggestionReviewCommand(
                        PurchaseSuggestionStatus.PENDING,
                        "Some notes"
                )
        );
    }

    @Test
    void shouldRejectOversizedNotes() {
        assertInvalidReview(
                33L,
                new PurchaseSuggestionReviewCommand(
                        PurchaseSuggestionStatus.APPROVED,
                        "A".repeat(2001)
                )
        );
    }

    @Test
    void shouldRejectNullSuggestionId() {
        assertInvalidReview(null, validCommand());
    }

    @Test
    void shouldRejectNonPositiveSuggestionId() {
        assertInvalidReview(0L, validCommand());
    }

    @Test
    void shouldRejectMissingSuggestion() {
        when(suggestionRepository.findByIdForUpdate(33L))
                .thenReturn(Optional.empty());

        assertThrows(
                PurchaseSuggestionNotFoundException.class,
                () -> service.review(33L, validCommand())
        );

        verify(suggestionRepository, never())
                .saveAndFlush(any(PurchaseSuggestion.class));

        verifyNoInteractions(confirmationResolver);
    }

    @Test
    void shouldRejectAlreadyReviewedSuggestion() {
        suggestion.setStatus(PurchaseSuggestionStatus.APPROVED);

        assertThrows(
                PurchaseSuggestionReviewConflictException.class,
                () -> service.review(33L, validCommand())
        );

        verify(suggestionRepository, never())
                .saveAndFlush(any(PurchaseSuggestion.class));

        verifyNoInteractions(confirmationResolver);
    }

    @Test
    void shouldRejectMissingReviewerAccount() {
        when(appUserRepository.findWithRolesByEmailIgnoreCase(REVIEWER_EMAIL))
                .thenReturn(Optional.empty());

        assertThrows(
                AccessDeniedException.class,
                () -> service.review(33L, validCommand())
        );

        verify(suggestionRepository, never())
                .saveAndFlush(any(PurchaseSuggestion.class));
    }

    @Test
    void shouldRejectDisabledReviewer() {
        reviewer.setEnabled(false);

        assertThrows(
                AccessDeniedException.class,
                () -> service.review(33L, validCommand())
        );

        verify(suggestionRepository, never())
                .saveAndFlush(any(PurchaseSuggestion.class));
    }

    @Test
    void shouldRejectMissingAuthentication() {
        SecurityContextHolder.clearContext();

        assertThrows(
                AccessDeniedException.class,
                () -> service.review(33L, validCommand())
        );

        verify(suggestionRepository, never())
                .saveAndFlush(any(PurchaseSuggestion.class));
    }

    @Test
    void shouldRejectMissingCategoryCollection() {
        assertInvalidReview(
                33L,
                new PurchaseSuggestionReviewCommand(
                        PurchaseSuggestionStatus.APPROVED,
                        null,
                        null,
                        null,
                        List.of()
                )
        );
    }

    @Test
    void shouldRejectMissingDuplicateCollection() {
        assertInvalidReview(
                33L,
                new PurchaseSuggestionReviewCommand(
                        PurchaseSuggestionStatus.REJECTED,
                        null,
                        null,
                        List.of(),
                        null
                )
        );
    }

    @Test
    void shouldRejectStaleStaffAuthorityAcrossOperations() {
        reviewer.removeRole(librarianRole);
        reviewer.addRole(new Role("MEMBER"));

        assertThrows(
                AccessDeniedException.class,
                () -> service.findPendingForReview()
        );

        assertThrows(
                AccessDeniedException.class,
                () -> service.findReviewDetails(33L)
        );

        assertThrows(
                AccessDeniedException.class,
                () -> service.review(33L, validCommand())
        );

        verifyNoInteractions(
                suggestionRepository,
                confirmationResolver
        );
    }

    @Test
    void shouldNotModifySuggestionWhenConfirmationIsInvalid() {
        when(confirmationResolver.resolve(
                33L,
                null,
                List.of("UNKNOWN"),
                List.of()
        )).thenThrow(
                new InvalidPurchaseSuggestionException(
                        "A confirmed category is no longer available."
                )
        );

        assertThrows(
                InvalidPurchaseSuggestionException.class,
                () -> service.review(
                        33L,
                        new PurchaseSuggestionReviewCommand(
                                PurchaseSuggestionStatus.APPROVED,
                                "Review notes.",
                                null,
                                List.of("UNKNOWN"),
                                List.of()
                        )
                )
        );

        assertEquals(
                PurchaseSuggestionStatus.PENDING,
                suggestion.getStatus()
        );

        assertNull(suggestion.getReviewedBy());
        assertNull(suggestion.getReviewedAt());
        assertNull(suggestion.getReviewNotes());
        assertNull(suggestion.getReviewedAiResultId());
        assertNull(suggestion.getConfirmedCategories());
        assertNull(suggestion.getConfirmedDuplicates());

        verify(suggestionRepository, never())
                .saveAndFlush(any(PurchaseSuggestion.class));
    }

    private PurchaseSuggestionReviewCommand validCommand() {
        return new PurchaseSuggestionReviewCommand(
                PurchaseSuggestionStatus.APPROVED,
                "Approved for consideration."
        );
    }

    private void assertInvalidReview(
            Long suggestionId,
            PurchaseSuggestionReviewCommand command
    ) {
        assertThrows(
                InvalidPurchaseSuggestionException.class,
                () -> service.review(suggestionId, command)
        );

        verify(suggestionRepository, never())
                .saveAndFlush(any(PurchaseSuggestion.class));

        verifyNoInteractions(confirmationResolver);
    }
}