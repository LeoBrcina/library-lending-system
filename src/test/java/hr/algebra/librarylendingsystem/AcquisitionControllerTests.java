package hr.algebra.librarylendingsystem;

import hr.algebra.librarylendingsystem.domain.PurchaseSuggestionStatus;
import hr.algebra.librarylendingsystem.security.WebSecurityConfig;
import hr.algebra.librarylendingsystem.service.PurchaseSuggestionService;
import hr.algebra.librarylendingsystem.service.ai.PurchaseSuggestionAnalysisHistoryService;
import hr.algebra.librarylendingsystem.service.ai.PurchaseSuggestionAnalysisService;
import hr.algebra.librarylendingsystem.service.dto.PurchaseSuggestionReviewDetails;
import hr.algebra.librarylendingsystem.service.exception.InvalidPurchaseSuggestionException;
import hr.algebra.librarylendingsystem.service.exception.PurchaseSuggestionNotFoundException;
import hr.algebra.librarylendingsystem.web.AcquisitionController;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.regex.Pattern;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.sameInstance;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(AcquisitionController.class)
@Import(WebSecurityConfig.class)
class AcquisitionControllerTests {

    private static final String PATH =
            "/staff/acquisitions";

    private static final String LIST_VIEW =
            "staff/acquisitions/list";

    private static final String DETAILS_VIEW =
            "staff/acquisitions/details";

    private static final String LIBRARIAN_EMAIL =
            "librarian@library.test";

    private static final String ADMIN_EMAIL =
            "admin@library.test";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PurchaseSuggestionService purchaseSuggestionService;

    @MockitoBean
    private PurchaseSuggestionAnalysisService analysisService;

    @MockitoBean
    private PurchaseSuggestionAnalysisHistoryService historyService;

    @BeforeEach
    void setUp() {
        when(purchaseSuggestionService.findPendingForReview())
                .thenReturn(List.of());

        when(historyService.findHistory(anyLong()))
                .thenReturn(List.of());
    }

    @Test
    void librarianCanOpenAcquisitionQueue()
            throws Exception {

        mockMvc.perform(
                        get(PATH)
                                .with(user(LIBRARIAN_EMAIL)
                                        .roles("LIBRARIAN"))
                )
                .andExpect(status().isOk())
                .andExpect(view().name(LIST_VIEW))
                .andExpect(model().attributeExists("suggestions"))
                .andExpect(model().attribute(
                        "activeNavigation",
                        "staff-acquisitions"
                ))
                .andExpect(content().string(
                        containsString("Pending Suggestions")
                ));

        verify(purchaseSuggestionService)
                .findPendingForReview();
    }

    @Test
    void administratorCanOpenAcquisitionQueue()
            throws Exception {

        mockMvc.perform(
                        get(PATH)
                                .with(user(ADMIN_EMAIL)
                                        .roles("ADMIN"))
                )
                .andExpect(status().isOk())
                .andExpect(view().name(LIST_VIEW));

        verify(purchaseSuggestionService)
                .findPendingForReview();
    }

    @Test
    void emptyQueueShowsEmptyState()
            throws Exception {

        mockMvc.perform(
                        get(PATH)
                                .with(user(LIBRARIAN_EMAIL)
                                        .roles("LIBRARIAN"))
                )
                .andExpect(status().isOk())
                .andExpect(content().string(
                        containsString(
                                "There are no pending purchase suggestions."
                        )
                ));
    }

