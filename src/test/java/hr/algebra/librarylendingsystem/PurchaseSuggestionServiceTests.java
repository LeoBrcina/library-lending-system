package hr.algebra.librarylendingsystem;

import hr.algebra.librarylendingsystem.domain.AppUser;
import hr.algebra.librarylendingsystem.domain.PurchaseSuggestion;
import hr.algebra.librarylendingsystem.domain.PurchaseSuggestionStatus;
import hr.algebra.librarylendingsystem.domain.Role;
import hr.algebra.librarylendingsystem.repository.AppUserRepository;
import hr.algebra.librarylendingsystem.repository.PurchaseSuggestionRepository;
import hr.algebra.librarylendingsystem.service.PurchaseSuggestionConfirmationResolver;
import hr.algebra.librarylendingsystem.service.PurchaseSuggestionServiceImpl;
import hr.algebra.librarylendingsystem.service.dto.PurchaseSuggestionCommand;
import hr.algebra.librarylendingsystem.service.dto.PurchaseSuggestionSubmission;
import hr.algebra.librarylendingsystem.service.exception.InvalidPurchaseSuggestionException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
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

class PurchaseSuggestionServiceTests {

    private static final String MEMBER_EMAIL =
            "member@library.test";

    private static final OffsetDateTime SUBMITTED_AT =
            OffsetDateTime.parse("2026-12-18T16:00:00Z");

    private PurchaseSuggestionRepository purchaseSuggestionRepository;
    private AppUserRepository appUserRepository;
    private PurchaseSuggestionServiceImpl service;
    private AppUser member;
    private Role memberRole;

