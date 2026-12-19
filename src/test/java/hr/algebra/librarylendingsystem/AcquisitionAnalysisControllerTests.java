package hr.algebra.librarylendingsystem;

import hr.algebra.librarylendingsystem.domain.AiProcessingStatus;
import hr.algebra.librarylendingsystem.domain.PurchaseSuggestionStatus;
import hr.algebra.librarylendingsystem.security.WebSecurityConfig;
import hr.algebra.librarylendingsystem.service.PurchaseSuggestionService;
import hr.algebra.librarylendingsystem.service.ai.PurchaseSuggestionAnalysisHistoryService;
import hr.algebra.librarylendingsystem.service.ai.PurchaseSuggestionAnalysisService;
import hr.algebra.librarylendingsystem.service.dto.PurchaseSuggestionAnalysisHistoryItem;
import hr.algebra.librarylendingsystem.service.dto.PurchaseSuggestionAnalysisHistoryItem.CategoryRecommendation;
import hr.algebra.librarylendingsystem.service.dto.PurchaseSuggestionAnalysisHistoryItem.DuplicateRecommendation;
import hr.algebra.librarylendingsystem.service.dto.PurchaseSuggestionAnalysisResult;
import hr.algebra.librarylendingsystem.service.dto.PurchaseSuggestionReviewDetails;
import hr.algebra.librarylendingsystem.service.exception.InvalidPurchaseSuggestionException;
import hr.algebra.librarylendingsystem.service.exception.PurchaseSuggestionAnalysisConflictException;
import hr.algebra.librarylendingsystem.service.exception.PurchaseSuggestionNotFoundException;
import hr.algebra.librarylendingsystem.web.AcquisitionController;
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

import java.time.OffsetDateTime;
import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.sameInstance;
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
class AcquisitionAnalysisControllerTests {

    private static final Long SUGGESTION_ID = 10L;

    private static final String DETAILS_PATH =
            "/staff/acquisitions/10";

    private static final String ANALYZE_PATH =
            "/staff/acquisitions/10/analyze";

    private static final String SUCCESS_MESSAGE =
            "AI analysis completed successfully.";

    private static final String FAILURE_MESSAGE =
            "AI analysis failed. You may retry or continue with a manual review.";

    private static final OffsetDateTime CREATED_AT =
            OffsetDateTime.parse("2026-12-19T10:00:00Z");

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
        when(purchaseSuggestionService.findReviewDetails(SUGGESTION_ID))
                .thenReturn(
                        suggestion(PurchaseSuggestionStatus.PENDING)
                );

