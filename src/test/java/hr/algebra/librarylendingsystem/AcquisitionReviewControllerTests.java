package hr.algebra.librarylendingsystem;

import hr.algebra.librarylendingsystem.domain.AiProcessingStatus;
import hr.algebra.librarylendingsystem.domain.PurchaseSuggestionStatus;
import hr.algebra.librarylendingsystem.security.WebSecurityConfig;
import hr.algebra.librarylendingsystem.service.AcquisitionCategoryQueryService;
import hr.algebra.librarylendingsystem.service.PurchaseSuggestionService;
import hr.algebra.librarylendingsystem.service.ai.PurchaseSuggestionAnalysisHistoryService;
import hr.algebra.librarylendingsystem.service.ai.PurchaseSuggestionAnalysisService;
import hr.algebra.librarylendingsystem.service.dto.AcquisitionCategoryOption;
import hr.algebra.librarylendingsystem.service.dto.PurchaseSuggestionAnalysisHistoryItem;
import hr.algebra.librarylendingsystem.service.dto.PurchaseSuggestionAnalysisHistoryItem.CategoryRecommendation;
import hr.algebra.librarylendingsystem.service.dto.PurchaseSuggestionAnalysisHistoryItem.DuplicateRecommendation;
import hr.algebra.librarylendingsystem.service.dto.PurchaseSuggestionReviewCommand;
import hr.algebra.librarylendingsystem.service.dto.PurchaseSuggestionReviewDetails;
import hr.algebra.librarylendingsystem.service.dto.PurchaseSuggestionReviewDetails.ConfirmationDetails;
import hr.algebra.librarylendingsystem.service.dto.PurchaseSuggestionReviewDetails.ConfirmedCategory;
import hr.algebra.librarylendingsystem.service.dto.PurchaseSuggestionReviewDetails.ConfirmedDuplicate;
import hr.algebra.librarylendingsystem.service.exception.InvalidPurchaseSuggestionException;
import hr.algebra.librarylendingsystem.service.exception.PurchaseSuggestionNotFoundException;
import hr.algebra.librarylendingsystem.service.exception.PurchaseSuggestionReviewConflictException;
import hr.algebra.librarylendingsystem.web.AcquisitionController;
import hr.algebra.librarylendingsystem.web.form.PurchaseSuggestionReviewForm;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.test.context.support.WithAnonymousUser;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.OffsetDateTime;
import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.sameInstance;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(AcquisitionController.class)
@Import(WebSecurityConfig.class)
@WithMockUser(
        username = "librarian@library.test",
        roles = "LIBRARIAN"
)
class AcquisitionReviewControllerTests {

    private static final Long SUGGESTION_ID = 10L;

    private static final String DETAILS_PATH =
            "/staff/acquisitions/10";

    private static final String REVIEW_PATH =
            "/staff/acquisitions/10/review";

    private static final String DETAILS_VIEW =
            "staff/acquisitions/details";

    private static final String SUCCESS_MESSAGE =
            "Purchase suggestion reviewed successfully.";

    private static final OffsetDateTime CREATED_AT =
            OffsetDateTime.parse("2026-12-19T10:00:00Z");

    private static final List<AcquisitionCategoryOption> CATEGORIES =
            List.of(
                    new AcquisitionCategoryOption(
                            "SCIENCE", "Science"
                    ),
                    new AcquisitionCategoryOption(
                            "TECHNOLOGY", "Technology & Computing"
                    )
            );

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PurchaseSuggestionService purchaseSuggestionService;

    @MockitoBean
    private PurchaseSuggestionAnalysisService analysisService;

    @MockitoBean
    private PurchaseSuggestionAnalysisHistoryService historyService;

    @MockitoBean
    private AcquisitionCategoryQueryService categoryQueryService;

    @BeforeEach
    void setUp() {
        when(purchaseSuggestionService.findReviewDetails(SUGGESTION_ID))
                .thenReturn(pendingSuggestion());

        when(historyService.findHistory(SUGGESTION_ID))
                .thenReturn(List.of());

        when(categoryQueryService.findAll())
                .thenReturn(CATEGORIES);
    }