    @BeforeEach
    void setUp() {
        purchaseSuggestionRepository =
                mock(PurchaseSuggestionRepository.class);

        appUserRepository =
                mock(AppUserRepository.class);

        service = new PurchaseSuggestionServiceImpl(
                purchaseSuggestionRepository,
                appUserRepository,
                mock(PurchaseSuggestionConfirmationResolver.class)
        );

        member = new AppUser(
                MEMBER_EMAIL,
                "stored-password-hash",
                "Test",
                "Member"
        );

        memberRole = new Role("MEMBER");
        member.addRole(memberRole);

        when(appUserRepository.findWithRolesByEmailIgnoreCase(MEMBER_EMAIL))
                .thenReturn(Optional.of(member));

        when(purchaseSuggestionRepository.saveAndFlush(
                any(PurchaseSuggestion.class)
        )).thenAnswer(invocation -> {
            PurchaseSuggestion suggestion =
                    invocation.getArgument(0);

            ReflectionTestUtils.setField(
                    suggestion,
                    "id",
                    42L
            );

            ReflectionTestUtils.setField(
                    suggestion,
                    "submittedAt",
                    SUBMITTED_AT
            );

            return suggestion;
        });

        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(
                        MEMBER_EMAIL,
                        "unused",
                        List.of(
                                new SimpleGrantedAuthority(
                                        "ROLE_MEMBER"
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
    void shouldSubmitSuggestionForAuthenticatedMember() {
        PurchaseSuggestionSubmission result =
                service.submit(
                        new PurchaseSuggestionCommand(
                                "  Clean Code  ",
                                "  Please add this book.  "
                        )
                );

        ArgumentCaptor<PurchaseSuggestion> captor =
                ArgumentCaptor.forClass(
                        PurchaseSuggestion.class
                );

        verify(purchaseSuggestionRepository)
                .saveAndFlush(captor.capture());

        PurchaseSuggestion saved = captor.getValue();

        assertSame(member, saved.getMember());
        assertEquals("Clean Code", saved.getSuggestedTitle());
        assertEquals(
                "Please add this book.",
                saved.getDescription()
        );

        assertEquals(
                PurchaseSuggestionStatus.PENDING,
                saved.getStatus()
        );

        assertNull(saved.getReviewedBy());
        assertNull(saved.getReviewedAt());
        assertNull(saved.getConfirmedCategories());
        assertNull(saved.getConfirmedDuplicates());

        assertEquals(42L, result.id());
        assertEquals("Clean Code", result.suggestedTitle());
        assertEquals(
                "Please add this book.",
                result.description()
        );

        assertEquals(
                PurchaseSuggestionStatus.PENDING,
                result.status()
        );

        assertEquals(SUBMITTED_AT, result.submittedAt());

        verify(appUserRepository)
                .findWithRolesByEmailIgnoreCase(MEMBER_EMAIL);
    }

    @Test
    void shouldRejectNullCommand() {
        assertInvalid(null);
    }

    @Test
    void shouldRejectNullTitle() {
        assertInvalid(
                new PurchaseSuggestionCommand(
                        null,
                        "A valid description"
                )
        );
    }

    @Test
    void shouldRejectBlankTitle() {
        assertInvalid(
                new PurchaseSuggestionCommand(
                        "   ",
                        "A valid description"
                )
        );
    }

    @Test
    void shouldRejectTitleLongerThan255Characters() {
        assertInvalid(
                new PurchaseSuggestionCommand(
                        "A".repeat(256),
                        "A valid description"
                )
        );
    }

    @Test
    void shouldRejectNullDescription() {
        assertInvalid(
                new PurchaseSuggestionCommand(
                        "Clean Code",
                        null
                )
        );
    }

    @Test
    void shouldRejectBlankDescription() {
        assertInvalid(
                new PurchaseSuggestionCommand(
                        "Clean Code",
                        "   "
                )
        );
    }

    @Test
    void shouldRejectDescriptionLongerThan4000Characters() {
        assertInvalid(
                new PurchaseSuggestionCommand(
                        "Clean Code",
                        "A".repeat(4001)
                )
        );
    }

    @Test
    void shouldAcceptMaximumFieldLengths() {
        PurchaseSuggestionSubmission result =
                service.submit(
                        new PurchaseSuggestionCommand(
                                "A".repeat(255),
                                "B".repeat(4000)
                        )
                );

        assertEquals(
                255,
                result.suggestedTitle().length()
        );

        assertEquals(
                4000,
                result.description().length()
        );

        verify(purchaseSuggestionRepository)
                .saveAndFlush(any(PurchaseSuggestion.class));
    }

    @Test
    void shouldRejectSubmissionWithoutAuthentication() {
        SecurityContextHolder.clearContext();

        assertThrows(
                AccessDeniedException.class,
                () -> service.submit(validCommand())
        );

        verify(purchaseSuggestionRepository, never())
                .saveAndFlush(any(PurchaseSuggestion.class));
    }

    @Test
    void shouldRejectMemberMissingFromDatabase() {
        when(appUserRepository.findWithRolesByEmailIgnoreCase(MEMBER_EMAIL))
                .thenReturn(Optional.empty());

        assertThrows(
                AccessDeniedException.class,
                () -> service.submit(validCommand())
        );

        verify(purchaseSuggestionRepository, never())
                .saveAndFlush(any(PurchaseSuggestion.class));
    }

    @Test
    void shouldRejectDisabledMemberAccount() {
        member.setEnabled(false);

        assertThrows(
                AccessDeniedException.class,
                () -> service.submit(validCommand())
        );

        verify(purchaseSuggestionRepository, never())
                .saveAndFlush(any(PurchaseSuggestion.class));
    }

    @Test
    void shouldRejectStaleMemberAuthority() {
        member.removeRole(memberRole);
        member.addRole(new Role("LIBRARIAN"));

        assertThrows(
                AccessDeniedException.class,
                () -> service.submit(validCommand())
        );

        verify(purchaseSuggestionRepository, never())
                .saveAndFlush(any(PurchaseSuggestion.class));
    }

    private PurchaseSuggestionCommand validCommand() {
        return new PurchaseSuggestionCommand(
                "Clean Code",
                "Please add this book to the library."
        );
    }

    private void assertInvalid(
            PurchaseSuggestionCommand command
    ) {
        assertThrows(
                InvalidPurchaseSuggestionException.class,
                () -> service.submit(command)
        );

        verify(purchaseSuggestionRepository, never())
                .saveAndFlush(any(PurchaseSuggestion.class));
    }
}