package hr.algebra.librarylendingsystem;

import hr.algebra.librarylendingsystem.domain.AiProcessingStatus;
import hr.algebra.librarylendingsystem.domain.AiProviderType;
import hr.algebra.librarylendingsystem.security.WebSecurityConfig;
import hr.algebra.librarylendingsystem.service.ai.PurchaseSuggestionAnalysisHistoryService;
import hr.algebra.librarylendingsystem.service.ai.PurchaseSuggestionAnalysisService;
import hr.algebra.librarylendingsystem.service.dto.PurchaseSuggestionAnalysisHistoryItem;
import hr.algebra.librarylendingsystem.service.dto.PurchaseSuggestionAnalysisHistoryItem.CategoryRecommendation;
import hr.algebra.librarylendingsystem.service.dto.PurchaseSuggestionAnalysisHistoryItem.DuplicateRecommendation;
import hr.algebra.librarylendingsystem.service.dto.PurchaseSuggestionAnalysisResult;
import hr.algebra.librarylendingsystem.service.exception.InvalidPurchaseSuggestionException;
import hr.algebra.librarylendingsystem.service.exception.PurchaseSuggestionAnalysisConflictException;
import hr.algebra.librarylendingsystem.service.exception.PurchaseSuggestionAnalysisNotFoundException;
import hr.algebra.librarylendingsystem.service.exception.PurchaseSuggestionNotFoundException;
import hr.algebra.librarylendingsystem.web.api.ApiExceptionHandler;
import hr.algebra.librarylendingsystem.web.api.StaffAcquisitionAnalysisApiController;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.InOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.test.context.support.WithAnonymousUser;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.OffsetDateTime;
import java.util.List;

import static org.hamcrest.Matchers.nullValue;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(StaffAcquisitionAnalysisApiController.class)
@Import({
        WebSecurityConfig.class,
        ApiExceptionHandler.class
})
@WithMockUser(
        username = "librarian@library.test",
        roles = "LIBRARIAN"
)
class StaffAcquisitionAnalysisApiControllerTests {

    private static final String BASE_PATH =
            "/api/v1/staff/acquisitions";

    private static final String PATH =
            BASE_PATH + "/10/analyses";

    private static final String DETAILS_PATH =
            PATH + "/101";

    private static final OffsetDateTime CREATED_AT =
            OffsetDateTime.parse("2026-12-22T10:00:00Z");

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PurchaseSuggestionAnalysisService analysisService;

    @MockitoBean
    private PurchaseSuggestionAnalysisHistoryService historyService;

    @Test
    void librarianCanCreateCompletedAnalysis()
            throws Exception {

        stubCreation(
                101L,
                AiProcessingStatus.COMPLETED
        );

        mockMvc.perform(post(PATH)
                        .with(csrf()))
                .andExpect(status().isCreated())
                .andExpect(header().string(
                        "Location",
                        DETAILS_PATH
                ))
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(101))
                .andExpect(jsonPath("$.purchaseSuggestionId")
                        .value(10))
                .andExpect(jsonPath("$.processingStatus")
                        .value("COMPLETED"))
                .andExpect(jsonPath("$.createdAt").exists())
                .andExpect(jsonPath("$.suggestedCategories.length()")
                        .value(1))
                .andExpect(jsonPath("$.suggestedCategories[0].code")
                        .value("TECHNOLOGY_COMPUTING"))
                .andExpect(jsonPath("$.suggestedCategories[0].name")
                        .value("Technology & Computing"))
                .andExpect(jsonPath("$.suggestedCategories[0].confidence")
                        .value(0.90))
                .andExpect(jsonPath("$.duplicateCandidates.length()")
                        .value(1))
                .andExpect(jsonPath("$.duplicateCandidates[0].titleId")
                        .value(42))
                .andExpect(jsonPath("$.duplicateCandidates[0].title")
                        .value("Clean Code"))
                .andExpect(jsonPath("$.duplicateCandidates[0].similarity")
                        .value(0.95))
                .andExpect(jsonPath("$.duplicateCandidates[0].reason")
                        .value("Matching title and subject."));

        InOrder order = inOrder(
                analysisService,
                historyService
        );

        order.verify(analysisService).analyze(10L);

        order.verify(historyService).findAnalysis(
                10L,
                101L
        );