    @Test
    void pendingSuggestionWithoutAnalysisShowsManualReviewForm()
            throws Exception {

        MvcResult result = mockMvc.perform(get(DETAILS_PATH))
                .andExpect(status().isOk())
                .andExpect(view().name(DETAILS_VIEW))
                .andExpect(model().attribute(
                        "reviewCategoryOptions", CATEGORIES))
                .andExpect(content().string(
                        containsString("Manual review selected.")))
                .andExpect(content().string(
                        containsString("Submit Final Review")))
                .andExpect(content().string(containsString(
                        "action=\"/staff/acquisitions/10/review\"")))
                .andReturn();

        PurchaseSuggestionReviewForm form = reviewForm(result);

        assertNull(form.getReviewedAiResultId());
        assertNull(form.getDecision());
        assertTrue(form.getConfirmedCategoryCodes().isEmpty());
        assertTrue(form.getConfirmedDuplicateTitleIds().isEmpty());

        verify(purchaseSuggestionService, never())
                .review(anyLong(), any());

        verifyNoInteractions(analysisService);
    }

    @Test
    void latestCompletedAnalysisIsSelectedWithoutConfirmingRecommendations()
            throws Exception {

        PurchaseSuggestionAnalysisHistoryItem latest =
                completedAttempt(102L, "TECHNOLOGY", 42L);

        PurchaseSuggestionAnalysisHistoryItem older =
                completedAttempt(101L, "SCIENCE", 43L);

        when(historyService.findHistory(SUGGESTION_ID))
                .thenReturn(List.of(latest, older));

        MvcResult result = mockMvc.perform(get(DETAILS_PATH))
                .andExpect(status().isOk())
                .andExpect(model().attribute(
                        "selectedReviewAnalysis", sameInstance(latest)))
                .andExpect(model().attribute(
                        "recommendedCategoryCodes", List.of("TECHNOLOGY")))
                .andExpect(content().string(
                        containsString("AI recommended")))
                .andExpect(content().string(
                        containsString("Confirm as a duplicate")))
                .andReturn();

        PurchaseSuggestionReviewForm form = reviewForm(result);

        assertEquals(102L, form.getReviewedAiResultId());
        assertTrue(form.getConfirmedCategoryCodes().isEmpty());
        assertTrue(form.getConfirmedDuplicateTitleIds().isEmpty());
        assertNull(form.getDecision());

        assertFalse(
                result.getResponse()
                        .getContentAsString()
                        .contains("checked=\"checked\"")
        );

        verifyNoInteractions(analysisService);
    }

    @Test
    void failedLatestAttemptDoesNotPreventSelectingEarlierCompletedAnalysis()
            throws Exception {

        PurchaseSuggestionAnalysisHistoryItem failed =
                incompleteAttempt(103L, AiProcessingStatus.FAILED);

        PurchaseSuggestionAnalysisHistoryItem completed =
                completedAttempt(101L, "TECHNOLOGY", 42L);

        when(historyService.findHistory(SUGGESTION_ID))
                .thenReturn(List.of(failed, completed));

        MvcResult result = mockMvc.perform(get(DETAILS_PATH))
                .andExpect(status().isOk())
                .andExpect(model().attribute(
                        "latestAnalysis", sameInstance(failed)))
                .andExpect(model().attribute(
                        "selectedReviewAnalysis", sameInstance(completed)))
                .andExpect(model().attribute(
                        "completedAnalyses", List.of(completed)))
                .andReturn();

        assertEquals(101L, reviewForm(result).getReviewedAiResultId());
    }