    @Test
    void queueDisplaysPendingSuggestions()
            throws Exception {

        List<PurchaseSuggestionReviewDetails> suggestions =
                List.of(
                        pendingSuggestion(10L, "Clean Code"),
                        pendingSuggestion(11L, "Design Patterns")
                );

        when(purchaseSuggestionService.findPendingForReview())
                .thenReturn(suggestions);

        mockMvc.perform(
                        get(PATH)
                                .with(user(LIBRARIAN_EMAIL)
                                        .roles("LIBRARIAN"))
                )
                .andExpect(status().isOk())
                .andExpect(model().attribute(
                        "suggestions",
                        sameInstance(suggestions)
                ))
                .andExpect(content().string(
                        containsString("Clean Code")
                ))
                .andExpect(content().string(
                        containsString("Design Patterns")
                ))
                .andExpect(content().string(
                        containsString("member@library.test")
                ))
                .andExpect(content().string(
                        containsString(
                                "href=\"/staff/acquisitions/10\""
                        )
                ))
                .andExpect(content().string(
                        containsString(
                                "href=\"/staff/acquisitions/11\""
                        )
                ))
                .andExpect(content().string(
                        containsString(
                                "acquisition-queue__mobile-list"
                        )
                ))
                .andExpect(content().string(
                        containsString(
                                "suggestion-status--pending"
                        )
                ));
    }

    @Test
    void queuePreservesServiceOrdering()
            throws Exception {

        when(purchaseSuggestionService.findPendingForReview())
                .thenReturn(List.of(
                        pendingSuggestion(20L, "First Suggestion"),
                        pendingSuggestion(10L, "Second Suggestion")
                ));

        String html = mockMvc.perform(
                        get(PATH)
                                .with(user(LIBRARIAN_EMAIL)
                                        .roles("LIBRARIAN"))
                )
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        assertTrue(
                html.indexOf("First Suggestion")
                        < html.indexOf("Second Suggestion")
        );
    }

    @Test
    void librarianCanOpenPendingSuggestionDetails()
            throws Exception {

        PurchaseSuggestionReviewDetails suggestion =
                pendingSuggestion(10L, "Clean Code");

        when(purchaseSuggestionService.findReviewDetails(10L))
                .thenReturn(suggestion);

        mockMvc.perform(
                        get(PATH + "/10")
                                .with(user(LIBRARIAN_EMAIL)
                                        .roles("LIBRARIAN"))
                )
                .andExpect(status().isOk())
                .andExpect(view().name(DETAILS_VIEW))
                .andExpect(model().attribute(
                        "suggestion",
                        sameInstance(suggestion)
                ))
                .andExpect(model().attribute(
                        "activeNavigation",
                        "staff-acquisitions"
                ))
                .andExpect(content().string(
                        containsString("Clean Code")
                ))
                .andExpect(content().string(
                        containsString("member@library.test")
                ))
                .andExpect(content().string(
                        containsString(
                                "Please add this book to the library."
                        )
                ))
                .andExpect(content().string(
                        containsString("suggestion-status--pending")
                ))
                .andExpect(content().string(
                        containsString(
                                "This suggestion is awaiting a librarian's"
                        )
                ))
                .andExpect(content().string(
                        containsString("Back to Acquisitions")
                ));

        verify(purchaseSuggestionService)
                .findReviewDetails(10L);
    }

    @Test
    void administratorCanOpenSuggestionDetails()
            throws Exception {

        when(purchaseSuggestionService.findReviewDetails(10L))
                .thenReturn(
                        pendingSuggestion(10L, "Clean Code")
                );

        mockMvc.perform(
                        get(PATH + "/10")
                                .with(user(ADMIN_EMAIL)
                                        .roles("ADMIN"))
                )
                .andExpect(status().isOk())
                .andExpect(view().name(DETAILS_VIEW));
    }

    @Test
    void approvedSuggestionDisplaysExistingReview()
            throws Exception {

        when(purchaseSuggestionService.findReviewDetails(10L))
                .thenReturn(
                        reviewedSuggestion(
                                10L,
                                PurchaseSuggestionStatus.APPROVED,
                                "Approved for future acquisition."
                        )
                );

        mockMvc.perform(
                        get(PATH + "/10")
                                .with(user(LIBRARIAN_EMAIL)
                                        .roles("LIBRARIAN"))
                )
                .andExpect(status().isOk())
                .andExpect(content().string(
                        containsString("suggestion-status--approved")
                ))
                .andExpect(content().string(
                        containsString("reviewer@library.test")
                ))
                .andExpect(content().string(
                        containsString(
                                "Approved for future acquisition."
                        )
                ))
                .andExpect(content().string(
                        containsString(
                                "Approval records an acquisition decision."
                        )
                ));
    }

