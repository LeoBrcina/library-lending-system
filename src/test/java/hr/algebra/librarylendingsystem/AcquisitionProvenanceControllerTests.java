
package hr.algebra.librarylendingsystem;

import hr.algebra.librarylendingsystem.domain.AiProcessingStatus;
import hr.algebra.librarylendingsystem.domain.AiProviderType;
import hr.algebra.librarylendingsystem.domain.PurchaseSuggestionStatus;
import hr.algebra.librarylendingsystem.security.WebSecurityConfig;
import hr.algebra.librarylendingsystem.service.AcquisitionCategoryQueryService;
import hr.algebra.librarylendingsystem.service.PurchaseSuggestionService;
import hr.algebra.librarylendingsystem.service.ai.PurchaseSuggestionAnalysisHistoryService;
import hr.algebra.librarylendingsystem.service.ai.PurchaseSuggestionAnalysisService;
import hr.algebra.librarylendingsystem.service.dto.AcquisitionCategoryOption;
import hr.algebra.librarylendingsystem.service.dto.PurchaseSuggestionAnalysisHistoryItem;
import hr.algebra.librarylendingsystem.service.dto.PurchaseSuggestionReviewDetails;
import hr.algebra.librarylendingsystem.web.AcquisitionController;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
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
class AcquisitionProvenanceControllerTests {

    private static final Long SUGGESTION_ID = 10L;

    private static final String DETAILS_PATH =
            "/staff/acquisitions/10";

    private static final OffsetDateTime CREATED_AT =
            OffsetDateTime.parse("2026-12-23T12:00:00Z");

    private static final String REQUESTED_MODEL =
            "gemini-3.5-flash-lite";

    private static final String REPORTED_MODEL =
            "gemini-reported-revision";