    @Test
    void librarianCanSelectEarlierCompletedAnalysis()
            throws Exception {

        PurchaseSuggestionAnalysisHistoryItem latest =
                completedAttempt(102L, "TECHNOLOGY", 42L);

        PurchaseSuggestionAnalysisHistoryItem older =
                completedAttempt(101L, "SCIENCE", 43L);

        when(historyService.findHistory(SUGGESTION_ID))
                .thenReturn(List.of(latest, older));

        MvcResult result = mockMvc.perform(
                        get(DETAILS_PATH).param("analysisId", "101"))
                .andExpect(status().isOk())
                .andExpect(model().attribute(
                        "selectedReviewAnalysis", sameInstance(older)))
                .andExpect(model().attribute(
                        "recommendedCategoryCodes", List.of("SCIENCE")))
                .andReturn();

        assertEquals(101L, reviewForm(result).getReviewedAiResultId());

        String html = result.getResponse().getContentAsString();

        int formStart = html.indexOf("action=\"" + REVIEW_PATH + "\"");

        assertTrue(formStart >= 0);

        String reviewHtml = html.substring(formStart);

        assertTrue(reviewHtml.contains("value=\"43\""));
        assertFalse(reviewHtml.contains("value=\"42\""));

        verifyNoInteractions(analysisService);
    }

    @Test
    void librarianCanExplicitlyChooseManualReview()
            throws Exception {

        when(historyService.findHistory(SUGGESTION_ID))
                .thenReturn(List.of(
                        completedAttempt(101L, "TECHNOLOGY", 42L)
                ));

        MvcResult result = mockMvc.perform(
                        get(DETAILS_PATH).param("analysisId", "0"))
                .andExpect(status().isOk())
                .andExpect(content().string(
                        containsString("Manual review selected.")))
                .andExpect(model().attribute(
                        "recommendedCategoryCodes", List.of()))
                .andReturn();

        assertNull(reviewForm(result).getReviewedAiResultId());

        verifyNoInteractions(analysisService);
    }

    @Test
    void unavailableAnalysisSelectionReturnsBadRequest()
            throws Exception {

        mockMvc.perform(
                        get(DETAILS_PATH).param("analysisId", "999"))
                .andExpect(status().isBadRequest());

        verify(purchaseSuggestionService, never())
                .review(anyLong(), any());
    }

