package hr.algebra.librarylendingsystem;

import hr.algebra.librarylendingsystem.domain.PurchaseSuggestionStatus;
import hr.algebra.librarylendingsystem.security.WebSecurityConfig;
import hr.algebra.librarylendingsystem.service.PurchaseSuggestionService;
import hr.algebra.librarylendingsystem.service.dto.PurchaseSuggestionCommand;
import hr.algebra.librarylendingsystem.service.dto.PurchaseSuggestionHistoryItem;
import hr.algebra.librarylendingsystem.service.exception.InvalidPurchaseSuggestionException;
import hr.algebra.librarylendingsystem.web.MemberPurchaseSuggestionController;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.time.OffsetDateTime;
import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.sameInstance;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(MemberPurchaseSuggestionController.class)
@Import(WebSecurityConfig.class)
class MemberPurchaseSuggestionControllerTests {

    private static final String PATH =
            "/member/purchase-suggestions";

    private static final String VIEW =
            "member/purchase-suggestions";

    private static final String MEMBER_EMAIL =
            "member@library.test";

    private static final String SUCCESS_MESSAGE =
            "Your purchase suggestion was submitted successfully.";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PurchaseSuggestionService purchaseSuggestionService;

    @BeforeEach
    void setUp() {
        when(purchaseSuggestionService.findMySuggestions())
                .thenReturn(List.of());
    }

    @Test
    void memberCanOpenSuggestionPage() throws Exception {
        mockMvc.perform(
                        get(PATH)
                                .with(user(MEMBER_EMAIL)
                                        .roles("MEMBER"))
                )
                .andExpect(status().isOk())
                .andExpect(view().name(VIEW))
                .andExpect(model().attributeExists(
                        "suggestionForm",
                        "suggestions"
                ))
                .andExpect(model().attribute(
                        "activeNavigation",
                        "member-purchase-suggestions"
                ))
                .andExpect(content().string(
                        containsString("My Purchase Suggestions")
                ))
                .andExpect(content().string(
                        containsString("Suggest a Book")
                ))
                .andExpect(content().string(
                        containsString("Suggestion History")
                ))
                .andExpect(content().string(
                        containsString("name=\"_csrf\"")
                ));

        verify(purchaseSuggestionService)
                .findMySuggestions();
    }

    @Test
    void memberWithoutSuggestionsSeesEmptyState()
            throws Exception {

        mockMvc.perform(
                        get(PATH)
                                .with(user(MEMBER_EMAIL)
                                        .roles("MEMBER"))
                )
                .andExpect(status().isOk())
                .andExpect(content().string(
                        containsString(
                                "You have not submitted any purchase suggestions yet."
                        )
                ));
    }

    @Test
    void memberSeesPendingApprovedAndRejectedHistory()
            throws Exception {

        List<PurchaseSuggestionHistoryItem> history =
                List.of(
                        historyItem(
                                3L,
                                "Design Patterns",
                                PurchaseSuggestionStatus.PENDING,
                                null
                        ),
                        historyItem(
                                2L,
                                "Clean Code",
                                PurchaseSuggestionStatus.APPROVED,
                                "Approved for future acquisition."
                        ),
                        historyItem(
                                1L,
                                "Duplicate Book",
                                PurchaseSuggestionStatus.REJECTED,
                                "The library already has this title."
                        )
                );

        when(purchaseSuggestionService.findMySuggestions())
                .thenReturn(history);

        mockMvc.perform(
                        get(PATH)
                                .with(user(MEMBER_EMAIL)
                                        .roles("MEMBER"))
                )
                .andExpect(status().isOk())
                .andExpect(model().attribute(
                        "suggestions",
                        sameInstance(history)
                ))
                .andExpect(content().string(
                        containsString("Design Patterns")
                ))
                .andExpect(content().string(
                        containsString("Clean Code")
                ))
                .andExpect(content().string(
                        containsString("Duplicate Book")
                ))
                .andExpect(content().string(
                        containsString("suggestion-status--pending")
                ))
                .andExpect(content().string(
                        containsString("suggestion-status--approved")
                ))
                .andExpect(content().string(
                        containsString("suggestion-status--rejected")
                ))
                .andExpect(content().string(
                        containsString("Approved for future acquisition.")
                ))
                .andExpect(content().string(
                        containsString("The library already has this title.")
                ));
    }

