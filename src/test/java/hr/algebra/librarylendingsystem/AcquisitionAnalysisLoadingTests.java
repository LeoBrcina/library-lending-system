
package hr.algebra.librarylendingsystem;

import hr.algebra.librarylendingsystem.domain.AiProcessingStatus;
import hr.algebra.librarylendingsystem.domain.PurchaseSuggestionStatus;
import hr.algebra.librarylendingsystem.security.WebSecurityConfig;
import hr.algebra.librarylendingsystem.service.AcquisitionCategoryQueryService;
import hr.algebra.librarylendingsystem.service.PurchaseSuggestionService;
import hr.algebra.librarylendingsystem.service.ai.PurchaseSuggestionAnalysisHistoryService;
import hr.algebra.librarylendingsystem.service.ai.PurchaseSuggestionAnalysisService;
import hr.algebra.librarylendingsystem.service.dto.PurchaseSuggestionAnalysisHistoryItem;
import hr.algebra.librarylendingsystem.service.dto.PurchaseSuggestionReviewDetails;
import hr.algebra.librarylendingsystem.web.AcquisitionController;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.OffsetDateTime;
import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(AcquisitionController.class)
@Import(WebSecurityConfig.class)
@WithMockUser(
        username = "librarian@library.test",
        roles = "LIBRARIAN"
)
class AcquisitionAnalysisLoadingTests {

    private static final Long SUGGESTION_ID = 10L;

    private static final String DETAILS_PATH =
            "/staff/acquisitions/10";

    private static final OffsetDateTime CREATED_AT =
            OffsetDateTime.parse("2026-12-23T10:00:00Z");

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

        when(purchaseSuggestionService.findReviewDetails(
                SUGGESTION_ID
        )).thenReturn(
                suggestion(PurchaseSuggestionStatus.PENDING)
        );

        when(historyService.findHistory(SUGGESTION_ID))
                .thenReturn(List.of());

        when(categoryQueryService.findAll())
                .thenReturn(List.of());
    }

    @Test
    void detailsPageIncludesLoadingResources() throws Exception {

        mockMvc.perform(get(DETAILS_PATH))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(
                        "href=\"/css/acquisition-analysis-loading.css?v=1\""
                )))
                .andExpect(content().string(containsString(
                        "src=\"/js/acquisition-analysis.js?v=1\""
                )))
                .andExpect(content().string(containsString(
                        "defer=\"defer\""
                )));

        verifyNoInteractions(analysisService);
    }

    @Test
    void pendingSuggestionIncludesLoadingControlsAndCsrf()
            throws Exception {

        mockMvc.perform(get(DETAILS_PATH))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(
                        "action=\"/staff/acquisitions/10/analyze\""
                )))
                .andExpect(content().string(containsString(
                        "method=\"post\""
                )))
                .andExpect(content().string(containsString(
                        "data-analysis-form=\"true\""
                )))
                .andExpect(content().string(containsString(
                        "data-analysis-submit=\"true\""
                )))
                .andExpect(content().string(containsString(
                        "data-analysis-label=\"true\""
                )))
                .andExpect(content().string(containsString(
                        "data-analysis-spinner=\"true\""
                )))
                .andExpect(content().string(containsString(
                        "data-analysis-status=\"true\""
                )))
                .andExpect(content().string(containsString(
                        "name=\"_csrf\""
                )));

        verifyNoInteractions(analysisService);
    }

    @Test
    void loadingFeedbackIsInitiallyInactive() throws Exception {

        mockMvc.perform(get(DETAILS_PATH))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(
                        "hidden=\"hidden\""
                )))
                .andExpect(content().string(containsString(
                        "Run AI Analysis"
                )))
                .andExpect(content().string(not(containsString(
                        "Analyzing..."
                ))))
                .andExpect(content().string(not(containsString(
                        "Analysis request in progress."
                ))));

        verifyNoInteractions(analysisService);
    }

    @Test
    void loadingMessageIncludesAccessibilityAttributes()
            throws Exception {

        mockMvc.perform(get(DETAILS_PATH))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(
                        "aria-live=\"polite\""
                )))
                .andExpect(content().string(containsString(
                        "aria-atomic=\"true\""
                )))
                .andExpect(content().string(containsString(
                        "role=\"status\""
                )));

        verifyNoInteractions(analysisService);
    }

    @ParameterizedTest
    @EnumSource(AiProcessingStatus.class)
    void existingAnalysisStatesRetainTheirNormalLabels(
            AiProcessingStatus processingStatus
    ) throws Exception {

        PurchaseSuggestionAnalysisHistoryItem attempt =
                new PurchaseSuggestionAnalysisHistoryItem(
                        101L,
                        SUGGESTION_ID,
                        processingStatus,
                        CREATED_AT,
                        List.of(),
                        List.of()
                );

        when(historyService.findHistory(SUGGESTION_ID))
                .thenReturn(List.of(attempt));

        String expectedLabel = switch (processingStatus) {

            case COMPLETED -> "Run Analysis Again";

            case FAILED, PENDING -> "Retry Analysis";
        };

        mockMvc.perform(get(DETAILS_PATH))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(
                        expectedLabel
                )))
                .andExpect(content().string(containsString(
                        "data-analysis-form=\"true\""
                )))
                .andExpect(content().string(containsString(
                        "data-analysis-label=\"true\""
                )));

        verifyNoInteractions(analysisService);
    }

    @ParameterizedTest
    @EnumSource(
            value = PurchaseSuggestionStatus.class,
            names = {"APPROVED", "REJECTED"}
    )
    void reviewedSuggestionsDoNotExposeLoadingControls(
            PurchaseSuggestionStatus status
    ) throws Exception {

        when(purchaseSuggestionService.findReviewDetails(
                SUGGESTION_ID
        )).thenReturn(suggestion(status));

        mockMvc.perform(get(DETAILS_PATH))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(
                        "Its AI analysis history is read-only."
                )))
                .andExpect(content().string(not(containsString(
                        "data-analysis-form=\"true\""
                ))))
                .andExpect(content().string(not(containsString(
                        "data-analysis-submit=\"true\""
                ))))
                .andExpect(content().string(not(containsString(
                        "data-analysis-spinner=\"true\""
                ))))
                .andExpect(content().string(not(containsString(
                        "data-analysis-status=\"true\""
                ))));

        verifyNoInteractions(analysisService);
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
                "The Pragmatic Programmer",
                "A book about software engineering practices.",
                status,
                CREATED_AT.minusDays(1),
                pending ? null : 200L,
                pending ? null : "librarian@library.test",
                pending ? null : CREATED_AT,
                null
        );
    }
}
