package hr.algebra.librarylendingsystem;

import hr.algebra.librarylendingsystem.domain.PurchaseSuggestionStatus;
import hr.algebra.librarylendingsystem.security.WebSecurityConfig;
import hr.algebra.librarylendingsystem.service.PurchaseSuggestionService;
import hr.algebra.librarylendingsystem.service.dto.PurchaseSuggestionCommand;
import hr.algebra.librarylendingsystem.service.dto.PurchaseSuggestionHistoryItem;
import hr.algebra.librarylendingsystem.service.dto.PurchaseSuggestionSubmission;
import hr.algebra.librarylendingsystem.service.exception.InvalidPurchaseSuggestionException;
import hr.algebra.librarylendingsystem.service.exception.PurchaseSuggestionNotFoundException;
import hr.algebra.librarylendingsystem.web.api.ApiExceptionHandler;
import hr.algebra.librarylendingsystem.web.api.MemberPurchaseSuggestionApiController;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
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

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(MemberPurchaseSuggestionApiController.class)
@Import({
        WebSecurityConfig.class,
        ApiExceptionHandler.class
})
@WithMockUser(
        username = "member@library.test",
        roles = "MEMBER"
)
class MemberPurchaseSuggestionApiControllerTests {

    private static final String PATH =
            "/api/v1/member/purchase-suggestions";

    private static final String DETAILS_PATH =
            PATH + "/10";

    private static final OffsetDateTime SUBMITTED_AT =
            OffsetDateTime.parse("2026-12-22T10:00:00Z");

    private static final OffsetDateTime REVIEWED_AT =
            OffsetDateTime.parse("2026-12-22T12:00:00Z");