    @Test
    void rejectedSuggestionDisplaysExistingReview()
            throws Exception {

        when(purchaseSuggestionService.findReviewDetails(10L))
                .thenReturn(
                        reviewedSuggestion(
                                10L,
                                PurchaseSuggestionStatus.REJECTED,
                                "The library already has this title."
                        )
                );

        mockMvc.perform(
                        get(PATH + "/10")
                                .with(user(LIBRARIAN_EMAIL)
                                        .roles("LIBRARIAN"))
                )
                .andExpect(status().isOk())
                .andExpect(content().string(
                        containsString("suggestion-status--rejected")
                ))
                .andExpect(content().string(
                        containsString(
                                "The library already has this title."
                        )
                ))
                .andExpect(content().string(
                        not(containsString(
                                "Approval records an acquisition decision."
                        ))
                ));
    }

    @Test
    void reviewedSuggestionWithoutNotesShowsFallback()
            throws Exception {

        when(purchaseSuggestionService.findReviewDetails(10L))
                .thenReturn(
                        reviewedSuggestion(
                                10L,
                                PurchaseSuggestionStatus.REJECTED,
                                null
                        )
                );

        mockMvc.perform(
                        get(PATH + "/10")
                                .with(user(LIBRARIAN_EMAIL)
                                        .roles("LIBRARIAN"))
                )
                .andExpect(status().isOk())
                .andExpect(content().string(
                        containsString(
                                "No review notes were provided."
                        )
                ));
    }

    @Test
    void missingSuggestionReturnsNotFound()
            throws Exception {

        when(purchaseSuggestionService.findReviewDetails(999L))
                .thenThrow(
                        new PurchaseSuggestionNotFoundException(999L)
                );

        mockMvc.perform(
                        get(PATH + "/999")
                                .with(user(LIBRARIAN_EMAIL)
                                        .roles("LIBRARIAN"))
                )
                .andExpect(status().isNotFound());
    }

    @Test
    void nonPositiveSuggestionIdentifierReturnsBadRequest()
            throws Exception {

        when(purchaseSuggestionService.findReviewDetails(0L))
                .thenThrow(
                        new InvalidPurchaseSuggestionException(
                                "Purchase suggestion ID must be positive."
                        )
                );

        mockMvc.perform(
                        get(PATH + "/0")
                                .with(user(LIBRARIAN_EMAIL)
                                        .roles("LIBRARIAN"))
                )
                .andExpect(status().isBadRequest());
    }

    @Test
    void malformedSuggestionIdentifierReturnsBadRequest()
            throws Exception {

        mockMvc.perform(
                        get(PATH + "/invalid")
                                .with(user(LIBRARIAN_EMAIL)
                                        .roles("LIBRARIAN"))
                )
                .andExpect(status().isBadRequest());

        verifyNoInteractions(purchaseSuggestionService);
    }