        when(historyService.findHistory(SUGGESTION_ID))
                .thenReturn(List.of());
    }

    @Test
    void unanalyzedSuggestionShowsRunAnalysisAction()
            throws Exception {

        mockMvc.perform(get(DETAILS_PATH))
                .andExpect(status().isOk())
                .andExpect(view().name("staff/acquisitions/details"))
                .andExpect(model().attribute(
                        "analysisHistory",
                        List.of()
                ))
                .andExpect(content().string(
                        containsString("AI Analysis")
                ))
                .andExpect(content().string(
                        containsString("Not Analyzed")
                ))
                .andExpect(content().string(
                        containsString("Run AI Analysis")
                ))
                .andExpect(content().string(
                        containsString(
                                "action=\"/staff/acquisitions/10/analyze\""
                        )
                ))
                .andExpect(content().string(
                        containsString("name=\"_csrf\"")
                ));

        verify(historyService).findHistory(SUGGESTION_ID);

        verifyNoInteractions(analysisService);
    }

    @Test
    void completedAnalysisDisplaysPersistedRecommendations()
            throws Exception {

        PurchaseSuggestionAnalysisHistoryItem completed =
                completedAttempt(101L);

        List<PurchaseSuggestionAnalysisHistoryItem> history =
                List.of(completed);

        when(historyService.findHistory(SUGGESTION_ID))
                .thenReturn(history);

        mockMvc.perform(get(DETAILS_PATH))
                .andExpect(status().isOk())
                .andExpect(model().attribute(
                        "analysisHistory",
                        sameInstance(history)
                ))
                .andExpect(model().attribute(
                        "latestAnalysis",
                        sameInstance(completed)
                ))
                .andExpect(content().string(
                        containsString("analysis-status--completed")
                ))
                .andExpect(content().string(
                        containsString("Suggested Categories")
                ))
                .andExpect(content().string(
                        containsString("Technology")
                ))
                .andExpect(content().string(
                        containsString("TECHNOLOGY")
                ))
                .andExpect(content().string(
                        containsString("Confidence")
                ))
                .andExpect(content().string(
                        containsString("Potential Duplicate Titles")
                ))
                .andExpect(content().string(
                        containsString("Similarity")
                ))
                .andExpect(content().string(
                        containsString("Matching title and subject.")
                ))
                .andExpect(content().string(
                        containsString("href=\"/catalog/42\"")
                ))
                .andExpect(content().string(
                        containsString("Run Analysis Again")
                ));

        verifyNoInteractions(analysisService);
    }

    @Test
    void failedLatestAttemptPreservesPreviousCompletedResults()
            throws Exception {

        PurchaseSuggestionAnalysisHistoryItem failed =
                attempt(102L, AiProcessingStatus.FAILED);

        PurchaseSuggestionAnalysisHistoryItem completed =
                completedAttempt(101L);

        when(historyService.findHistory(SUGGESTION_ID))
                .thenReturn(List.of(failed, completed));

        mockMvc.perform(get(DETAILS_PATH))
                .andExpect(status().isOk())
                .andExpect(model().attribute(
                        "latestAnalysis",
                        sameInstance(failed)
                ))
                .andExpect(content().string(
                        containsString("analysis-status--failed")
                ))
                .andExpect(content().string(
                        containsString("analysis-status--completed")
                ))
                .andExpect(content().string(
                        containsString("Analysis #102")
                ))
                .andExpect(content().string(
                        containsString("Analysis #101")
                ))
                .andExpect(content().string(
                        containsString("The latest analysis failed.")
                ))
                .andExpect(content().string(
                        containsString("Retry Analysis")
                ))
                .andExpect(content().string(
                        containsString("Matching title and subject.")
                ));

        verifyNoInteractions(analysisService);
    }

    @Test
    void pendingAnalysisAllowsStatusRefreshAndRecoveryRequest()
            throws Exception {

        when(historyService.findHistory(SUGGESTION_ID))
                .thenReturn(List.of(
                        attempt(101L, AiProcessingStatus.PENDING)
                ));

        mockMvc.perform(get(DETAILS_PATH))
                .andExpect(status().isOk())
                .andExpect(content().string(
                        containsString("analysis-status--pending")
                ))
                .andExpect(content().string(
                        containsString("Refresh Status")
                ))
                .andExpect(content().string(
                        containsString("Retry Analysis")
                ))
                .andExpect(content().string(
                        containsString(
                                "Recommendations are not yet available."
                        )
                ));

        verifyNoInteractions(analysisService);
    }

    @Test
    void reviewedSuggestionHasReadOnlyAnalysisHistory()
            throws Exception {

        when(purchaseSuggestionService.findReviewDetails(SUGGESTION_ID))
                .thenReturn(
                        suggestion(PurchaseSuggestionStatus.APPROVED)
                );

        when(historyService.findHistory(SUGGESTION_ID))
                .thenReturn(List.of(completedAttempt(101L)));

        mockMvc.perform(get(DETAILS_PATH))
                .andExpect(status().isOk())
                .andExpect(content().string(
                        containsString(
                                "Its AI analysis history is read-only."
                        )
                ))
                .andExpect(content().string(
                        containsString("Matching title and subject.")
                ))
                .andExpect(content().string(
                        not(containsString(
                                "action=\"/staff/acquisitions/10/analyze\""
                        ))
                ));

        verifyNoInteractions(analysisService);
    }

    @Test
    void completedAnalysisMayHaveNoRecommendations()
            throws Exception {

        when(historyService.findHistory(SUGGESTION_ID))
                .thenReturn(List.of(
                        attempt(101L, AiProcessingStatus.COMPLETED)
                ));

        mockMvc.perform(get(DETAILS_PATH))
                .andExpect(status().isOk())
                .andExpect(content().string(
                        containsString("No categories were recommended.")
                ))
                .andExpect(content().string(
                        containsString(
                                "No potential duplicate titles were identified."
                        )
                ));
    }

    @Test
    void recommendationsEscapeHtmlAndSupportMissingExplanation()
            throws Exception {

        PurchaseSuggestionAnalysisHistoryItem result =
                new PurchaseSuggestionAnalysisHistoryItem(
                        101L,
                        SUGGESTION_ID,
                        AiProcessingStatus.COMPLETED,
                        CREATED_AT,
                        List.of(
                                new CategoryRecommendation(
                                        "TECHNOLOGY",
                                        "<script>alert(1)</script>",
                                        0.90
                                )
                        ),
                        List.of(
                                new DuplicateRecommendation(
                                        42L,
                                        "<img src=x onerror=alert(1)>",
                                        0.95,
                                        null
                                )
                        )
                );

        when(historyService.findHistory(SUGGESTION_ID))
                .thenReturn(List.of(result));

        mockMvc.perform(get(DETAILS_PATH))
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
                        containsString(
                                "No explanation was recorded for this match."
                        )
                ));
    }

    @Test
    void invalidStoredHistoryDoesNotPreventSuggestionDetails()
            throws Exception {

        when(historyService.findHistory(SUGGESTION_ID))
                .thenThrow(new IllegalStateException(
                        "Invalid stored AI score."
                ));

        mockMvc.perform(get(DETAILS_PATH))
                .andExpect(status().isOk())
                .andExpect(model().attribute(
                        "analysisHistoryUnavailable",
                        true
                ))
                .andExpect(content().string(
                        containsString("Analysis history unavailable")
                ))
                .andExpect(content().string(
                        containsString("Clean Code")
                ))
                .andExpect(content().string(
                        containsString("Review Information")
                ))
                .andExpect(content().string(
                        not(containsString("Invalid stored AI score."))
                ));

        verifyNoInteractions(analysisService);
    }

    @Test
    void historyAccessDenialReturnsForbidden()
            throws Exception {

        when(historyService.findHistory(SUGGESTION_ID))
                .thenThrow(new AccessDeniedException(
                        "An active staff role is required."
                ));

        mockMvc.perform(get(DETAILS_PATH))
                .andExpect(status().isForbidden());

        verifyNoInteractions(analysisService);
    }

    @Test
    void successfulAnalysisRedirectsWithSuccessMessage()
            throws Exception {

        when(analysisService.analyze(SUGGESTION_ID))
                .thenReturn(
                        executionResult(AiProcessingStatus.COMPLETED)
                );

        mockMvc.perform(
                        post(ANALYZE_PATH).with(csrf())
                )
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl(DETAILS_PATH))
                .andExpect(flash().attribute(
                        "successMessage",
                        SUCCESS_MESSAGE
                ));

        verify(analysisService, times(1))
                .analyze(SUGGESTION_ID);

        verifyNoInteractions(historyService);
    }

    @Test
    void failedAnalysisRedirectsWithErrorMessage()
            throws Exception {

        when(analysisService.analyze(SUGGESTION_ID))
                .thenReturn(
                        executionResult(AiProcessingStatus.FAILED)
                );

        mockMvc.perform(
                        post(ANALYZE_PATH).with(csrf())
                )
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl(DETAILS_PATH))
                .andExpect(flash().attribute(
                        "errorMessage",
                        FAILURE_MESSAGE
                ));

        verify(analysisService).analyze(SUGGESTION_ID);
    }

    @Test
    void pendingAnalysisRedirectsWithInformationMessage()
            throws Exception {

        when(analysisService.analyze(SUGGESTION_ID))
                .thenReturn(
                        executionResult(AiProcessingStatus.PENDING)
                );

        mockMvc.perform(
                        post(ANALYZE_PATH).with(csrf())
                )
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl(DETAILS_PATH))
                .andExpect(flash().attribute(
                        "infoMessage",
                        "AI analysis is still being processed."
                ));
    }

    @Test
    void conflictingAnalysisRedirectsWithExplanation()
            throws Exception {

        when(analysisService.analyze(SUGGESTION_ID))
                .thenThrow(
                        new PurchaseSuggestionAnalysisConflictException(
                                "AI analysis is already in progress."
                        )
                );

        mockMvc.perform(
                        post(ANALYZE_PATH).with(csrf())
                )
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl(DETAILS_PATH))
                .andExpect(flash().attribute(
                        "errorMessage",
                        "AI analysis is already in progress."
                ));
    }

    @Test
    void missingSuggestionReturnsNotFound()
            throws Exception {

        when(analysisService.analyze(999L))
                .thenThrow(
                        new PurchaseSuggestionNotFoundException(999L)
                );

        mockMvc.perform(
                        post("/staff/acquisitions/999/analyze")
                                .with(csrf())
                )
                .andExpect(status().isNotFound());
    }

    @Test
    void nonPositiveSuggestionIdentifierReturnsBadRequest()
            throws Exception {

        when(analysisService.analyze(0L))
                .thenThrow(
                        new InvalidPurchaseSuggestionException(
                                "Purchase suggestion ID must be positive."
                        )
                );

        mockMvc.perform(
                        post("/staff/acquisitions/0/analyze")
                                .with(csrf())
                )
                .andExpect(status().isBadRequest());
    }

    @Test
    void malformedSuggestionIdentifierReturnsBadRequest()
            throws Exception {

        mockMvc.perform(
                        post("/staff/acquisitions/invalid/analyze")
                                .with(csrf())
                )
                .andExpect(status().isBadRequest());

        verifyNoInteractions(analysisService);
    }

    @Test
    void analysisRequestWithoutCsrfIsForbidden()
            throws Exception {

        mockMvc.perform(post(ANALYZE_PATH))
                .andExpect(status().isForbidden());

        verifyNoInteractions(analysisService);
    }

    @Test
    void analysisRequestWithInvalidCsrfIsForbidden()
            throws Exception {

        mockMvc.perform(
                        post(ANALYZE_PATH)
                                .with(csrf().useInvalidToken())
                )
                .andExpect(status().isForbidden());

        verifyNoInteractions(analysisService);
    }

    @Test
    @WithMockUser(
            username = "member@library.test",
            roles = "MEMBER"
    )
    void memberCannotInitiateAnalysis()
            throws Exception {

        mockMvc.perform(
                        post(ANALYZE_PATH).with(csrf())
                )
                .andExpect(status().isForbidden());

        verifyNoInteractions(analysisService);
    }

    @Test
    @WithAnonymousUser
    void anonymousVisitorCannotInitiateAnalysis()
            throws Exception {

        mockMvc.perform(
                        post(ANALYZE_PATH).with(csrf())
                )
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));

        verifyNoInteractions(analysisService);
    }

    @Test
    @WithMockUser(
            username = "admin@library.test",
            roles = "ADMIN"
    )
    void administratorCanInitiateAnalysis()
            throws Exception {

        when(analysisService.analyze(SUGGESTION_ID))
                .thenReturn(
                        executionResult(AiProcessingStatus.COMPLETED)
                );

        mockMvc.perform(
                        post(ANALYZE_PATH).with(csrf())
                )
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl(DETAILS_PATH))
                .andExpect(flash().attribute(
                        "successMessage",
                        SUCCESS_MESSAGE
                ));

        verify(analysisService).analyze(SUGGESTION_ID);
    }

    @Test
    void executionServiceAccessDenialReturnsForbidden()
            throws Exception {

        when(analysisService.analyze(SUGGESTION_ID))
                .thenThrow(
                        new AccessDeniedException(
                                "An active staff role is required."
                        )
                );

        mockMvc.perform(
                        post(ANALYZE_PATH).with(csrf())
                )
                .andExpect(status().isForbidden());
    }

    private PurchaseSuggestionReviewDetails suggestion(
            PurchaseSuggestionStatus status
    ) {
        boolean pending =
                status == PurchaseSuggestionStatus.PENDING;

        return new PurchaseSuggestionReviewDetails(
                SUGGESTION_ID,
                100L,
                "member@library.test",
                "Clean Code",
                "A book about software development.",
                status,
                OffsetDateTime.parse("2026-12-18T10:00:00Z"),
                pending ? null : 200L,
                pending ? null : "reviewer@library.test",
                pending ? null : CREATED_AT,
                pending ? null : "Reviewed by the librarian."
        );
    }

    private PurchaseSuggestionAnalysisHistoryItem completedAttempt(
            Long id
    ) {
        return new PurchaseSuggestionAnalysisHistoryItem(
                id,
                SUGGESTION_ID,
                AiProcessingStatus.COMPLETED,
                CREATED_AT,
                List.of(
                        new CategoryRecommendation(
                                "TECHNOLOGY",
                                "Technology",
                                0.90
                        )
                ),
                List.of(
                        new DuplicateRecommendation(
                                42L,
                                "Clean Code",
                                0.95,
                                "Matching title and subject."
                        )
                )
        );
    }

    private PurchaseSuggestionAnalysisHistoryItem attempt(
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

    private PurchaseSuggestionAnalysisResult executionResult(
            AiProcessingStatus status
    ) {
        return new PurchaseSuggestionAnalysisResult(
                101L,
                SUGGESTION_ID,
                status,
                CREATED_AT,
                null
        );
    }
}