    private static final String VALID_REQUEST = """
            {
                "suggestedTitle": "Clean Code",
                "description": "A useful addition to the library."
            }
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PurchaseSuggestionService purchaseSuggestionService;

    @Test
    void memberCanSubmitPurchaseSuggestion() throws Exception {
        when(purchaseSuggestionService.submit(any()))
                .thenReturn(submission());

        mockMvc.perform(post(PATH)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_REQUEST))
                .andExpect(status().isCreated())
                .andExpect(header().string(
                        "Location", DETAILS_PATH))
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.suggestedTitle")
                        .value("Clean Code"))
                .andExpect(jsonPath("$.description")
                        .value("A useful addition to the library."))
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.submittedAt").exists())
                .andExpect(jsonPath("$.reviewedAt").value(nullValue()))
                .andExpect(jsonPath("$.reviewNotes").value(nullValue()));

        verify(purchaseSuggestionService).submit(
                new PurchaseSuggestionCommand(
                        "Clean Code",
                        "A useful addition to the library."
                )
        );
    }

    @Test
    void submissionNormalizesWhitespaceBeforeMappingCommand()
            throws Exception {

        when(purchaseSuggestionService.submit(any()))
                .thenReturn(submission());

        mockMvc.perform(post(PATH)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "suggestedTitle": "  Clean Code  ",
                                    "description": "  A useful addition to the library.  "
                                }
                                """))
                .andExpect(status().isCreated());

        verify(purchaseSuggestionService).submit(
                new PurchaseSuggestionCommand(
                        "Clean Code",
                        "A useful addition to the library."
                )
        );
    }

    @Test
    void creationLocationPointsToIndividualRetrievalEndpoint()
            throws Exception {

        when(purchaseSuggestionService.submit(any()))
                .thenReturn(submission());

        when(purchaseSuggestionService.findMySuggestion(10L))
                .thenReturn(pendingSuggestion(10L));

        MvcResult created = mockMvc.perform(post(PATH)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_REQUEST))
                .andExpect(status().isCreated())
                .andExpect(header().string(
                        "Location", DETAILS_PATH))
                .andReturn();

        String location = created.getResponse()
                .getHeader("Location");

        mockMvc.perform(get(location))
                .andExpect(status().isOk())
                .andExpect(content().json(
                        created.getResponse().getContentAsString()
                ));

        verify(purchaseSuggestionService).findMySuggestion(10L);
    }

    @Test
    void memberCanRetrievePersonalSuggestionHistory()
            throws Exception {

        when(purchaseSuggestionService.findMySuggestions(0, 10))
                .thenReturn(
                        new PageImpl<>(
                                List.of(
                                        pendingSuggestion(12L),
                                        reviewedSuggestion(
                                                11L,
                                                PurchaseSuggestionStatus.APPROVED,
                                                "Approved for acquisition."
                                        ),
                                        reviewedSuggestion(
                                                10L,
                                                PurchaseSuggestionStatus.REJECTED,
                                                "Already represented in the collection."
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
                .andExpect(jsonPath("$.content[0].id").value(12))
                .andExpect(jsonPath("$.content[0].status")
                        .value("PENDING"))
                .andExpect(jsonPath("$.content[1].id").value(11))
                .andExpect(jsonPath("$.content[1].status")
                        .value("APPROVED"))
                .andExpect(jsonPath("$.content[1].reviewNotes")
                        .value("Approved for acquisition."))
                .andExpect(jsonPath("$.content[2].id").value(10))
                .andExpect(jsonPath("$.content[2].status")
                        .value("REJECTED"))
                .andExpect(jsonPath("$.content[2].reviewNotes")
                        .value("Already represented in the collection."))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(10))
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.totalPages").value(1))
                .andExpect(jsonPath("$.first").value(true))
                .andExpect(jsonPath("$.last").value(true));

        verify(purchaseSuggestionService)
                .findMySuggestions(0, 10);
    }

    @Test
    void emptyHistoryReturnsEmptyPaginatedResponse()
            throws Exception {

        when(purchaseSuggestionService.findMySuggestions(0, 10))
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

        verify(purchaseSuggestionService)
                .findMySuggestions(0, 10);
    }

    @Test
    void customPaginationParametersArePassedToService()
            throws Exception {

        when(purchaseSuggestionService.findMySuggestions(1, 2))
                .thenReturn(
                        new PageImpl<>(
                                List.of(
                                        pendingSuggestion(12L),
                                        pendingSuggestion(11L)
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
                .andExpect(jsonPath("$.content[0].id").value(12))
                .andExpect(jsonPath("$.content[1].id").value(11))
                .andExpect(jsonPath("$.page").value(1))
                .andExpect(jsonPath("$.size").value(2))
                .andExpect(jsonPath("$.totalElements").value(5))
                .andExpect(jsonPath("$.totalPages").value(3))
                .andExpect(jsonPath("$.first").value(false))
                .andExpect(jsonPath("$.last").value(false));

        verify(purchaseSuggestionService)
                .findMySuggestions(1, 2);
    }

    @Test
    void pageBeyondAvailableHistoryPreservesTotals()
            throws Exception {

        when(purchaseSuggestionService.findMySuggestions(20, 2))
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

        verify(purchaseSuggestionService)
                .findMySuggestions(20, 2);
    }

    @Test
    void maximumPageSizeCanBeRequested()
            throws Exception {

        when(purchaseSuggestionService.findMySuggestions(0, 100))
                .thenReturn(
                        new PageImpl<>(
                                List.of(pendingSuggestion(10L)),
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

        verify(purchaseSuggestionService)
                .findMySuggestions(0, 100);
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

        when(purchaseSuggestionService.findMySuggestions(page, size))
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

        verify(purchaseSuggestionService)
                .findMySuggestions(page, size);
    }

    @Test
    void excessivePageOffsetReturnsProblemDetail()
            throws Exception {

        when(purchaseSuggestionService.findMySuggestions(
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

        verify(purchaseSuggestionService)
                .findMySuggestions(Integer.MAX_VALUE, 100);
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

        verifyNoInteractions(purchaseSuggestionService);
    }

    @Test
    void queryParametersCannotOverrideMemberIdentityOrOrdering()
            throws Exception {

        when(purchaseSuggestionService.findMySuggestions(0, 10))
                .thenReturn(
                        new PageImpl<>(
                                List.of(pendingSuggestion(10L)),
                                PageRequest.of(0, 10),
                                1
                        )
                );

        mockMvc.perform(
                        get(PATH)
                                .param("memberId", "999")
                                .param("sortBy", "suggestedTitle")
                                .param("ascending", "true")
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(10))
                .andExpect(jsonPath("$.totalElements").value(1));

        verify(purchaseSuggestionService)
                .findMySuggestions(0, 10);

        verifyNoMoreInteractions(purchaseSuggestionService);
    }

    @Test
    void paginatedHistoryExcludesStaffOnlyInformation()
            throws Exception {

        when(purchaseSuggestionService.findMySuggestions(0, 10))
                .thenReturn(
                        new PageImpl<>(
                                List.of(
                                        reviewedSuggestion(
                                                10L,
                                                PurchaseSuggestionStatus.APPROVED,
                                                "Approved."
                                        )
                                ),
                                PageRequest.of(0, 10),
                                1
                        )
                );

        mockMvc.perform(get(PATH))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(10))
                .andExpect(jsonPath("$.content[0].reviewNotes")
                        .value("Approved."))
                .andExpect(jsonPath("$.content[0].memberId")
                        .doesNotHaveJsonPath())
                .andExpect(jsonPath("$.content[0].memberEmail")
                        .doesNotHaveJsonPath())
                .andExpect(jsonPath("$.content[0].reviewedById")
                        .doesNotHaveJsonPath())
                .andExpect(jsonPath("$.content[0].reviewedByEmail")
                        .doesNotHaveJsonPath())
                .andExpect(jsonPath("$.content[0].reviewedAiResultId")
                        .doesNotHaveJsonPath())
                .andExpect(jsonPath("$.content[0].confirmation")
                        .doesNotHaveJsonPath())
                .andExpect(jsonPath("$.content[0].confirmedCategories")
                        .doesNotHaveJsonPath())
                .andExpect(jsonPath("$.content[0].confirmedDuplicates")
                        .doesNotHaveJsonPath())
                .andExpect(jsonPath("$.content[0].analysisHistory")
                        .doesNotHaveJsonPath())
                .andExpect(jsonPath("$.content[0].passwordHash")
                        .doesNotHaveJsonPath());
    }

    @Test
    void memberCanRetrieveOwnPendingSuggestion()
            throws Exception {

        when(purchaseSuggestionService.findMySuggestion(10L))
                .thenReturn(pendingSuggestion(10L));

        mockMvc.perform(get(DETAILS_PATH))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.suggestedTitle")
                        .value("Clean Code"))
                .andExpect(jsonPath("$.description")
                        .value("A useful addition to the library."))
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.submittedAt").exists())
                .andExpect(jsonPath("$.reviewedAt").value(nullValue()))
                .andExpect(jsonPath("$.reviewNotes").value(nullValue()));

        verify(purchaseSuggestionService).findMySuggestion(10L);
    }

    @Test
    void memberCanRetrieveOwnApprovedSuggestion()
            throws Exception {

        when(purchaseSuggestionService.findMySuggestion(10L))
                .thenReturn(reviewedSuggestion(
                        10L,
                        PurchaseSuggestionStatus.APPROVED,
                        "Relevant addition to the collection."
                ));

        mockMvc.perform(get(DETAILS_PATH))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"))
                .andExpect(jsonPath("$.reviewedAt").exists())
                .andExpect(jsonPath("$.reviewNotes")
                        .value("Relevant addition to the collection."));
    }

    @Test
    void memberCanRetrieveOwnRejectedSuggestion()
            throws Exception {

        when(purchaseSuggestionService.findMySuggestion(10L))
                .thenReturn(reviewedSuggestion(
                        10L,
                        PurchaseSuggestionStatus.REJECTED,
                        "Already available in the catalog."
                ));

        mockMvc.perform(get(DETAILS_PATH))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REJECTED"))
                .andExpect(jsonPath("$.reviewedAt").exists())
                .andExpect(jsonPath("$.reviewNotes")
                        .value("Already available in the catalog."));
    }

    @Test
    void memberResponsesExcludeStaffOnlyInformation()
            throws Exception {

        when(purchaseSuggestionService.findMySuggestion(10L))
                .thenReturn(reviewedSuggestion(
                        10L,
                        PurchaseSuggestionStatus.APPROVED,
                        "Approved."
                ));

        mockMvc.perform(get(DETAILS_PATH))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.memberId").doesNotHaveJsonPath())
                .andExpect(jsonPath("$.memberEmail").doesNotHaveJsonPath())
                .andExpect(jsonPath("$.reviewedById").doesNotHaveJsonPath())
                .andExpect(jsonPath("$.reviewedByEmail").doesNotHaveJsonPath())
                .andExpect(jsonPath("$.reviewedAiResultId").doesNotHaveJsonPath())
                .andExpect(jsonPath("$.confirmation").doesNotHaveJsonPath())
                .andExpect(jsonPath("$.confirmedCategories").doesNotHaveJsonPath())
                .andExpect(jsonPath("$.confirmedDuplicates").doesNotHaveJsonPath())
                .andExpect(jsonPath("$.analysisHistory").doesNotHaveJsonPath())
                .andExpect(jsonPath("$.passwordHash").doesNotHaveJsonPath());
    }

    @Test
    void missingOrUnownedSuggestionReturnsNotFoundProblem()
            throws Exception {

        when(purchaseSuggestionService.findMySuggestion(999L))
                .thenThrow(new PurchaseSuggestionNotFoundException(999L));

        mockMvc.perform(get(PATH + "/999"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.title")
                        .value("Purchase suggestion not found"))
                .andExpect(jsonPath("$.detail")
                        .value("Purchase suggestion not found: 999"))
                .andExpect(jsonPath("$.instance")
                        .value(PATH + "/999"));
    }

    @Test
    void malformedSuggestionIdentifierReturnsBadRequest()
            throws Exception {

        mockMvc.perform(get(PATH + "/invalid"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(purchaseSuggestionService);
    }

    @Test
    void nonPositiveSuggestionIdentifierReturnsBadRequest()
            throws Exception {

        when(purchaseSuggestionService.findMySuggestion(0L))
                .thenThrow(new InvalidPurchaseSuggestionException(
                        "Purchase suggestion ID must be positive."
                ));

        mockMvc.perform(get(PATH + "/0"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.title")
                        .value("Invalid purchase suggestion data"))
                .andExpect(jsonPath("$.detail")
                        .value("Purchase suggestion ID must be positive."));
    }

    @Test
    void missingTitleProducesValidationProblem()
            throws Exception {

        mockMvc.perform(post(PATH)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "description": "A valid description."
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.title")
                        .value("Invalid purchase suggestion data"))
                .andExpect(jsonPath("$.detail")
                        .value("Request validation failed."))
                .andExpect(jsonPath("$.errors[*].field",
                        hasItem("suggestedTitle")))
                .andExpect(jsonPath("$.errors[*].message",
                        hasItem("Suggested title is required.")));

        verifyNoInteractions(purchaseSuggestionService);
    }

    @Test
    void blankDescriptionProducesValidationProblem()
            throws Exception {

        mockMvc.perform(post(PATH)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "suggestedTitle": "Clean Code",
                                    "description": "   "
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[*].field",
                        hasItem("description")))
                .andExpect(jsonPath("$.errors[*].message",
                        hasItem("Description is required.")));

        verifyNoInteractions(purchaseSuggestionService);
    }

    @Test
    void oversizedTitleProducesValidationProblem()
            throws Exception {

        String request = """
                {
                    "suggestedTitle": "%s",
                    "description": "A valid description."
                }
                """.formatted("A".repeat(256));

        mockMvc.perform(post(PATH)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[*].field",
                        hasItem("suggestedTitle")))
                .andExpect(jsonPath("$.errors[*].message",
                        hasItem("Suggested title must not exceed 255 characters.")));

        verifyNoInteractions(purchaseSuggestionService);
    }

    @Test
    void oversizedDescriptionProducesValidationProblem()
            throws Exception {

        String request = """
                {
                    "suggestedTitle": "Clean Code",
                    "description": "%s"
                }
                """.formatted("A".repeat(4001));

        mockMvc.perform(post(PATH)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[*].field",
                        hasItem("description")))
                .andExpect(jsonPath("$.errors[*].message",
                        hasItem("Description must not exceed 4000 characters.")));

        verifyNoInteractions(purchaseSuggestionService);
    }

    @Test
    void malformedJsonProducesBadRequestProblem()
            throws Exception {

        mockMvc.perform(post(PATH)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(purchaseSuggestionService);
    }

    @Test
    void missingRequestBodyProducesBadRequest()
            throws Exception {

        mockMvc.perform(post(PATH)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_PROBLEM_JSON));

        verifyNoInteractions(purchaseSuggestionService);
    }

    @Test
    void unsupportedContentTypeIsRejected()
            throws Exception {

        mockMvc.perform(post(PATH)
                        .with(csrf())
                        .contentType(MediaType.TEXT_PLAIN)
                        .content("Clean Code"))
                .andExpect(status().isUnsupportedMediaType());

        verifyNoInteractions(purchaseSuggestionService);
    }

    @Test
    void serviceValidationFailureProducesBadRequestProblem()
            throws Exception {

        when(purchaseSuggestionService.submit(any()))
                .thenThrow(new InvalidPurchaseSuggestionException(
                        "Invalid purchase suggestion details."
                ));

        mockMvc.perform(post(PATH)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_REQUEST))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.title")
                        .value("Invalid purchase suggestion data"))
                .andExpect(jsonPath("$.detail")
                        .value("Invalid purchase suggestion details."));
    }

    @Test
    void submissionWithoutCsrfIsForbidden()
            throws Exception {

        mockMvc.perform(post(PATH)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_REQUEST))
                .andExpect(status().isForbidden());

        verifyNoInteractions(purchaseSuggestionService);
    }

    @Test
    void submissionWithInvalidCsrfIsForbidden()
            throws Exception {

        mockMvc.perform(post(PATH)
                        .with(csrf().useInvalidToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_REQUEST))
                .andExpect(status().isForbidden());

        verifyNoInteractions(purchaseSuggestionService);
    }

    @Test
    @WithAnonymousUser
    void anonymousVisitorCannotSubmitSuggestion()
            throws Exception {

        mockMvc.perform(post(PATH)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_REQUEST))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));

        verifyNoInteractions(purchaseSuggestionService);
    }

    @Test
    @WithAnonymousUser
    void anonymousVisitorCannotRetrieveHistory()
            throws Exception {

        mockMvc.perform(get(PATH))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));

        verifyNoInteractions(purchaseSuggestionService);
    }

    @Test
    @WithAnonymousUser
    void anonymousVisitorCannotRetrieveIndividualSuggestion()
            throws Exception {

        mockMvc.perform(get(DETAILS_PATH))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));

        verifyNoInteractions(purchaseSuggestionService);
    }

    @Test
    @WithMockUser(roles = "LIBRARIAN")
    void librarianWithoutMemberRoleCannotSubmitSuggestion()
            throws Exception {

        mockMvc.perform(post(PATH)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_REQUEST))
                .andExpect(status().isForbidden());

        verifyNoInteractions(purchaseSuggestionService);
    }

    @Test
    @WithMockUser(roles = "LIBRARIAN")
    void librarianWithoutMemberRoleCannotRetrieveHistory()
            throws Exception {

        mockMvc.perform(get(PATH))
                .andExpect(status().isForbidden());

        verifyNoInteractions(purchaseSuggestionService);
    }

    @Test
    @WithMockUser(roles = "LIBRARIAN")
    void librarianWithoutMemberRoleCannotRetrieveIndividualSuggestion()
            throws Exception {

        mockMvc.perform(get(DETAILS_PATH))
                .andExpect(status().isForbidden());

        verifyNoInteractions(purchaseSuggestionService);
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void administratorWithoutMemberRoleCannotSubmitSuggestion()
            throws Exception {

        mockMvc.perform(post(PATH)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_REQUEST))
                .andExpect(status().isForbidden());

        verifyNoInteractions(purchaseSuggestionService);
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void administratorWithoutMemberRoleCannotRetrieveHistory()
            throws Exception {

        mockMvc.perform(get(PATH))
                .andExpect(status().isForbidden());

        verifyNoInteractions(purchaseSuggestionService);
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void administratorWithoutMemberRoleCannotRetrieveIndividualSuggestion()
            throws Exception {

        mockMvc.perform(get(DETAILS_PATH))
                .andExpect(status().isForbidden());

        verifyNoInteractions(purchaseSuggestionService);
    }

    @Test
    void persistedAccountAccessDenialPreventsSubmission()
            throws Exception {

        when(purchaseSuggestionService.submit(any()))
                .thenThrow(new AccessDeniedException(
                        "The authenticated member account is unavailable."
                ));

        mockMvc.perform(post(PATH)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_REQUEST))
                .andExpect(status().isForbidden());
    }

    @Test
    void persistedAccountAccessDenialPreventsHistoryRetrieval()
            throws Exception {

        when(purchaseSuggestionService.findMySuggestions(0, 10))
                .thenThrow(new AccessDeniedException(
                        "The authenticated member account is unavailable."
                ));

        mockMvc.perform(get(PATH))
                .andExpect(status().isForbidden());
    }

    @Test
    void persistedAccountAccessDenialPreventsIndividualRetrieval()
            throws Exception {

        when(purchaseSuggestionService.findMySuggestion(10L))
                .thenThrow(new AccessDeniedException(
                        "The authenticated member account is unavailable."
                ));

        mockMvc.perform(get(DETAILS_PATH))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = {"MEMBER", "LIBRARIAN"})
    void memberWithAdditionalStaffRoleCanRetrieveHistory()
            throws Exception {

        when(purchaseSuggestionService.findMySuggestions(0, 10))
                .thenReturn(
                        Page.empty(PageRequest.of(0, 10))
                );

        mockMvc.perform(get(PATH))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isEmpty())
                .andExpect(jsonPath("$.totalElements").value(0));

        verify(purchaseSuggestionService)
                .findMySuggestions(0, 10);
    }

    private PurchaseSuggestionSubmission submission() {
        return new PurchaseSuggestionSubmission(
                10L,
                "Clean Code",
                "A useful addition to the library.",
                PurchaseSuggestionStatus.PENDING,
                SUBMITTED_AT
        );
    }

    private PurchaseSuggestionHistoryItem pendingSuggestion(
            Long id
    ) {
        return new PurchaseSuggestionHistoryItem(
                id,
                "Clean Code",
                "A useful addition to the library.",
                PurchaseSuggestionStatus.PENDING,
                SUBMITTED_AT,
                null,
                null
        );
    }

    private PurchaseSuggestionHistoryItem reviewedSuggestion(
            Long id,
            PurchaseSuggestionStatus status,
            String notes
    ) {
        return new PurchaseSuggestionHistoryItem(
                id,
                "Clean Code",
                "A useful addition to the library.",
                status,
                SUBMITTED_AT,
                REVIEWED_AT,
                notes
        );
    }
}