    @Test
    void pendingAnalysisCannotBeSelectedAsReviewBasis()
            throws Exception {

        when(historyService.findHistory(SUGGESTION_ID))
                .thenReturn(List.of(
                        incompleteAttempt(101L, AiProcessingStatus.PENDING)
                ));

        mockMvc.perform(
                        get(DETAILS_PATH).param("analysisId", "101"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void malformedAnalysisSelectionReturnsBadRequest()
            throws Exception {

        mockMvc.perform(
                        get(DETAILS_PATH).param("analysisId", "invalid"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void unavailableHistoryStillAllowsManualReview()
            throws Exception {

        when(historyService.findHistory(SUGGESTION_ID))
                .thenThrow(new IllegalStateException("Invalid stored data."));

        MvcResult result = mockMvc.perform(get(DETAILS_PATH))
                .andExpect(status().isOk())
                .andExpect(content().string(
                        containsString("Analysis history unavailable")))
                .andExpect(content().string(
                        containsString("Submit Final Review")))
                .andReturn();

        assertNull(reviewForm(result).getReviewedAiResultId());
        assertTrue(reviewForm(result).getConfirmedCategoryCodes().isEmpty());
    }

    @Test
    void successfulAiAssistedReviewMapsCommandAndRedirects()
            throws Exception {

        PurchaseSuggestionReviewCommand expected =
                new PurchaseSuggestionReviewCommand(
                        PurchaseSuggestionStatus.APPROVED,
                        "Additional copies would be useful.",
                        101L,
                        List.of("TECHNOLOGY", "SCIENCE"),
                        List.of(42L)
                );

        mockMvc.perform(post(REVIEW_PATH)
                        .with(csrf())
                        .param("decision", "APPROVED")
                        .param("reviewNotes",
                                "  Additional copies would be useful.  ")
                        .param("reviewedAiResultId", "101")
                        .param("confirmedCategoryCodes",
                                "TECHNOLOGY", "SCIENCE")
                        .param("confirmedDuplicateTitleIds", "42"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl(DETAILS_PATH))
                .andExpect(flash().attribute(
                        "successMessage", SUCCESS_MESSAGE));

        verify(purchaseSuggestionService).review(
                SUGGESTION_ID, expected
        );

        verifyNoInteractions(
                analysisService,
                historyService,
                categoryQueryService
        );
    }

    @Test
    void manualReviewWithoutSelectionsMapsExplicitEmptyCollections()
            throws Exception {

        PurchaseSuggestionReviewCommand expected =
                new PurchaseSuggestionReviewCommand(
                        PurchaseSuggestionStatus.REJECTED,
                        null,
                        null,
                        List.of(),
                        List.of()
                );

        mockMvc.perform(post(REVIEW_PATH)
                        .with(csrf())
                        .param("decision", "REJECTED")
                        .param("reviewedAiResultId", ""))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl(DETAILS_PATH));

        verify(purchaseSuggestionService).review(
                SUGGESTION_ID, expected
        );
    }

    @Test
    void checkboxMarkersRepresentExplicitEmptySelections()
            throws Exception {

        mockMvc.perform(post(REVIEW_PATH)
                        .with(csrf())
                        .param("decision", "APPROVED")
                        .param("reviewedAiResultId", "101")
                        .param("_confirmedCategoryCodes", "on")
                        .param("_confirmedDuplicateTitleIds", "on"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl(DETAILS_PATH));

        verify(purchaseSuggestionService).review(
                SUGGESTION_ID,
                new PurchaseSuggestionReviewCommand(
                        PurchaseSuggestionStatus.APPROVED,
                        null,
                        101L,
                        List.of(),
                        List.of()
                )
        );
    }

    @Test
    void manualReviewCanSelectIndependentCategories()
            throws Exception {

        mockMvc.perform(post(REVIEW_PATH)
                        .with(csrf())
                        .param("decision", "APPROVED")
                        .param("reviewedAiResultId", "")
                        .param("confirmedCategoryCodes", "SCIENCE"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl(DETAILS_PATH));

        verify(purchaseSuggestionService).review(
                SUGGESTION_ID,
                new PurchaseSuggestionReviewCommand(
                        PurchaseSuggestionStatus.APPROVED,
                        null,
                        null,
                        List.of("SCIENCE"),
                        List.of()
                )
        );
    }

    @Test
    void missingDecisionRedisplaysFormWithValidationError()
            throws Exception {

        mockMvc.perform(post(REVIEW_PATH)
                        .with(csrf())
                        .param("reviewNotes", "Review draft."))
                .andExpect(status().isOk())
                .andExpect(view().name(DETAILS_VIEW))
                .andExpect(model().attributeHasFieldErrors(
                        "reviewForm", "decision"))
                .andExpect(content().string(
                        containsString("Select a final acquisition decision.")))
                .andExpect(content().string(
                        containsString("Review draft.")));

        verify(purchaseSuggestionService, never())
                .review(anyLong(), any());
    }

    @Test
    void pendingDecisionIsRejectedAtWebBoundary()
            throws Exception {

        mockMvc.perform(post(REVIEW_PATH)
                        .with(csrf())
                        .param("decision", "PENDING"))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors(
                        "reviewForm", "decision"))
                .andExpect(content().string(
                        containsString("Select APPROVED or REJECTED.")));

        verify(purchaseSuggestionService, never())
                .review(anyLong(), any());
    }

    @Test
    void oversizedReviewNotesRedisplayValidationError()
            throws Exception {

        mockMvc.perform(post(REVIEW_PATH)
                        .with(csrf())
                        .param("decision", "APPROVED")
                        .param("reviewNotes", "A".repeat(2001)))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors(
                        "reviewForm", "reviewNotes"))
                .andExpect(content().string(containsString(
                        "Review notes must not exceed 2000 characters.")));

        verify(purchaseSuggestionService, never())
                .review(anyLong(), any());
    }

    @Test
    void malformedDuplicateIdentifierProducesBindingError()
            throws Exception {

        mockMvc.perform(post(REVIEW_PATH)
                        .with(csrf())
                        .param("decision", "APPROVED")
                        .param("confirmedDuplicateTitleIds", "invalid"))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors(
                        "reviewForm", "confirmedDuplicateTitleIds"));

        verify(purchaseSuggestionService, never())
                .review(anyLong(), any());
    }

    @Test
    void invalidConfirmationPreservesReviewSelectionsAndNotes()
            throws Exception {

        PurchaseSuggestionAnalysisHistoryItem completed =
                completedAttempt(101L, "TECHNOLOGY", 42L);

        when(historyService.findHistory(SUGGESTION_ID))
                .thenReturn(List.of(completed));

        when(purchaseSuggestionService.review(
                eq(SUGGESTION_ID), any()))
                .thenThrow(new InvalidPurchaseSuggestionException(
                        "A confirmed category is no longer available."
                ));

        MvcResult result = mockMvc.perform(post(REVIEW_PATH)
                        .with(csrf())
                        .param("decision", "APPROVED")
                        .param("reviewNotes", "Keep these notes.")
                        .param("reviewedAiResultId", "101")
                        .param("confirmedCategoryCodes", "TECHNOLOGY")
                        .param("confirmedDuplicateTitleIds", "42"))
                .andExpect(status().isOk())
                .andExpect(view().name(DETAILS_VIEW))
                .andExpect(model().attributeHasErrors("reviewForm"))
                .andExpect(model().attribute(
                        "selectedReviewAnalysis", sameInstance(completed)))
                .andExpect(content().string(containsString(
                        "A confirmed category is no longer available.")))
                .andExpect(content().string(
                        containsString("Keep these notes.")))
                .andExpect(content().string(
                        containsString("checked=\"checked\"")))
                .andReturn();

        PurchaseSuggestionReviewForm form = reviewForm(result);

        assertEquals(PurchaseSuggestionStatus.APPROVED, form.getDecision());
        assertEquals(101L, form.getReviewedAiResultId());
        assertEquals(List.of("TECHNOLOGY"), form.getConfirmedCategoryCodes());
        assertEquals(List.of(42L), form.getConfirmedDuplicateTitleIds());
        assertEquals("Keep these notes.", form.getReviewNotes());
    }

    @Test
    void competingReviewRedirectsWithConflictMessage()
            throws Exception {

        PurchaseSuggestionReviewConflictException conflict =
                new PurchaseSuggestionReviewConflictException();

        when(purchaseSuggestionService.review(
                eq(SUGGESTION_ID), any()))
                .thenThrow(conflict);

        mockMvc.perform(post(REVIEW_PATH)
                        .with(csrf())
                        .param("decision", "APPROVED"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl(DETAILS_PATH))
                .andExpect(flash().attribute(
                        "errorMessage", conflict.getMessage()));
    }

    @Test
    void missingSuggestionReturnsNotFound()
            throws Exception {

        when(purchaseSuggestionService.review(eq(999L), any()))
                .thenThrow(new PurchaseSuggestionNotFoundException(999L));

        mockMvc.perform(post("/staff/acquisitions/999/review")
                        .with(csrf())
                        .param("decision", "APPROVED"))
                .andExpect(status().isNotFound());
    }

    @Test
    void nonPositiveSuggestionIdentifierReturnsBadRequest()
            throws Exception {

        mockMvc.perform(post("/staff/acquisitions/0/review")
                        .with(csrf())
                        .param("decision", "APPROVED"))
                .andExpect(status().isBadRequest());

        verify(purchaseSuggestionService, never())
                .review(anyLong(), any());
    }

    @Test
    void malformedSuggestionIdentifierReturnsBadRequest()
            throws Exception {

        mockMvc.perform(post("/staff/acquisitions/invalid/review")
                        .with(csrf())
                        .param("decision", "APPROVED"))
                .andExpect(status().isBadRequest());

        verify(purchaseSuggestionService, never())
                .review(anyLong(), any());
    }

    @Test
    void reviewWithoutCsrfIsForbidden()
            throws Exception {

        mockMvc.perform(post(REVIEW_PATH)
                        .param("decision", "APPROVED"))
                .andExpect(status().isForbidden());

        verifyNoInteractions(purchaseSuggestionService);
    }

    @Test
    void reviewWithInvalidCsrfIsForbidden()
            throws Exception {

        mockMvc.perform(post(REVIEW_PATH)
                        .with(csrf().useInvalidToken())
                        .param("decision", "APPROVED"))
                .andExpect(status().isForbidden());

        verifyNoInteractions(purchaseSuggestionService);
    }

    @Test
    @WithMockUser(username = "member@library.test", roles = "MEMBER")
    void memberCannotSubmitFinalReview()
            throws Exception {

        mockMvc.perform(post(REVIEW_PATH)
                        .with(csrf())
                        .param("decision", "APPROVED"))
                .andExpect(status().isForbidden());

        verifyNoInteractions(purchaseSuggestionService);
    }

    @Test
    @WithAnonymousUser
    void anonymousVisitorCannotSubmitFinalReview()
            throws Exception {

        mockMvc.perform(post(REVIEW_PATH)
                        .with(csrf())
                        .param("decision", "APPROVED"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));

        verifyNoInteractions(purchaseSuggestionService);
    }

    @Test
    @WithMockUser(username = "admin@library.test", roles = "ADMIN")
    void administratorCanSubmitFinalReview()
            throws Exception {

        mockMvc.perform(post(REVIEW_PATH)
                        .with(csrf())
                        .param("decision", "REJECTED"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl(DETAILS_PATH))
                .andExpect(flash().attribute(
                        "successMessage", SUCCESS_MESSAGE));

        verify(purchaseSuggestionService).review(
                SUGGESTION_ID,
                new PurchaseSuggestionReviewCommand(
                        PurchaseSuggestionStatus.REJECTED,
                        null
                )
        );
    }

    @Test
    void persistedRoleAccessDenialReturnsForbidden()
            throws Exception {

        when(purchaseSuggestionService.review(
                eq(SUGGESTION_ID), any()))
                .thenThrow(new AccessDeniedException(
                        "The authenticated staff account is unavailable."
                ));

        mockMvc.perform(post(REVIEW_PATH)
                        .with(csrf())
                        .param("decision", "APPROVED"))
                .andExpect(status().isForbidden());
    }

    @Test
    void unexpectedReviewerFieldsCannotOverrideReviewCommand()
            throws Exception {

        mockMvc.perform(post(REVIEW_PATH)
                        .with(csrf())
                        .param("decision", "APPROVED")
                        .param("reviewedById", "999")
                        .param("memberId", "888")
                        .param("status", "REJECTED"))
                .andExpect(status().is3xxRedirection());

        verify(purchaseSuggestionService).review(
                SUGGESTION_ID,
                new PurchaseSuggestionReviewCommand(
                        PurchaseSuggestionStatus.APPROVED,
                        null
                )
        );
    }

    @Test
    void reviewedSuggestionDisplaysPersistedHumanConfirmation()
            throws Exception {

        ConfirmationDetails confirmation =
                new ConfirmationDetails(
                        101L,
                        List.of(new ConfirmedCategory(
                                "TECHNOLOGY", "Technology & Computing"
                        )),
                        List.of(new ConfirmedDuplicate(
                                42L, "Historical Catalog Title"
                        ))
                );

        when(purchaseSuggestionService.findReviewDetails(SUGGESTION_ID))
                .thenReturn(reviewedSuggestion(
                        PurchaseSuggestionStatus.APPROVED,
                        confirmation
                ));

        mockMvc.perform(get(DETAILS_PATH))
                .andExpect(status().isOk())
                .andExpect(content().string(
                        containsString("Human Confirmation")))
                .andExpect(content().string(
                        containsString("AI-assisted human review")))
                .andExpect(content().string(
                        containsString("Analysis #101")))
                .andExpect(content().string(
                        containsString("Technology &amp; Computing")))
                .andExpect(content().string(
                        containsString("Historical Catalog Title")))
                .andExpect(content().string(
                        containsString("href=\"/catalog/42\"")))
                .andExpect(content().string(not(containsString(
                        "action=\"/staff/acquisitions/10/review\""))))
                .andExpect(content().string(not(containsString(
                        "Submit Final Review"))));

        verifyNoInteractions(
                analysisService,
                categoryQueryService
        );
    }

    @Test
    void explicitEmptyManualConfirmationDisplaysRecordedEmptySelections()
            throws Exception {

        when(purchaseSuggestionService.findReviewDetails(SUGGESTION_ID))
                .thenReturn(reviewedSuggestion(
                        PurchaseSuggestionStatus.REJECTED,
                        new ConfirmationDetails(
                                null, List.of(), List.of()
                        )
                ));

        mockMvc.perform(get(DETAILS_PATH))
                .andExpect(status().isOk())
                .andExpect(content().string(
                        containsString("Independent manual review")))
                .andExpect(content().string(
                        containsString("No categories were confirmed.")))
                .andExpect(content().string(
                        containsString("No duplicate titles were confirmed.")))
                .andExpect(content().string(not(containsString(
                        "No explicit confirmation was recorded"))));
    }

    @Test
    void legacyReviewDisplaysMissingConfirmationNotice()
            throws Exception {

        when(purchaseSuggestionService.findReviewDetails(SUGGESTION_ID))
                .thenReturn(reviewedSuggestion(
                        PurchaseSuggestionStatus.APPROVED,
                        null
                ));

        mockMvc.perform(get(DETAILS_PATH))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(
                        "No explicit confirmation was recorded")))
                .andExpect(content().string(not(containsString(
                        "Submit Final Review"))));

        verifyNoInteractions(categoryQueryService);
    }

    @Test
    void recordedConfirmationEscapesUntrustedSnapshotNames()
            throws Exception {

        ConfirmationDetails confirmation =
                new ConfirmationDetails(
                        101L,
                        List.of(new ConfirmedCategory(
                                "TECHNOLOGY",
                                "<script>alert(1)</script>"
                        )),
                        List.of(new ConfirmedDuplicate(
                                42L,
                                "<img src=x onerror=alert(1)>"
                        ))
                );

        when(purchaseSuggestionService.findReviewDetails(SUGGESTION_ID))
                .thenReturn(reviewedSuggestion(
                        PurchaseSuggestionStatus.APPROVED,
                        confirmation
                ));

        mockMvc.perform(get(DETAILS_PATH))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(
                        "&lt;script&gt;alert(1)&lt;/script&gt;")))
                .andExpect(content().string(not(containsString(
                        "<img src=x onerror=alert(1)>"))));
    }

    private PurchaseSuggestionReviewForm reviewForm(MvcResult result) {
        assertNotNull(result.getModelAndView());

        Object form = result.getModelAndView()
                .getModel()
                .get("reviewForm");

        return assertInstanceOf(
                PurchaseSuggestionReviewForm.class,
                form
        );
    }

    private PurchaseSuggestionReviewDetails pendingSuggestion() {
        return new PurchaseSuggestionReviewDetails(
                SUGGESTION_ID,
                100L,
                "member@library.test",
                "Clean Code",
                "A book about software development.",
                PurchaseSuggestionStatus.PENDING,
                CREATED_AT,
                null,
                null,
                null,
                null
        );
    }

    private PurchaseSuggestionReviewDetails reviewedSuggestion(
            PurchaseSuggestionStatus status,
            ConfirmationDetails confirmation
    ) {
        return new PurchaseSuggestionReviewDetails(
                SUGGESTION_ID,
                100L,
                "member@library.test",
                "Clean Code",
                "A book about software development.",
                status,
                CREATED_AT.minusDays(1),
                200L,
                "librarian@library.test",
                CREATED_AT,
                "Catalog reviewed.",
                confirmation
        );
    }

    private PurchaseSuggestionAnalysisHistoryItem completedAttempt(
            Long id,
            String categoryCode,
            Long titleId
    ) {
        return new PurchaseSuggestionAnalysisHistoryItem(
                id,
                SUGGESTION_ID,
                AiProcessingStatus.COMPLETED,
                CREATED_AT,
                List.of(new CategoryRecommendation(
                        categoryCode,
                        categoryCode,
                        0.90
                )),
                List.of(new DuplicateRecommendation(
                        titleId,
                        "Matching Title " + titleId,
                        0.95,
                        "Potential title match."
                ))
        );
    }

    private PurchaseSuggestionAnalysisHistoryItem incompleteAttempt(
            Long id,
            AiProcessingStatus status
    ) {
        return new PurchaseSuggestionAnalysisHistoryItem(
                id,
                SUGGESTION_ID,
                status,
                CREATED_AT,
                List.of(),
                List.of()
        );
    }
}