    private static final String PROMPT_VERSION =
            "acquisition-v1";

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
                new PurchaseSuggestionReviewDetails(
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
                )
        );

        when(historyService.findHistory(SUGGESTION_ID))
                .thenReturn(List.of());

        when(categoryQueryService.findAll())
                .thenReturn(
                        List.of(
                                new AcquisitionCategoryOption(
                                        "TECHNOLOGY_COMPUTING",
                                        "Technology & Computing"
                                )
                        )
                );
    }

    @Test
    void noAnalysisDoesNotDisplayInventedProvider()
            throws Exception {

        mockMvc.perform(get(DETAILS_PATH))
                .andExpect(status().isOk())
                .andExpect(content().string(
                        containsString("Not Analyzed")
                ))
                .andExpect(content().string(
                        not(containsString("Google Gemini"))
                ))
                .andExpect(content().string(
                        not(containsString(
                                "Local deterministic stub"
                        ))
                ))
                .andExpect(content().string(
                        not(containsString(
                                "Provenance not recorded"
                        ))
                ));

        verifyNoInteractions(analysisService);
    }

    @Test
    void historicalAttemptDisplaysUnknownProvenance()
            throws Exception {

        when(historyService.findHistory(SUGGESTION_ID))
                .thenReturn(
                        List.of(historicalAttempt(101L))
                );

        mockMvc.perform(get(DETAILS_PATH))
                .andExpect(status().isOk())
                .andExpect(content().string(
                        containsString(
                                "Provenance not recorded"
                        )
                ))
                .andExpect(content().string(
                        not(containsString(
                                "Local deterministic stub"
                        ))
                ))
                .andExpect(content().string(
                        not(containsString(
                                "Requested model"
                        ))
                ));

        verifyNoInteractions(analysisService);
    }

    @Test
    void stubAttemptDisplaysProviderWithoutModelFields()
            throws Exception {

        when(historyService.findHistory(SUGGESTION_ID))
                .thenReturn(
                        List.of(stubAttempt(101L))
                );

        mockMvc.perform(get(DETAILS_PATH))
                .andExpect(status().isOk())
                .andExpect(content().string(
                        containsString(
                                "Local deterministic stub"
                        )
                ))
                .andExpect(content().string(
                        not(containsString(
                                "Provenance not recorded"
                        ))
                ))
                .andExpect(content().string(
                        not(containsString(
                                "Requested model"
                        ))
                ))
                .andExpect(content().string(
                        not(containsString(
                                "Reported model"
                        ))
                ))
                .andExpect(content().string(
                        not(containsString(
                                "Prompt version"
                        ))
                ));

        verifyNoInteractions(analysisService);
    }

    @Test
    void completedGeminiAttemptDisplaysAllRecordedMetadata()
            throws Exception {

        when(historyService.findHistory(SUGGESTION_ID))
                .thenReturn(
                        List.of(
                                geminiAttempt(
                                        101L,
                                        AiProcessingStatus.COMPLETED,
                                        REPORTED_MODEL
                                )
                        )
                );

        mockMvc.perform(get(DETAILS_PATH))
                .andExpect(status().isOk())
                .andExpect(content().string(
                        containsString("Google Gemini")
                ))
                .andExpect(content().string(
                        containsString("Requested model")
                ))
                .andExpect(content().string(
                        containsString(REQUESTED_MODEL)
                ))
                .andExpect(content().string(
                        containsString("Reported model")
                ))
                .andExpect(content().string(
                        containsString(REPORTED_MODEL)
                ))
                .andExpect(content().string(
                        containsString("Prompt version")
                ))
                .andExpect(content().string(
                        containsString(PROMPT_VERSION)
                ));

        verifyNoInteractions(analysisService);
    }

    @Test
    void missingReportedModelIsDisplayedExplicitly()
            throws Exception {

        when(historyService.findHistory(SUGGESTION_ID))
                .thenReturn(
                        List.of(
                                geminiAttempt(
                                        101L,
                                        AiProcessingStatus.COMPLETED,
                                        null
                                )
                        )
                );

        mockMvc.perform(get(DETAILS_PATH))
                .andExpect(status().isOk())
                .andExpect(content().string(
                        containsString("Reported model")
                ))
                .andExpect(content().string(
                        containsString("Not reported")
                ))
                .andExpect(content().string(
                        containsString(REQUESTED_MODEL)
                ));

        verifyNoInteractions(analysisService);
    }

    @Test
    void failedGeminiAttemptRetainsVisibleProvenance()
            throws Exception {

        when(historyService.findHistory(SUGGESTION_ID))
                .thenReturn(
                        List.of(
                                geminiAttempt(
                                        101L,
                                        AiProcessingStatus.FAILED,
                                        REPORTED_MODEL
                                )
                        )
                );

        mockMvc.perform(get(DETAILS_PATH))
                .andExpect(status().isOk())
                .andExpect(content().string(
                        containsString("Google Gemini")
                ))
                .andExpect(content().string(
                        containsString(REPORTED_MODEL)
                ))
                .andExpect(content().string(
                        containsString(
                                "This attempt did not produce validated recommendations."
                        )
                ))
                .andExpect(content().string(
                        containsString("Retry Analysis")
                ))
                .andExpect(content().string(
                        not(containsString(
                                "Suggested Categories"
                        ))
                ));

        verifyNoInteractions(analysisService);
    }

    @Test
    void pendingGeminiAttemptDisplaysInitialMetadata()
            throws Exception {

        when(historyService.findHistory(SUGGESTION_ID))
                .thenReturn(
                        List.of(
                                geminiAttempt(
                                        101L,
                                        AiProcessingStatus.PENDING,
                                        null
                                )
                        )
                );

        mockMvc.perform(get(DETAILS_PATH))
                .andExpect(status().isOk())
                .andExpect(content().string(
                        containsString("Google Gemini")
                ))
                .andExpect(content().string(
                        containsString(REQUESTED_MODEL)
                ))
                .andExpect(content().string(
                        containsString(PROMPT_VERSION)
                ))
                .andExpect(content().string(
                        containsString("Not reported")
                ))
                .andExpect(content().string(
                        containsString(
                                "Recommendations are not yet available."
                        )
                ));

        verifyNoInteractions(analysisService);
    }

    @Test
    void mixedHistoryDisplaysAllThreeProvenanceStates()
            throws Exception {

        when(historyService.findHistory(SUGGESTION_ID))
                .thenReturn(
                        List.of(
                                geminiAttempt(
                                        103L,
                                        AiProcessingStatus.COMPLETED,
                                        REPORTED_MODEL
                                ),
                                stubAttempt(102L),
                                historicalAttempt(101L)
                        )
                );

        mockMvc.perform(get(DETAILS_PATH))
                .andExpect(status().isOk())
                .andExpect(content().string(
                        containsString("Google Gemini")
                ))
                .andExpect(content().string(
                        containsString(
                                "Local deterministic stub"
                        )
                ))
                .andExpect(content().string(
                        containsString(
                                "Provenance not recorded"
                        )
                ))
                .andExpect(content().string(
                        containsString("Analysis #103")
                ))
                .andExpect(content().string(
                        containsString("Analysis #102")
                ))
                .andExpect(content().string(
                        containsString("Analysis #101")
                ));

        verifyNoInteractions(analysisService);
    }

    @Test
    void selectingOlderAttemptRetainsItsReviewBasis()
            throws Exception {

        PurchaseSuggestionAnalysisHistoryItem latest =
                geminiAttempt(
                        102L,
                        AiProcessingStatus.COMPLETED,
                        REPORTED_MODEL
                );

        PurchaseSuggestionAnalysisHistoryItem older =
                stubAttempt(101L);

        when(historyService.findHistory(SUGGESTION_ID))
                .thenReturn(List.of(latest, older));

        mockMvc.perform(
                        get(DETAILS_PATH)
                                .param("analysisId", "101")
                )
                .andExpect(status().isOk())
                .andExpect(model().attribute(
                        "selectedReviewAnalysis",
                        older
                ))
                .andExpect(content().string(
                        containsString(
                                "You are reviewing AI analysis #101."
                        )
                ))
                .andExpect(content().string(
                        containsString(
                                "Local deterministic stub"
                        )
                ))
                .andExpect(content().string(
                        containsString(
                                "Submit Final Review"
                        )
                ));

        verifyNoInteractions(analysisService);
    }

    @Test
    void explicitManualReviewRemainsAvailable()
            throws Exception {

        when(historyService.findHistory(SUGGESTION_ID))
                .thenReturn(
                        List.of(
                                geminiAttempt(
                                        101L,
                                        AiProcessingStatus.COMPLETED,
                                        REPORTED_MODEL
                                )
                        )
                );

        mockMvc.perform(
                        get(DETAILS_PATH)
                                .param("analysisId", "0")
                )
                .andExpect(status().isOk())
                .andExpect(content().string(
                        containsString(
                                "Manual review selected."
                        )
                ))
                .andExpect(content().string(
                        containsString(
                                "Submit Final Review"
                        )
                ));

        verifyNoInteractions(analysisService);
    }

    @Test
    void unavailableHistoryDoesNotInventProvenance()
            throws Exception {

        when(historyService.findHistory(SUGGESTION_ID))
                .thenThrow(
                        new IllegalStateException(
                                "Invalid stored analysis data."
                        )
                );

        mockMvc.perform(get(DETAILS_PATH))
                .andExpect(status().isOk())
                .andExpect(content().string(
                        containsString(
                                "Analysis history unavailable"
                        )
                ))
                .andExpect(content().string(
                        not(containsString("Google Gemini"))
                ))
                .andExpect(content().string(
                        not(containsString(
                                "Local deterministic stub"
                        ))
                ));

        verifyNoInteractions(analysisService);
    }

    @Test
    void modelMetadataIsHtmlEscaped()
            throws Exception {

        PurchaseSuggestionAnalysisHistoryItem attempt =
                new PurchaseSuggestionAnalysisHistoryItem(
                        101L,
                        SUGGESTION_ID,
                        AiProcessingStatus.COMPLETED,
                        CREATED_AT,
                        List.of(),
                        List.of(),
                        AiProviderType.GEMINI,
                        REQUESTED_MODEL,
                        "<script>alert(1)</script>",
                        PROMPT_VERSION
                );

        when(historyService.findHistory(SUGGESTION_ID))
                .thenReturn(List.of(attempt));

        mockMvc.perform(get(DETAILS_PATH))
                .andExpect(status().isOk())
                .andExpect(content().string(
                        containsString(
                                "&lt;script&gt;alert(1)&lt;/script&gt;"
                        )
                ))
                .andExpect(content().string(
                        not(containsString(
                                "<script>alert(1)</script>"
                        ))
                ));

        verifyNoInteractions(analysisService);
    }

    private PurchaseSuggestionAnalysisHistoryItem historicalAttempt(
            Long id
    ) {

        return new PurchaseSuggestionAnalysisHistoryItem(
                id,
                SUGGESTION_ID,
                AiProcessingStatus.COMPLETED,
                CREATED_AT,
                List.of(),
                List.of()
        );
    }

    private PurchaseSuggestionAnalysisHistoryItem stubAttempt(
            Long id
    ) {

        return new PurchaseSuggestionAnalysisHistoryItem(
                id,
                SUGGESTION_ID,
                AiProcessingStatus.COMPLETED,
                CREATED_AT,
                List.of(),
                List.of(),
                AiProviderType.STUB,
                null,
                null,
                null
        );
    }

    private PurchaseSuggestionAnalysisHistoryItem geminiAttempt(
            Long id,
            AiProcessingStatus status,
            String reportedModel
    ) {

        return new PurchaseSuggestionAnalysisHistoryItem(
                id,
                SUGGESTION_ID,
                status,
                CREATED_AT,
                List.of(),
                List.of(),
                AiProviderType.GEMINI,
                REQUESTED_MODEL,
                reportedModel,
                PROMPT_VERSION
        );
    }
}