    @Test
    void reviewedSuggestionWithoutNotesShowsFallback()
            throws Exception {

        when(purchaseSuggestionService.findMySuggestions())
                .thenReturn(List.of(
                        historyItem(
                                1L,
                                "Clean Code",
                                PurchaseSuggestionStatus.APPROVED,
                                null
                        )
                ));

        mockMvc.perform(
                        get(PATH)
                                .with(user(MEMBER_EMAIL)
                                        .roles("MEMBER"))
                )
                .andExpect(status().isOk())
                .andExpect(content().string(
                        containsString(
                                "No additional feedback was provided."
                        )
                ));
    }

    @Test
    void historyEscapesUserProvidedHtml()
            throws Exception {

        PurchaseSuggestionHistoryItem item =
                new PurchaseSuggestionHistoryItem(
                        1L,
                        "<script>alert(1)</script>",
                        "<img src=x onerror=alert(1)>",
                        PurchaseSuggestionStatus.REJECTED,
                        OffsetDateTime.parse("2026-12-18T10:00:00Z"),
                        OffsetDateTime.parse("2026-12-19T10:00:00Z"),
                        "<script>alert(2)</script>"
                );

        when(purchaseSuggestionService.findMySuggestions())
                .thenReturn(List.of(item));

        mockMvc.perform(
                        get(PATH)
                                .with(user(MEMBER_EMAIL)
                                        .roles("MEMBER"))
                )
                .andExpect(status().isOk())
                .andExpect(content().string(
                        containsString(
                                "&lt;script&gt;alert(1)&lt;/script&gt;"
                        )
                ))
                .andExpect(content().string(
                        not(containsString(
                                "<img src=x onerror=alert(1)>"
                        ))
                ))
                .andExpect(content().string(
                        not(containsString(
                                "<script>alert(2)</script>"
                        ))
                ));
    }

    @Test
    void validSubmissionRedirectsWithSuccessMessage()
            throws Exception {

        mockMvc.perform(
                        validSubmission()
                                .with(user(MEMBER_EMAIL)
                                        .roles("MEMBER"))
                                .with(csrf())
                )
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl(PATH))
                .andExpect(flash().attribute(
                        "successMessage",
                        SUCCESS_MESSAGE
                ));

        verify(purchaseSuggestionService).submit(
                new PurchaseSuggestionCommand(
                        "Clean Code",
                        "Please add this book to the library."
                )
        );