        verifyNoMoreInteractions(
                analysisService,
                historyService
        );
    }

    @Test
    void persistedFailedAttemptStillReturnsCreated()
            throws Exception {

        stubCreation(
                101L,
                AiProcessingStatus.FAILED
        );

        mockMvc.perform(post(PATH)
                        .with(csrf()))
                .andExpect(status().isCreated())
                .andExpect(header().string(
                        "Location",
                        DETAILS_PATH
                ))
                .andExpect(jsonPath("$.processingStatus")
                        .value("FAILED"))
                .andExpect(jsonPath("$.suggestedCategories.length()")
                        .value(0))
                .andExpect(jsonPath("$.duplicateCandidates.length()")
                        .value(0));

        verify(analysisService).analyze(10L);
        verify(historyService).findAnalysis(10L, 101L);
    }

    @Test
    void creationLocationResolvesToSameAnalysisRepresentation()
            throws Exception {

        stubCreation(
                101L,
                AiProcessingStatus.COMPLETED
        );

        MvcResult created = mockMvc.perform(post(PATH)
                        .with(csrf()))
                .andExpect(status().isCreated())
                .andExpect(header().string(
                        "Location",
                        DETAILS_PATH
                ))
                .andReturn();

        String location = created.getResponse()
                .getHeader("Location");

        mockMvc.perform(get(location))
                .andExpect(status().isOk())
                .andExpect(content().json(
                        created.getResponse().getContentAsString()
                ));

        verify(analysisService, times(1)).analyze(10L);

        verify(historyService, times(2))
                .findAnalysis(10L, 101L);
    }

    @Test
    void creationRetrievesExactNewAttemptInsteadOfLatestHistory()
            throws Exception {

        stubCreation(
                205L,
                AiProcessingStatus.COMPLETED
        );

        mockMvc.perform(post(PATH)
                        .with(csrf()))
                .andExpect(status().isCreated())
                .andExpect(header().string(
                        "Location",
                        PATH + "/205"
                ))
                .andExpect(jsonPath("$.id").value(205));

        verify(historyService).findAnalysis(
                10L,
                205L
        );

        verify(historyService, never())
                .findHistory(anyLong());

        verify(historyService, never())
                .findHistory(
                        anyLong(),
                        anyInt(),
                        anyInt()
                );
    }

    @Test
    void emptyHistoryReturnsEmptyPage()
            throws Exception {

        when(historyService.findHistory(10L, 0, 10))
                .thenReturn(
                        Page.empty(PageRequest.of(0, 10))
                );

        mockMvc.perform(get(PATH))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.content").isEmpty())
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(10))
                .andExpect(jsonPath("$.totalElements").value(0))
                .andExpect(jsonPath("$.totalPages").value(0))
                .andExpect(jsonPath("$.first").value(true))
                .andExpect(jsonPath("$.last").value(true));

        verify(historyService)
                .findHistory(10L, 0, 10);

        verifyNoInteractions(analysisService);
    }

    @Test
    void historyPreservesOrderingAndProcessingStates()
            throws Exception {

        when(historyService.findHistory(10L, 0, 10))
                .thenReturn(
                        new PageImpl<>(
                                List.of(
                                        analysisItem(
                                                103L,
                                                AiProcessingStatus.PENDING
                                        ),
                                        analysisItem(
                                                102L,
                                                AiProcessingStatus.FAILED
                                        ),
                                        analysisItem(
                                                101L,
                                                AiProcessingStatus.COMPLETED
                                        )
                                ),
                                PageRequest.of(0, 10),
                                3
                        )
                );

        mockMvc.perform(get(PATH))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.content.length()").value(3))
                .andExpect(jsonPath("$.content[0].id").value(103))
                .andExpect(jsonPath("$.content[0].processingStatus")
                        .value("PENDING"))
                .andExpect(jsonPath(
                        "$.content[0].suggestedCategories.length()")
                        .value(0))
                .andExpect(jsonPath(
                        "$.content[0].duplicateCandidates.length()")
                        .value(0))
                .andExpect(jsonPath("$.content[1].id").value(102))
                .andExpect(jsonPath("$.content[1].processingStatus")
                        .value("FAILED"))
                .andExpect(jsonPath(
                        "$.content[1].suggestedCategories.length()")
                        .value(0))
                .andExpect(jsonPath(
                        "$.content[1].duplicateCandidates.length()")
                        .value(0))
                .andExpect(jsonPath("$.content[2].id").value(101))
                .andExpect(jsonPath("$.content[2].processingStatus")
                        .value("COMPLETED"))
                .andExpect(jsonPath(
                        "$.content[2].suggestedCategories.length()")
                        .value(1))
                .andExpect(jsonPath(
                        "$.content[2].duplicateCandidates.length()")
                        .value(1))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(10))
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.totalPages").value(1))
                .andExpect(jsonPath("$.first").value(true))
                .andExpect(jsonPath("$.last").value(true));

        verify(historyService)
                .findHistory(10L, 0, 10);

        verifyNoInteractions(analysisService);
    }

    @Test
    void customPaginationParametersArePassedToHistoryService()
            throws Exception {

        when(historyService.findHistory(10L, 1, 2))
                .thenReturn(
                        new PageImpl<>(
                                List.of(
                                        analysisItem(
                                                103L,
                                                AiProcessingStatus.FAILED
                                        ),
                                        analysisItem(
                                                102L,
                                                AiProcessingStatus.COMPLETED
                                        )
                                ),
                                PageRequest.of(1, 2),
                                5
                        )
                );

        mockMvc.perform(
                        get(PATH)
                                .param("page", "1")
                                .param("size", "2")
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.content[0].id").value(103))
                .andExpect(jsonPath("$.content[1].id").value(102))
                .andExpect(jsonPath(
                        "$.content[0].purchaseSuggestionId")
                        .value(10))
                .andExpect(jsonPath(
                        "$.content[1].purchaseSuggestionId")
                        .value(10))
                .andExpect(jsonPath("$.page").value(1))
                .andExpect(jsonPath("$.size").value(2))
                .andExpect(jsonPath("$.totalElements").value(5))
                .andExpect(jsonPath("$.totalPages").value(3))
                .andExpect(jsonPath("$.first").value(false))
                .andExpect(jsonPath("$.last").value(false));

        verify(historyService)
                .findHistory(10L, 1, 2);

        verifyNoInteractions(analysisService);
    }

    @Test
    void pageBeyondAvailableHistoryPreservesScopedTotals()
            throws Exception {

        when(historyService.findHistory(10L, 20, 2))
                .thenReturn(
                        new PageImpl<>(
                                List.of(),
                                PageRequest.of(20, 2),
                                5
                        )
                );

        mockMvc.perform(
                        get(PATH)
                                .param("page", "20")
                                .param("size", "2")
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isEmpty())
                .andExpect(jsonPath("$.page").value(20))
                .andExpect(jsonPath("$.size").value(2))
                .andExpect(jsonPath("$.totalElements").value(5))
                .andExpect(jsonPath("$.totalPages").value(3))
                .andExpect(jsonPath("$.first").value(false))
                .andExpect(jsonPath("$.last").value(true));

        verify(historyService)
                .findHistory(10L, 20, 2);

        verifyNoInteractions(analysisService);
    }

    @Test
    void maximumPageSizeCanBeRequested()
            throws Exception {

        when(historyService.findHistory(10L, 0, 100))
                .thenReturn(
                        new PageImpl<>(
                                List.of(
                                        analysisItem(
                                                101L,
                                                AiProcessingStatus.COMPLETED
                                        )
                                ),
                                PageRequest.of(0, 100),
                                1
                        )
                );

        mockMvc.perform(
                        get(PATH)
                                .param("size", "100")
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size").value(100))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.last").value(true));

        verify(historyService)
                .findHistory(10L, 0, 100);

        verifyNoInteractions(analysisService);
    }

    @ParameterizedTest
    @CsvSource({
            "page, -1, -1, 10, Page number cannot be negative.",
            "size, 0, 0, 0, Page size must be between 1 and 100.",
            "size, 101, 0, 101, Page size must be between 1 and 100."
    })
    void invalidPaginationReturnsProblemDetail(
            String parameter,
            String value,
            int page,
            int size,
            String message
    ) throws Exception {

        when(historyService.findHistory(10L, page, size))
                .thenThrow(new IllegalArgumentException(message));

        mockMvc.perform(
                        get(PATH)
                                .param(parameter, value)
                )
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.title")
                        .value("Invalid API request"))
                .andExpect(jsonPath("$.detail").value(message))
                .andExpect(jsonPath("$.instance").value(PATH));

        verify(historyService)
                .findHistory(10L, page, size);

        verifyNoInteractions(analysisService);
    }

    @Test
    void excessivePageOffsetReturnsProblemDetail()
            throws Exception {

        when(historyService.findHistory(
                10L,
                Integer.MAX_VALUE,
                100
        )).thenThrow(
                new IllegalArgumentException(
                        "Page offset exceeds the supported range."
                )
        );

        mockMvc.perform(
                        get(PATH)
                                .param("page", "2147483647")
                                .param("size", "100")
                )
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.detail")
                        .value("Page offset exceeds the supported range."));

        verify(historyService)
                .findHistory(10L, Integer.MAX_VALUE, 100);

        verifyNoInteractions(analysisService);
    }

    @ParameterizedTest
    @CsvSource({
            "page, invalid",
            "size, invalid"
    })
    void malformedPaginationReturnsBadRequest(
            String parameter,
            String value
    ) throws Exception {

        mockMvc.perform(
                        get(PATH)
                                .param(parameter, value)
                )
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(
                historyService,
                analysisService
        );
    }

    @Test
    void queryParametersCannotOverrideParentOrOrdering()
            throws Exception {

        when(historyService.findHistory(10L, 0, 10))
                .thenReturn(
                        new PageImpl<>(
                                List.of(
                                        analysisItem(
                                                101L,
                                                AiProcessingStatus.COMPLETED
                                        )
                                ),
                                PageRequest.of(0, 10),
                                1
                        )
                );

        mockMvc.perform(
                        get(PATH)
                                .param("suggestionId", "999")
                                .param("purchaseSuggestionId", "999")
                                .param("sortBy", "id")
                                .param("ascending", "true")
                                .param("processingStatus", "FAILED")
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath(
                        "$.content[0].purchaseSuggestionId")
                        .value(10))
                .andExpect(jsonPath("$.content[0].processingStatus")
                        .value("COMPLETED"))
                .andExpect(jsonPath("$.totalElements").value(1));

        verify(historyService)
                .findHistory(10L, 0, 10);

        verifyNoMoreInteractions(historyService);
        verifyNoInteractions(analysisService);
    }

    @Test
    void paginatedHistoryPreservesProviderProvenance()
            throws Exception {

        PurchaseSuggestionAnalysisHistoryItem gemini =
                new PurchaseSuggestionAnalysisHistoryItem(
                        103L,
                        10L,
                        AiProcessingStatus.COMPLETED,
                        CREATED_AT,
                        List.of(),
                        List.of(),
                        AiProviderType.GEMINI,
                        "gemini-3.5-flash-lite",
                        "gemini-3.5-flash-lite-test",
                        "acquisition-v1"
                );

        PurchaseSuggestionAnalysisHistoryItem stub =
                new PurchaseSuggestionAnalysisHistoryItem(
                        102L,
                        10L,
                        AiProcessingStatus.FAILED,
                        CREATED_AT,
                        List.of(),
                        List.of(),
                        AiProviderType.STUB,
                        null,
                        null,
                        null
                );

        PurchaseSuggestionAnalysisHistoryItem historical =
                analysisItem(
                        101L,
                        AiProcessingStatus.COMPLETED
                );

        when(historyService.findHistory(10L, 0, 10))
                .thenReturn(
                        new PageImpl<>(
                                List.of(
                                        gemini,
                                        stub,
                                        historical
                                ),
                                PageRequest.of(0, 10),
                                3
                        )
                );

        mockMvc.perform(get(PATH))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(3))
                .andExpect(jsonPath("$.content[0].provider")
                        .value("GEMINI"))
                .andExpect(jsonPath("$.content[0].requestedModel")
                        .value("gemini-3.5-flash-lite"))
                .andExpect(jsonPath("$.content[0].reportedModel")
                        .value("gemini-3.5-flash-lite-test"))
                .andExpect(jsonPath("$.content[0].promptVersion")
                        .value("acquisition-v1"))
                .andExpect(jsonPath("$.content[1].provider")
                        .value("STUB"))
                .andExpect(jsonPath("$.content[1].requestedModel")
                        .value(nullValue()))
                .andExpect(jsonPath("$.content[1].reportedModel")
                        .value(nullValue()))
                .andExpect(jsonPath("$.content[1].promptVersion")
                        .value(nullValue()))
                .andExpect(jsonPath("$.content[2].provider")
                        .value(nullValue()))
                .andExpect(jsonPath("$.content[2].requestedModel")
                        .value(nullValue()))
                .andExpect(jsonPath("$.content[2].reportedModel")
                        .value(nullValue()))
                .andExpect(jsonPath("$.content[2].promptVersion")
                        .value(nullValue()))
                .andExpect(jsonPath("$.totalElements").value(3));

        verifyNoInteractions(analysisService);
    }

    @Test
    void paginatedHistoryExcludesInternalProviderAndAccountData()
            throws Exception {

        when(historyService.findHistory(10L, 0, 10))
                .thenReturn(
                        new PageImpl<>(
                                List.of(
                                        analysisItem(
                                                101L,
                                                AiProcessingStatus.COMPLETED
                                        )
                                ),
                                PageRequest.of(0, 10),
                                1
                        )
                );

        mockMvc.perform(get(PATH))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].length()")
                        .value(10))
                .andExpect(jsonPath("$.content[0].provider")
                        .hasJsonPath())
                .andExpect(jsonPath("$.content[0].requestedModel")
                        .hasJsonPath())
                .andExpect(jsonPath("$.content[0].reportedModel")
                        .hasJsonPath())
                .andExpect(jsonPath("$.content[0].promptVersion")
                        .hasJsonPath())
                .andExpect(jsonPath("$.content[0].output")
                        .doesNotHaveJsonPath())
                .andExpect(jsonPath("$.content[0].rawResponse")
                        .doesNotHaveJsonPath())
                .andExpect(jsonPath("$.content[0].prompt")
                        .doesNotHaveJsonPath())
                .andExpect(jsonPath("$.content[0].apiKey")
                        .doesNotHaveJsonPath())
                .andExpect(jsonPath("$.content[0].exception")
                        .doesNotHaveJsonPath())
                .andExpect(jsonPath("$.content[0].memberEmail")
                        .doesNotHaveJsonPath())
                .andExpect(jsonPath("$.content[0].passwordHash")
                        .doesNotHaveJsonPath())
                .andExpect(jsonPath("$.content[0].confirmation")
                        .doesNotHaveJsonPath())
                .andExpect(jsonPath("$.content[0].systemInstruction")
                        .doesNotHaveJsonPath())
                .andExpect(jsonPath("$.content[0].requestBody")
                        .doesNotHaveJsonPath());

        verifyNoInteractions(analysisService);
    }

    @Test
    void librarianCanRetrieveCompletedAnalysisDetails()
            throws Exception {

        stubDetails(
                101L,
                AiProcessingStatus.COMPLETED
        );

        mockMvc.perform(get(DETAILS_PATH))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(101))
                .andExpect(jsonPath("$.purchaseSuggestionId")
                        .value(10))
                .andExpect(jsonPath("$.processingStatus")
                        .value("COMPLETED"))
                .andExpect(jsonPath("$.createdAt").exists())
                .andExpect(jsonPath("$.suggestedCategories[0].code")
                        .value("TECHNOLOGY_COMPUTING"))
                .andExpect(jsonPath("$.duplicateCandidates[0].titleId")
                        .value(42));

        verify(historyService).findAnalysis(10L, 101L);
        verifyNoInteractions(analysisService);
    }

    @Test
    void librarianCanRetrievePendingAnalysisDetails()
            throws Exception {

        stubDetails(
                101L,
                AiProcessingStatus.PENDING
        );

        mockMvc.perform(get(DETAILS_PATH))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.processingStatus")
                        .value("PENDING"))
                .andExpect(jsonPath("$.suggestedCategories.length()")
                        .value(0))
                .andExpect(jsonPath("$.duplicateCandidates.length()")
                        .value(0));

        verifyNoInteractions(analysisService);
    }

    @Test
    void librarianCanRetrieveFailedAnalysisDetails()
            throws Exception {

        stubDetails(
                101L,
                AiProcessingStatus.FAILED
        );

        mockMvc.perform(get(DETAILS_PATH))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.processingStatus")
                        .value("FAILED"))
                .andExpect(jsonPath("$.suggestedCategories.length()")
                        .value(0))
                .andExpect(jsonPath("$.duplicateCandidates.length()")
                        .value(0));

        verifyNoInteractions(analysisService);
    }

    @Test
    void completedAnalysisCanHaveNoRecommendations()
            throws Exception {

        when(historyService.findAnalysis(10L, 101L))
                .thenReturn(
                        new PurchaseSuggestionAnalysisHistoryItem(
                                101L,
                                10L,
                                AiProcessingStatus.COMPLETED,
                                CREATED_AT,
                                List.of(),
                                List.of()
                        )
                );

        mockMvc.perform(get(DETAILS_PATH))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.processingStatus")
                        .value("COMPLETED"))
                .andExpect(jsonPath("$.suggestedCategories.length()")
                        .value(0))
                .andExpect(jsonPath("$.duplicateCandidates.length()")
                        .value(0));
    }

    @Test
    void analysisResponseExcludesInternalProviderAndAccountData()
            throws Exception {

        stubDetails(
                101L,
                AiProcessingStatus.COMPLETED
        );

        mockMvc.perform(get(DETAILS_PATH))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(10))
                .andExpect(jsonPath("$.provider")
                        .hasJsonPath())
                .andExpect(jsonPath("$.requestedModel")
                        .hasJsonPath())
                .andExpect(jsonPath("$.reportedModel")
                        .hasJsonPath())
                .andExpect(jsonPath("$.promptVersion")
                        .hasJsonPath())
                .andExpect(jsonPath("$.output")
                        .doesNotHaveJsonPath())
                .andExpect(jsonPath("$.rawResponse")
                        .doesNotHaveJsonPath())
                .andExpect(jsonPath("$.prompt")
                        .doesNotHaveJsonPath())
                .andExpect(jsonPath("$.apiKey")
                        .doesNotHaveJsonPath())
                .andExpect(jsonPath("$.exception")
                        .doesNotHaveJsonPath())
                .andExpect(jsonPath("$.memberEmail")
                        .doesNotHaveJsonPath())
                .andExpect(jsonPath("$.passwordHash")
                        .doesNotHaveJsonPath())
                .andExpect(jsonPath("$.confirmation")
                        .doesNotHaveJsonPath())
                .andExpect(jsonPath("$.systemInstruction")
                        .doesNotHaveJsonPath())
                .andExpect(jsonPath("$.requestBody")
                        .doesNotHaveJsonPath());
    }

    @Test
    void historicalRecommendationFallbacksRemainAccessible()
            throws Exception {

        when(historyService.findAnalysis(10L, 101L))
                .thenReturn(
                        new PurchaseSuggestionAnalysisHistoryItem(
                                101L,
                                10L,
                                AiProcessingStatus.COMPLETED,
                                CREATED_AT,
                                List.of(
                                        new CategoryRecommendation(
                                                "TECHNOLOGY",
                                                "TECHNOLOGY",
                                                0.80
                                        )
                                ),
                                List.of(
                                        new DuplicateRecommendation(
                                                42L,
                                                "Catalog title #42",
                                                0.90,
                                                null
                                        )
                                )
                        )
                );

        mockMvc.perform(get(DETAILS_PATH))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.suggestedCategories[0].name")
                        .value("TECHNOLOGY"))
                .andExpect(jsonPath("$.duplicateCandidates[0].title")
                        .value("Catalog title #42"))
                .andExpect(jsonPath("$.duplicateCandidates[0].reason")
                        .value(nullValue()));
    }

    @Test
    void missingSuggestionPreventsAnalysisCreation()
            throws Exception {

        when(analysisService.analyze(10L))
                .thenThrow(
                        new PurchaseSuggestionNotFoundException(10L)
                );

        mockMvc.perform(post(PATH)
                        .with(csrf()))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.title")
                        .value("Purchase suggestion not found"))
                .andExpect(jsonPath("$.instance").value(PATH));

        verifyNoInteractions(historyService);
    }

    @Test
    void missingSuggestionPreventsHistoryRetrieval()
            throws Exception {

        when(historyService.findHistory(10L, 0, 10))
                .thenThrow(
                        new PurchaseSuggestionNotFoundException(10L)
                );

        mockMvc.perform(get(PATH))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.title")
                        .value("Purchase suggestion not found"));

        verifyNoInteractions(analysisService);
    }

    @Test
    void missingParentSuggestionPreventsIndividualAnalysisRetrieval()
            throws Exception {

        when(historyService.findAnalysis(10L, 101L))
                .thenThrow(
                        new PurchaseSuggestionNotFoundException(10L)
                );

        mockMvc.perform(get(DETAILS_PATH))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.title")
                        .value("Purchase suggestion not found"));

        verifyNoInteractions(analysisService);
    }

    @Test
    void missingOrUnassociatedAnalysisReturnsNotFoundProblem()
            throws Exception {

        when(historyService.findAnalysis(10L, 101L))
                .thenThrow(
                        new PurchaseSuggestionAnalysisNotFoundException(
                                10L,
                                101L
                        )
                );

        mockMvc.perform(get(DETAILS_PATH))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.title")
                        .value("AI analysis not found"))
                .andExpect(jsonPath("$.detail")
                        .value(
                                "AI analysis 101 not found for purchase suggestion 10."
                        ))
                .andExpect(jsonPath("$.instance")
                        .value(DETAILS_PATH));

        verifyNoInteractions(analysisService);
    }

    @Test
    void existingPendingAnalysisProducesConflict()
            throws Exception {

        when(analysisService.analyze(10L))
                .thenThrow(
                        new PurchaseSuggestionAnalysisConflictException(
                                "AI analysis is already in progress."
                        )
                );

        mockMvc.perform(post(PATH)
                        .with(csrf()))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.title")
                        .value("AI analysis conflict"))
                .andExpect(jsonPath("$.detail")
                        .value("AI analysis is already in progress."))
                .andExpect(jsonPath("$.instance").value(PATH))
                .andExpect(header().doesNotExist("Location"));

        verifyNoInteractions(historyService);
    }

    @Test
    void finalizedSuggestionProducesAnalysisConflict()
            throws Exception {

        when(analysisService.analyze(10L))
                .thenThrow(
                        new PurchaseSuggestionAnalysisConflictException(
                                "Only pending purchase suggestions can be analyzed."
                        )
                );

        mockMvc.perform(post(PATH)
                        .with(csrf()))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.detail")
                        .value(
                                "Only pending purchase suggestions can be analyzed."
                        ))
                .andExpect(header().doesNotExist("Location"));

        verifyNoInteractions(historyService);
    }

    @Test
    void malformedSuggestionIdentifierPreventsCreation()
            throws Exception {

        mockMvc.perform(
                        post(BASE_PATH + "/invalid/analyses")
                                .with(csrf())
                )
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(
                analysisService,
                historyService
        );
    }

    @Test
    void malformedSuggestionIdentifierPreventsHistoryRetrieval()
            throws Exception {

        mockMvc.perform(
                        get(BASE_PATH + "/invalid/analyses")
                )
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(
                analysisService,
                historyService
        );
    }

    @Test
    void malformedAnalysisIdentifiersPreventIndividualRetrieval()
            throws Exception {

        for (String invalidPath : List.of(
                PATH + "/invalid",
                BASE_PATH + "/invalid/analyses/101"
        )) {
            mockMvc.perform(get(invalidPath))
                    .andExpect(status().isBadRequest())
                    .andExpect(content().contentTypeCompatibleWith(
                            MediaType.APPLICATION_PROBLEM_JSON))
                    .andExpect(jsonPath("$.status").value(400));
        }

        verifyNoInteractions(
                analysisService,
                historyService
        );
    }

    @Test
    void nonPositiveSuggestionIdentifierPreventsCreation()
            throws Exception {

        when(analysisService.analyze(0L))
                .thenThrow(
                        new InvalidPurchaseSuggestionException(
                                "Purchase suggestion ID must be positive."
                        )
                );

        mockMvc.perform(
                        post(BASE_PATH + "/0/analyses")
                                .with(csrf())
                )
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.title")
                        .value("Invalid purchase suggestion data"))
                .andExpect(jsonPath("$.detail")
                        .value("Purchase suggestion ID must be positive."));

        verifyNoInteractions(historyService);
    }

    @Test
    void nonPositiveSuggestionIdentifierPreventsHistoryRetrieval()
            throws Exception {

        when(historyService.findHistory(-1L, 0, 10))
                .thenThrow(
                        new InvalidPurchaseSuggestionException(
                                "Purchase suggestion ID must be positive."
                        )
                );

        mockMvc.perform(
                        get(BASE_PATH + "/-1/analyses")
                )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.detail")
                        .value("Purchase suggestion ID must be positive."));

        verifyNoInteractions(analysisService);
    }

    @Test
    void nonPositiveIdentifiersPreventIndividualRetrieval()
            throws Exception {

        when(historyService.findAnalysis(10L, 0L))
                .thenThrow(
                        new InvalidPurchaseSuggestionException(
                                "AI analysis ID must be positive."
                        )
                );

        when(historyService.findAnalysis(0L, 101L))
                .thenThrow(
                        new InvalidPurchaseSuggestionException(
                                "Purchase suggestion ID must be positive."
                        )
                );

        mockMvc.perform(get(PATH + "/0"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.detail")
                        .value("AI analysis ID must be positive."));

        mockMvc.perform(get(
                        BASE_PATH + "/0/analyses/101"
                ))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.detail")
                        .value("Purchase suggestion ID must be positive."));

        verifyNoInteractions(analysisService);
    }

    @Test
    void analysisCreationWithoutCsrfIsForbidden()
            throws Exception {

        mockMvc.perform(post(PATH))
                .andExpect(status().isForbidden());

        verifyNoInteractions(
                analysisService,
                historyService
        );
    }

    @Test
    void analysisCreationWithInvalidCsrfIsForbidden()
            throws Exception {

        mockMvc.perform(post(PATH)
                        .with(csrf().useInvalidToken()))
                .andExpect(status().isForbidden());

        verifyNoInteractions(
                analysisService,
                historyService
        );
    }

    @Test
    @WithAnonymousUser
    void anonymousVisitorCannotAccessAnyAnalysisEndpoint()
            throws Exception {

        mockMvc.perform(post(PATH)
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));

        mockMvc.perform(get(PATH))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));

        mockMvc.perform(get(DETAILS_PATH))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));

        verifyNoInteractions(
                analysisService,
                historyService
        );
    }

    @Test
    @WithMockUser(roles = "MEMBER")
    void memberCannotAccessAnyAnalysisEndpoint()
            throws Exception {

        mockMvc.perform(post(PATH)
                        .with(csrf()))
                .andExpect(status().isForbidden());

        mockMvc.perform(get(PATH))
                .andExpect(status().isForbidden());

        mockMvc.perform(get(DETAILS_PATH))
                .andExpect(status().isForbidden());

        verifyNoInteractions(
                analysisService,
                historyService
        );
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void administratorCanAccessAllAnalysisEndpoints()
            throws Exception {

        stubCreation(
                101L,
                AiProcessingStatus.COMPLETED
        );

        when(historyService.findHistory(10L, 0, 10))
                .thenReturn(
                        new PageImpl<>(
                                List.of(
                                        analysisItem(
                                                101L,
                                                AiProcessingStatus.COMPLETED
                                        )
                                ),
                                PageRequest.of(0, 10),
                                1
                        )
                );

        mockMvc.perform(post(PATH)
                        .with(csrf().asHeader()))
                .andExpect(status().isCreated());

        mockMvc.perform(get(PATH))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(101))
                .andExpect(jsonPath("$.totalElements").value(1));

        mockMvc.perform(get(DETAILS_PATH))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(101));

        verify(analysisService, times(1)).analyze(10L);

        verify(historyService)
                .findHistory(10L, 0, 10);

        verify(historyService, times(2))
                .findAnalysis(10L, 101L);
    }

    @Test
    void persistedAccountAccessDenialPreventsCreation()
            throws Exception {

        when(analysisService.analyze(10L))
                .thenThrow(
                        new AccessDeniedException(
                                "An active staff role is required."
                        )
                );

        mockMvc.perform(post(PATH)
                        .with(csrf()))
                .andExpect(status().isForbidden());

        verifyNoInteractions(historyService);
    }

    @Test
    void persistedAccountAccessDenialPreventsHistoryRetrieval()
            throws Exception {

        when(historyService.findHistory(10L, 0, 10))
                .thenThrow(
                        new AccessDeniedException(
                                "An active staff role is required."
                        )
                );

        mockMvc.perform(get(PATH))
                .andExpect(status().isForbidden());

        verifyNoInteractions(analysisService);
    }

    @Test
    void persistedAccountAccessDenialPreventsIndividualRetrieval()
            throws Exception {

        when(historyService.findAnalysis(10L, 101L))
                .thenThrow(
                        new AccessDeniedException(
                                "An active staff role is required."
                        )
                );

        mockMvc.perform(get(DETAILS_PATH))
                .andExpect(status().isForbidden());

        verifyNoInteractions(analysisService);
    }

    @Test
    void accountAccessIsRecheckedBeforeReturningCreatedAnalysis()
            throws Exception {

        when(analysisService.analyze(10L))
                .thenReturn(
                        new PurchaseSuggestionAnalysisResult(
                                101L,
                                10L,
                                AiProcessingStatus.COMPLETED,
                                CREATED_AT,
                                null
                        )
                );

        when(historyService.findAnalysis(10L, 101L))
                .thenThrow(
                        new AccessDeniedException(
                                "An active staff role is required."
                        )
                );

        mockMvc.perform(post(PATH)
                        .with(csrf()))
                .andExpect(status().isForbidden())
                .andExpect(header().doesNotExist("Location"));

        verify(analysisService, times(1)).analyze(10L);
        verify(historyService).findAnalysis(10L, 101L);
    }

    private void stubCreation(
            Long analysisId,
            AiProcessingStatus processingStatus
    ) {
        when(analysisService.analyze(10L))
                .thenReturn(
                        new PurchaseSuggestionAnalysisResult(
                                analysisId,
                                10L,
                                processingStatus,
                                CREATED_AT,
                                null
                        )
                );

        stubDetails(
                analysisId,
                processingStatus
        );
    }

    private void stubDetails(
            Long analysisId,
            AiProcessingStatus processingStatus
    ) {
        when(historyService.findAnalysis(10L, analysisId))
                .thenReturn(
                        analysisItem(
                                analysisId,
                                processingStatus
                        )
                );
    }

    private PurchaseSuggestionAnalysisHistoryItem analysisItem(
            Long analysisId,
            AiProcessingStatus processingStatus
    ) {
        List<CategoryRecommendation> categories =
                List.of();

        List<DuplicateRecommendation> duplicates =
                List.of();

        if (processingStatus
                == AiProcessingStatus.COMPLETED) {

            categories = List.of(
                    new CategoryRecommendation(
                            "TECHNOLOGY_COMPUTING",
                            "Technology & Computing",
                            0.90
                    )
            );

            duplicates = List.of(
                    new DuplicateRecommendation(
                            42L,
                            "Clean Code",
                            0.95,
                            "Matching title and subject."
                    )
            );
        }

        return new PurchaseSuggestionAnalysisHistoryItem(
                analysisId,
                10L,
                processingStatus,
                CREATED_AT,
                categories,
                duplicates
        );
    }
}