    @Test
    void anonymousVisitorCannotOpenQueue()
            throws Exception {

        mockMvc.perform(get(PATH))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));

        verifyNoInteractions(purchaseSuggestionService);
    }

    @Test
    void anonymousVisitorCannotOpenDetails()
            throws Exception {

        mockMvc.perform(get(PATH + "/10"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));

        verifyNoInteractions(purchaseSuggestionService);
    }

    @Test
    void memberCannotOpenQueue()
            throws Exception {

        mockMvc.perform(
                        get(PATH)
                                .with(user("member@library.test")
                                        .roles("MEMBER"))
                )
                .andExpect(status().isForbidden());

        verifyNoInteractions(purchaseSuggestionService);
    }

    @Test
    void memberCannotOpenDetails()
            throws Exception {

        mockMvc.perform(
                        get(PATH + "/10")
                                .with(user("member@library.test")
                                        .roles("MEMBER"))
                )
                .andExpect(status().isForbidden());

        verifyNoInteractions(purchaseSuggestionService);
    }

    @Test
    void serviceAccessDenialReturnsForbidden()
            throws Exception {

        when(purchaseSuggestionService.findReviewDetails(10L))
                .thenThrow(
                        new AccessDeniedException("Access denied.")
                );

        mockMvc.perform(
                        get(PATH + "/10")
                                .with(user(LIBRARIAN_EMAIL)
                                        .roles("LIBRARIAN"))
                )
                .andExpect(status().isForbidden());
    }

    @Test
    void detailsEscapeUserProvidedHtml()
            throws Exception {

        PurchaseSuggestionReviewDetails suggestion =
                new PurchaseSuggestionReviewDetails(
                        10L,
                        100L,
                        "member@library.test",
                        "<script>alert(1)</script>",
                        "<img src=x onerror=alert(1)>",
                        PurchaseSuggestionStatus.REJECTED,
                        OffsetDateTime.parse(
                                "2026-12-18T10:00:00Z"
                        ),
                        200L,
                        "reviewer@library.test",
                        OffsetDateTime.parse(
                                "2026-12-19T10:00:00Z"
                        ),
                        "<script>alert(2)</script>"
                );

        when(purchaseSuggestionService.findReviewDetails(10L))
                .thenReturn(suggestion);

        mockMvc.perform(
                        get(PATH + "/10")
                                .with(user(LIBRARIAN_EMAIL)
                                        .roles("LIBRARIAN"))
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
    void queueUsesActiveAcquisitionNavigation()
            throws Exception {

        String html = mockMvc.perform(
                        get(PATH)
                                .with(user(LIBRARIAN_EMAIL)
                                        .roles("LIBRARIAN"))
                )
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        assertActiveNavigation(html);
    }

    @Test
    void detailsUseActiveAcquisitionNavigation()
            throws Exception {

        when(purchaseSuggestionService.findReviewDetails(10L))
                .thenReturn(
                        pendingSuggestion(10L, "Clean Code")
                );

        String html = mockMvc.perform(
                        get(PATH + "/10")
                                .with(user(LIBRARIAN_EMAIL)
                                        .roles("LIBRARIAN"))
                )
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        assertActiveNavigation(html);
    }

    private void assertActiveNavigation(String html) {
        assertEquals(
                2L,
                Pattern.compile(
                                "<a\\b(?=[^>]*href=\"/staff/acquisitions\")"
                                        + "(?=[^>]*aria-current=\"page\")[^>]*>"
                        )
                        .matcher(html)
                        .results()
                        .count()
        );

        assertFalse(
                Pattern.compile(
                                "<a\\b(?=[^>]*href=\"/catalog\")"
                                        + "(?=[^>]*aria-current=\"page\")[^>]*>"
                        )
                        .matcher(html)
                        .find()
        );
    }

    private PurchaseSuggestionReviewDetails pendingSuggestion(
            Long id,
            String title
    ) {
        return new PurchaseSuggestionReviewDetails(
                id,
                100L,
                "member@library.test",
                title,
                "Please add this book to the library.",
                PurchaseSuggestionStatus.PENDING,
                OffsetDateTime.parse("2026-12-18T10:00:00Z"),
                null,
                null,
                null,
                null
        );
    }

    private PurchaseSuggestionReviewDetails reviewedSuggestion(
            Long id,
            PurchaseSuggestionStatus status,
            String notes
    ) {
        return new PurchaseSuggestionReviewDetails(
                id,
                100L,
                "member@library.test",
                "Clean Code",
                "Please add this book to the library.",
                status,
                OffsetDateTime.parse("2026-12-18T10:00:00Z"),
                200L,
                "reviewer@library.test",
                OffsetDateTime.parse("2026-12-19T10:00:00Z"),
                notes
        );
    }
}