        verify(purchaseSuggestionService, never())
                .findMySuggestions();
    }

    @Test
    void submissionTrimsInputBeforeCallingService()
            throws Exception {

        mockMvc.perform(
                        post(PATH)
                                .with(user(MEMBER_EMAIL)
                                        .roles("MEMBER"))
                                .with(csrf())
                                .param(
                                        "suggestedTitle",
                                        "  Clean Code  "
                                )
                                .param(
                                        "description",
                                        "  Please add this book.  "
                                )
                )
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl(PATH));

        verify(purchaseSuggestionService).submit(
                new PurchaseSuggestionCommand(
                        "Clean Code",
                        "Please add this book."
                )
        );
    }

    @Test
    void extraRequestFieldsCannotOverrideSubmissionData()
            throws Exception {

        mockMvc.perform(
                        validSubmission()
                                .with(user(MEMBER_EMAIL)
                                        .roles("MEMBER"))
                                .with(csrf())
                                .param("memberId", "999")
                                .param("status", "APPROVED")
                                .param("reviewNotes", "Forged approval")
                )
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl(PATH));

        verify(purchaseSuggestionService).submit(
                new PurchaseSuggestionCommand(
                        "Clean Code",
                        "Please add this book to the library."
                )
        );
    }

    @Test
    void blankFieldsReturnValidationErrorsAndHistory()
            throws Exception {

        mockMvc.perform(
                        post(PATH)
                                .with(user(MEMBER_EMAIL)
                                        .roles("MEMBER"))
                                .with(csrf())
                                .param("suggestedTitle", "   ")
                                .param("description", "   ")
                )
                .andExpect(status().isOk())
                .andExpect(view().name(VIEW))
                .andExpect(model().attributeHasFieldErrors(
                        "suggestionForm",
                        "suggestedTitle",
                        "description"
                ))
                .andExpect(model().attributeExists("suggestions"))
                .andExpect(content().string(
                        containsString("Suggested title is required.")
                ))
                .andExpect(content().string(
                        containsString("Description is required.")
                ));

        verify(purchaseSuggestionService, never())
                .submit(any());

        verify(purchaseSuggestionService)
                .findMySuggestions();
    }

    @Test
    void titleExceedingMaximumLengthIsRejected()
            throws Exception {

        mockMvc.perform(
                        post(PATH)
                                .with(user(MEMBER_EMAIL)
                                        .roles("MEMBER"))
                                .with(csrf())
                                .param(
                                        "suggestedTitle",
                                        "A".repeat(256)
                                )
                                .param("description", "Valid description.")
                )
                .andExpect(status().isOk())
                .andExpect(view().name(VIEW))
                .andExpect(model().attributeHasFieldErrors(
                        "suggestionForm",
                        "suggestedTitle"
                ));

        verify(purchaseSuggestionService, never())
                .submit(any());
    }

    @Test
    void descriptionExceedingMaximumLengthIsRejected()
            throws Exception {

        mockMvc.perform(
                        post(PATH)
                                .with(user(MEMBER_EMAIL)
                                        .roles("MEMBER"))
                                .with(csrf())
                                .param("suggestedTitle", "Clean Code")
                                .param(
                                        "description",
                                        "A".repeat(4001)
                                )
                )
                .andExpect(status().isOk())
                .andExpect(view().name(VIEW))
                .andExpect(model().attributeHasFieldErrors(
                        "suggestionForm",
                        "description"
                ));

        verify(purchaseSuggestionService, never())
                .submit(any());
    }

    @Test
    void maximumAllowedFieldLengthsAreAccepted()
            throws Exception {

        String title = "A".repeat(255);
        String description = "B".repeat(4000);

        mockMvc.perform(
                        post(PATH)
                                .with(user(MEMBER_EMAIL)
                                        .roles("MEMBER"))
                                .with(csrf())
                                .param("suggestedTitle", title)
                                .param("description", description)
                )
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl(PATH));

        verify(purchaseSuggestionService).submit(
                new PurchaseSuggestionCommand(
                        title,
                        description
                )
        );
    }

    @Test
    void serviceValidationFailureReturnsFormAndHistory()
            throws Exception {

        when(purchaseSuggestionService.submit(
                any(PurchaseSuggestionCommand.class)
        )).thenThrow(
                new InvalidPurchaseSuggestionException(
                        "Invalid purchase suggestion."
                )
        );

        mockMvc.perform(
                        validSubmission()
                                .with(user(MEMBER_EMAIL)
                                        .roles("MEMBER"))
                                .with(csrf())
                )
                .andExpect(status().isOk())
                .andExpect(view().name(VIEW))
                .andExpect(model().attributeHasErrors(
                        "suggestionForm"
                ))
                .andExpect(model().attributeExists("suggestions"))
                .andExpect(content().string(
                        containsString("Invalid purchase suggestion.")
                ));

        verify(purchaseSuggestionService)
                .findMySuggestions();
    }

    @Test
    void anonymousVisitorCannotOpenSuggestionPage()
            throws Exception {

        mockMvc.perform(get(PATH))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));

        verifyNoInteractions(purchaseSuggestionService);
    }

    @Test
    void anonymousVisitorCannotSubmitSuggestion()
            throws Exception {

        mockMvc.perform(
                        validSubmission().with(csrf())
                )
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));

        verifyNoInteractions(purchaseSuggestionService);
    }

    @Test
    void librarianWithoutMemberRoleCannotOpenPage()
            throws Exception {

        mockMvc.perform(
                        get(PATH)
                                .with(user("librarian@library.test")
                                        .roles("LIBRARIAN"))
                )
                .andExpect(status().isForbidden());

        verifyNoInteractions(purchaseSuggestionService);
    }

    @Test
    void librarianWithoutMemberRoleCannotSubmit()
            throws Exception {

        mockMvc.perform(
                        validSubmission()
                                .with(user("librarian@library.test")
                                        .roles("LIBRARIAN"))
                                .with(csrf())
                )
                .andExpect(status().isForbidden());

        verifyNoInteractions(purchaseSuggestionService);
    }

    @Test
    void administratorWithoutMemberRoleCannotOpenPage()
            throws Exception {

        mockMvc.perform(
                        get(PATH)
                                .with(user("admin@library.test")
                                        .roles("ADMIN"))
                )
                .andExpect(status().isForbidden());

        verifyNoInteractions(purchaseSuggestionService);
    }

    @Test
    void administratorWithoutMemberRoleCannotSubmit()
            throws Exception {

        mockMvc.perform(
                        validSubmission()
                                .with(user("admin@library.test")
                                        .roles("ADMIN"))
                                .with(csrf())
                )
                .andExpect(status().isForbidden());

        verifyNoInteractions(purchaseSuggestionService);
    }

    @Test
    void submissionWithoutCsrfIsForbidden()
            throws Exception {

        mockMvc.perform(
                        validSubmission()
                                .with(user(MEMBER_EMAIL)
                                        .roles("MEMBER"))
                )
                .andExpect(status().isForbidden());

        verifyNoInteractions(purchaseSuggestionService);
    }

    @Test
    void submissionWithInvalidCsrfIsForbidden()
            throws Exception {

        mockMvc.perform(
                        validSubmission()
                                .with(user(MEMBER_EMAIL)
                                        .roles("MEMBER"))
                                .with(csrf().useInvalidToken())
                )
                .andExpect(status().isForbidden());

        verifyNoInteractions(purchaseSuggestionService);
    }

    @Test
    void serviceAccessDenialIsReturnedAsForbidden()
            throws Exception {

        when(purchaseSuggestionService.findMySuggestions())
                .thenThrow(new AccessDeniedException(
                        "The authenticated member account is unavailable."
                ));

        mockMvc.perform(
                        get(PATH)
                                .with(user(MEMBER_EMAIL)
                                        .roles("MEMBER"))
                )
                .andExpect(status().isForbidden());
    }

    @Test
    void suggestionNavigationIsActiveOnDesktopAndMobile()
            throws Exception {

        String html = mockMvc.perform(
                        get(PATH)
                                .with(user(MEMBER_EMAIL)
                                        .roles("MEMBER"))
                )
                .andExpect(status().isOk())
                .andExpect(content().string(
                        containsString(
                                "sidebar-navigation__item--active"
                        )
                ))
                .andExpect(content().string(
                        containsString(
                                "mobile-navigation__link--active"
                        )
                ))
                .andReturn()
                .getResponse()
                .getContentAsString();

        org.junit.jupiter.api.Assertions.assertEquals(
                2L,
                java.util.regex.Pattern
                        .compile(
                                "<a\\b(?=[^>]*href=\"/member/purchase-suggestions\")"
                                        + "(?=[^>]*aria-current=\"page\")[^>]*>"
                        )
                        .matcher(html)
                        .results()
                        .count()
        );

        org.junit.jupiter.api.Assertions.assertFalse(
                java.util.regex.Pattern
                        .compile(
                                "<a\\b(?=[^>]*href=\"/catalog\")"
                                        + "(?=[^>]*aria-current=\"page\")[^>]*>"
                        )
                        .matcher(html)
                        .find()
        );
    }

    @Test
    void successFlashMessageIsRendered()
            throws Exception {

        mockMvc.perform(
                        get(PATH)
                                .with(user(MEMBER_EMAIL)
                                        .roles("MEMBER"))
                                .flashAttr(
                                        "successMessage",
                                        SUCCESS_MESSAGE
                                )
                )
                .andExpect(status().isOk())
                .andExpect(content().string(
                        containsString(SUCCESS_MESSAGE)
                ));
    }

    private MockHttpServletRequestBuilder validSubmission() {
        return post(PATH)
                .param("suggestedTitle", "Clean Code")
                .param(
                        "description",
                        "Please add this book to the library."
                );
    }

    private PurchaseSuggestionHistoryItem historyItem(
            Long id,
            String title,
            PurchaseSuggestionStatus status,
            String reviewNotes
    ) {
        return new PurchaseSuggestionHistoryItem(
                id,
                title,
                "Please add this book to the library.",
                status,
                OffsetDateTime.parse("2026-12-18T10:00:00Z"),
                status == PurchaseSuggestionStatus.PENDING
                        ? null
                        : OffsetDateTime.parse("2026-12-19T10:00:00Z"),
                reviewNotes
        );
    }
}