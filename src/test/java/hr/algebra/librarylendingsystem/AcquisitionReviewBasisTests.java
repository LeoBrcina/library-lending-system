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
import hr.algebra.librarylendingsystem.service.dto.PurchaseSuggestionReviewDetails;
import hr.algebra.librarylendingsystem.service.exception.InvalidPurchaseSuggestionException;
import hr.algebra.librarylendingsystem.web.AcquisitionController;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.time.OffsetDateTime;
import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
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
class AcquisitionReviewBasisTests {

    private static final Long SUGGESTION_ID = 10L;

    private static final String DETAILS_PATH =
            "/staff/acquisitions/10";

    private static final String REVIEW_PATH =
            DETAILS_PATH + "/review";

    private static final String BASIS_WARNING =
            "The submitted review basis is unavailable or invalid.";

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

    @MockitoBean
    private AcquisitionCategoryQueryService categoryQueryService;

    @BeforeEach
    void setUp() {

        when(purchaseSuggestionService.findReviewDetails(SUGGESTION_ID))
                .thenReturn(new PurchaseSuggestionReviewDetails(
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
                ));

        when(historyService.findHistory(SUGGESTION_ID))
                .thenReturn(List.of());

        when(categoryQueryService.findAll())
                .thenReturn(List.of(
                        new AcquisitionCategoryOption(
                                "TECHNOLOGY",
                                "Technology & Computing"
                        )
                ));
    }

    @Test
    void missingSelectedAnalysisRequiresExplicitBasisSelection()
            throws Exception {

        assertBasisSelectionRequired(
                mockMvc.perform(
                        post(REVIEW_PATH)
                                .with(csrf())
                                .param("reviewedAiResultId", "101")
                                .param("reviewNotes", "Review notes.")
                )
        );

        verifyNoReviewOrAnalysis();
    }

    @Test
    void unavailableHistoryDoesNotConvertSubmittedAiReviewToManual()
            throws Exception {

        when(historyService.findHistory(SUGGESTION_ID))
                .thenThrow(new IllegalStateException(
                        "Invalid stored analysis data."
                ));

        assertBasisSelectionRequired(
                mockMvc.perform(
                        post(REVIEW_PATH)
                                .with(csrf())
                                .param("reviewedAiResultId", "101")
                )
        )
                .andExpect(content().string(
                        containsString("Analysis history unavailable")
                ));

        verifyNoReviewOrAnalysis();
    }

    @Test
    void failedAnalysisCannotBecomeManualReviewAfterValidationError()
            throws Exception {

        when(historyService.findHistory(SUGGESTION_ID))
                .thenReturn(List.of(
                        attempt(101L, AiProcessingStatus.FAILED)
                ));

        assertBasisSelectionRequired(
                mockMvc.perform(
                        post(REVIEW_PATH)
                                .with(csrf())
                                .param("reviewedAiResultId", "101")
                )
        );

        verifyNoReviewOrAnalysis();
    }

    @Test
    void anotherCompletedAnalysisIsNotSelectedAutomatically()
            throws Exception {

        when(historyService.findHistory(SUGGESTION_ID))
                .thenReturn(List.of(
                        attempt(102L, AiProcessingStatus.COMPLETED)
                ));

        assertBasisSelectionRequired(
                mockMvc.perform(
                        post(REVIEW_PATH)
                                .with(csrf())
                                .param("reviewedAiResultId", "101")
                )
        );

        verifyNoReviewOrAnalysis();
    }

    @Test
    void malformedAnalysisIdentifierRequiresExplicitBasisSelection()
            throws Exception {

        assertBasisSelectionRequired(
                mockMvc.perform(
                        post(REVIEW_PATH)
                                .with(csrf())
                                .param("decision", "APPROVED")
                                .param("reviewedAiResultId", "invalid")
                )
        );

        verifyNoReviewOrAnalysis();
    }

    @Test
    void serviceRejectionWithUnavailableAnalysisRequiresNewBasis()
            throws Exception {

        when(purchaseSuggestionService.review(
                eq(SUGGESTION_ID),
                any()
        )).thenThrow(new InvalidPurchaseSuggestionException(
                "The selected AI analysis is unavailable."
        ));

        assertBasisSelectionRequired(
                mockMvc.perform(
                        post(REVIEW_PATH)
                                .with(csrf())
                                .param("decision", "APPROVED")
                                .param("reviewedAiResultId", "101")
                )
        );

        verify(purchaseSuggestionService)
                .review(eq(SUGGESTION_ID), any());

        verifyNoInteractions(analysisService);
    }

    @Test
    void initialPageWithoutAnalysisStillAllowsManualReview()
            throws Exception {

        mockMvc.perform(get(DETAILS_PATH))
                .andExpect(status().isOk())
                .andExpect(content().string(
                        containsString("Manual review selected.")
                ))
                .andExpect(content().string(
                        containsString("Submit Final Review")
                ))
                .andExpect(content().string(
                        not(containsString(BASIS_WARNING))
                ));

        verifyNoReviewOrAnalysis();
    }

    @Test
    void explicitManualSelectionStillAllowsReview()
            throws Exception {

        when(historyService.findHistory(SUGGESTION_ID))
                .thenReturn(List.of(
                        attempt(102L, AiProcessingStatus.COMPLETED)
                ));

        mockMvc.perform(
                        get(DETAILS_PATH)
                                .param("analysisId", "0")
                )
                .andExpect(status().isOk())
                .andExpect(content().string(
                        containsString("Manual review selected.")
                ))
                .andExpect(content().string(
                        containsString("Submit Final Review")
                ))
                .andExpect(content().string(
                        not(containsString(BASIS_WARNING))
                ));

        verifyNoReviewOrAnalysis();
    }

    private ResultActions assertBasisSelectionRequired(
            ResultActions result
    ) throws Exception {

        return result
                .andExpect(status().isOk())
                .andExpect(view().name(
                        "staff/acquisitions/details"
                ))
                .andExpect(content().string(
                        containsString(BASIS_WARNING)
                ))
                .andExpect(content().string(
                        containsString("Load Review Basis")
                ))
                .andExpect(content().string(
                        not(containsString("Manual review selected."))
                ))
                .andExpect(content().string(
                        not(containsString("Submit Final Review"))
                ))
                .andExpect(content().string(
                        not(containsString(
                                "action=\"" + REVIEW_PATH + "\""
                        ))
                ));
    }

    private void verifyNoReviewOrAnalysis() {

        verify(purchaseSuggestionService, never())
                .review(anyLong(), any());

        verifyNoInteractions(analysisService);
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
}