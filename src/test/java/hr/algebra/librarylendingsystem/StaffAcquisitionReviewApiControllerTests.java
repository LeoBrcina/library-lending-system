package hr.algebra.librarylendingsystem;

import hr.algebra.librarylendingsystem.domain.PurchaseSuggestionStatus;
import hr.algebra.librarylendingsystem.security.WebSecurityConfig;
import hr.algebra.librarylendingsystem.service.PurchaseSuggestionService;
import hr.algebra.librarylendingsystem.service.dto.PurchaseSuggestionReviewCommand;
import hr.algebra.librarylendingsystem.service.dto.PurchaseSuggestionReviewDetails;
import hr.algebra.librarylendingsystem.service.dto.PurchaseSuggestionReviewDetails.ConfirmationDetails;
import hr.algebra.librarylendingsystem.service.dto.PurchaseSuggestionReviewDetails.ConfirmedCategory;
import hr.algebra.librarylendingsystem.service.dto.PurchaseSuggestionReviewDetails.ConfirmedDuplicate;
import hr.algebra.librarylendingsystem.service.exception.InvalidPurchaseSuggestionConfirmationException;
import hr.algebra.librarylendingsystem.service.exception.InvalidPurchaseSuggestionException;
import hr.algebra.librarylendingsystem.service.exception.PurchaseSuggestionNotFoundException;
import hr.algebra.librarylendingsystem.service.exception.PurchaseSuggestionReviewConflictException;
import hr.algebra.librarylendingsystem.web.api.ApiExceptionHandler;
import hr.algebra.librarylendingsystem.web.api.StaffAcquisitionReviewApiController;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.test.context.support.WithAnonymousUser;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.time.OffsetDateTime;
import java.util.List;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(StaffAcquisitionReviewApiController.class)
@Import({
        WebSecurityConfig.class,
        ApiExceptionHandler.class
})
@WithMockUser(
        username = "librarian@library.test",
        roles = "LIBRARIAN"
)
class StaffAcquisitionReviewApiControllerTests {

    private static final String BASE_PATH =
            "/api/v1/staff/acquisitions";

    private static final String PATH =
            BASE_PATH + "/10/review";

    private static final OffsetDateTime SUBMITTED_AT =
            OffsetDateTime.parse("2026-12-22T10:00:00Z");

    private static final OffsetDateTime REVIEWED_AT =
            OffsetDateTime.parse("2026-12-22T12:00:00Z");

    private static final String MANUAL_REQUEST = """
            {
                "decision": "APPROVED",
                "reviewNotes": "Approved manually.",
                "confirmedCategoryCodes": [],
                "confirmedDuplicateTitleIds": []
            }
            """;

    private static final String AI_REQUEST = """
            {
                "decision": "APPROVED",
                "reviewNotes": "Additional copies would be useful.",
                "reviewedAiResultId": 101,
                "confirmedCategoryCodes": ["TECHNOLOGY_COMPUTING"],
                "confirmedDuplicateTitleIds": [42]
            }
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PurchaseSuggestionService purchaseSuggestionService;

    @Test
    void librarianCanApproveWithExplicitManualConfirmation()
            throws Exception {

        PurchaseSuggestionReviewCommand expectedCommand =
                new PurchaseSuggestionReviewCommand(
                        PurchaseSuggestionStatus.APPROVED,
                        "Approved manually.",
                        null,
                        List.of(),
                        List.of()
                );

        when(purchaseSuggestionService.review(
                10L,
                expectedCommand
        )).thenReturn(
                reviewedSuggestion(
                        PurchaseSuggestionStatus.APPROVED,
                        "Approved manually.",
                        emptyManualConfirmation()
                )
        );

        submit(MANUAL_REQUEST)
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON))
                .andExpect(header().doesNotExist("Location"))
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.memberId").value(100))
                .andExpect(jsonPath("$.memberEmail")
                        .value("member@library.test"))
                .andExpect(jsonPath("$.suggestedTitle")
                        .value("Clean Code"))
                .andExpect(jsonPath("$.status").value("APPROVED"))
                .andExpect(jsonPath("$.submittedAt").exists())
                .andExpect(jsonPath("$.reviewedAt").exists())
                .andExpect(jsonPath("$.reviewedById").value(200))
                .andExpect(jsonPath("$.reviewedByEmail")
                        .value("librarian@library.test"))
                .andExpect(jsonPath("$.reviewNotes")
                        .value("Approved manually."))
                .andExpect(jsonPath("$.confirmation").isMap())
                .andExpect(jsonPath(
                        "$.confirmation.reviewedAiResultId")
                        .value(nullValue()))
                .andExpect(jsonPath(
                        "$.confirmation.confirmedCategories.length()")
                        .value(0))
                .andExpect(jsonPath(
                        "$.confirmation.confirmedDuplicates.length()")
                        .value(0));

        verify(purchaseSuggestionService).review(
                10L,
                expectedCommand
        );

        verifyNoMoreInteractions(
                purchaseSuggestionService
        );
    }

    @Test
    void librarianCanRejectWithIndependentManualSelections()
            throws Exception {

        PurchaseSuggestionReviewCommand expectedCommand =
                new PurchaseSuggestionReviewCommand(
                        PurchaseSuggestionStatus.REJECTED,
                        "Already represented in the collection.",
                        null,
                        List.of("TECHNOLOGY_COMPUTING"),
                        List.of(42L)
                );

        when(purchaseSuggestionService.review(
                10L,
                expectedCommand
        )).thenReturn(
                reviewedSuggestion(
                        PurchaseSuggestionStatus.REJECTED,
                        "Already represented in the collection.",
                        populatedConfirmation(null)
                )
        );

        submit("""
                {
                    "decision": "REJECTED",
                    "reviewNotes": "Already represented in the collection.",
                    "reviewedAiResultId": null,
                    "confirmedCategoryCodes": ["TECHNOLOGY_COMPUTING"],
                    "confirmedDuplicateTitleIds": [42]
                }
                """)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REJECTED"))
                .andExpect(jsonPath(
                        "$.confirmation.reviewedAiResultId")
                        .value(nullValue()))
                .andExpect(jsonPath(
                        "$.confirmation.confirmedCategories[0].code")
                        .value("TECHNOLOGY_COMPUTING"))
                .andExpect(jsonPath(
                        "$.confirmation.confirmedDuplicates[0].titleId")
                        .value(42));

        verify(purchaseSuggestionService).review(
                10L,
                expectedCommand
        );
    }

    @Test
    void librarianCanApproveWithAiAssistedConfirmation()
            throws Exception {

        PurchaseSuggestionReviewCommand expectedCommand =
                new PurchaseSuggestionReviewCommand(
                        PurchaseSuggestionStatus.APPROVED,
                        "Additional copies would be useful.",
                        101L,
                        List.of("TECHNOLOGY_COMPUTING"),
                        List.of(42L)
                );

        when(purchaseSuggestionService.review(
                10L,
                expectedCommand
        )).thenReturn(
                reviewedSuggestion(
                        PurchaseSuggestionStatus.APPROVED,
                        "Additional copies would be useful.",
                        populatedConfirmation(101L)
                )
        );

        submit(AI_REQUEST)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"))
                .andExpect(jsonPath(
                        "$.confirmation.reviewedAiResultId")
                        .value(101))
                .andExpect(jsonPath(
                        "$.confirmation.confirmedCategories.length()")
                        .value(1))
                .andExpect(jsonPath(
                        "$.confirmation.confirmedCategories[0].code")
                        .value("TECHNOLOGY_COMPUTING"))
                .andExpect(jsonPath(
                        "$.confirmation.confirmedCategories[0].name")
                        .value("Technology & Computing"))
                .andExpect(jsonPath(
                        "$.confirmation.confirmedDuplicates.length()")
                        .value(1))
                .andExpect(jsonPath(
                        "$.confirmation.confirmedDuplicates[0].titleId")
                        .value(42))
                .andExpect(jsonPath(
                        "$.confirmation.confirmedDuplicates[0].title")
                        .value("Existing Catalog Title"));

        verify(purchaseSuggestionService).review(
                10L,
                expectedCommand
        );
    }

    @Test
    void reviewerCanDismissAllAiRecommendations()
            throws Exception {

        PurchaseSuggestionReviewCommand expectedCommand =
                new PurchaseSuggestionReviewCommand(
                        PurchaseSuggestionStatus.REJECTED,
                        null,
                        101L,
                        List.of(),
                        List.of()
                );

        when(purchaseSuggestionService.review(
                10L,
                expectedCommand
        )).thenReturn(
                reviewedSuggestion(
                        PurchaseSuggestionStatus.REJECTED,
                        null,
                        new ConfirmationDetails(
                                101L,
                                List.of(),
                                List.of()
                        )
                )
        );

        submit("""
                {
                    "decision": "REJECTED",
                    "reviewedAiResultId": 101,
                    "confirmedCategoryCodes": [],
                    "confirmedDuplicateTitleIds": []
                }
                """)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REJECTED"))
                .andExpect(jsonPath("$.reviewNotes")
                        .value(nullValue()))
                .andExpect(jsonPath(
                        "$.confirmation.reviewedAiResultId")
                        .value(101))
                .andExpect(jsonPath(
                        "$.confirmation.confirmedCategories.length()")
                        .value(0))
                .andExpect(jsonPath(
                        "$.confirmation.confirmedDuplicates.length()")
                        .value(0));

        verify(purchaseSuggestionService).review(
                10L,
                expectedCommand
        );
    }

    @Test
    void reviewRequestNormalizesTextBeforeMappingCommand()
            throws Exception {

        PurchaseSuggestionReviewCommand expectedCommand =
                new PurchaseSuggestionReviewCommand(
                        PurchaseSuggestionStatus.APPROVED,
                        "Approved after review.",
                        null,
                        List.of("TECHNOLOGY_COMPUTING"),
                        List.of()
                );

        when(purchaseSuggestionService.review(
                10L,
                expectedCommand
        )).thenReturn(
                reviewedSuggestion(
                        PurchaseSuggestionStatus.APPROVED,
                        "Approved after review.",
                        new ConfirmationDetails(
                                null,
                                List.of(
                                        new ConfirmedCategory(
                                                "TECHNOLOGY_COMPUTING",
                                                "Technology & Computing"
                                        )
                                ),
                                List.of()
                        )
                )
        );

        submit("""
                {
                    "decision": "APPROVED",
                    "reviewNotes": "  Approved after review.  ",
                    "confirmedCategoryCodes": ["  TECHNOLOGY_COMPUTING  "],
                    "confirmedDuplicateTitleIds": []
                }
                """)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reviewNotes")
                        .value("Approved after review."));

        verify(purchaseSuggestionService).review(
                10L,
                expectedCommand
        );
    }

    @Test
    void reviewResponseExcludesCredentialsAndRawEntities()
            throws Exception {

        stubManualApproval();

        submit(MANUAL_REQUEST)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.passwordHash")
                        .doesNotHaveJsonPath())
                .andExpect(jsonPath("$.password")
                        .doesNotHaveJsonPath())
                .andExpect(jsonPath("$.member")
                        .doesNotHaveJsonPath())
                .andExpect(jsonPath("$.reviewedBy")
                        .doesNotHaveJsonPath())
                .andExpect(jsonPath("$.roles")
                        .doesNotHaveJsonPath())
                .andExpect(jsonPath("$.rawResponse")
                        .doesNotHaveJsonPath())
                .andExpect(jsonPath("$.analysisHistory")
                        .doesNotHaveJsonPath());
    }

    @Test
    void missingDecisionProducesValidationProblem()
            throws Exception {

        assertValidationFailure(
                """
                {
                    "confirmedCategoryCodes": [],
                    "confirmedDuplicateTitleIds": []
                }
                """,
                "decision"
        );
    }

    @Test
    void invalidDecisionValuesProduceValidationProblems()
            throws Exception {

        for (String decision : List.of(
                "PENDING",
                "ACCEPTED",
                "approved",
                ""
        )) {
            assertValidationFailure(
                    """
                    {
                        "decision": "%s",
                        "confirmedCategoryCodes": [],
                        "confirmedDuplicateTitleIds": []
                    }
                    """.formatted(decision),
                    "decision"
            );
        }
    }

    @Test
    void oversizedReviewNotesProduceValidationProblem()
            throws Exception {

        assertValidationFailure(
                """
                {
                    "decision": "APPROVED",
                    "reviewNotes": "%s",
                    "confirmedCategoryCodes": [],
                    "confirmedDuplicateTitleIds": []
                }
                """.formatted("A".repeat(2001)),
                "reviewNotes"
        );
    }

    @Test
    void nonPositiveAnalysisIdentifiersProduceValidationProblems()
            throws Exception {

        for (long analysisId : List.of(0L, -1L)) {
            assertValidationFailure(
                    """
                    {
                        "decision": "APPROVED",
                        "reviewedAiResultId": %d,
                        "confirmedCategoryCodes": [],
                        "confirmedDuplicateTitleIds": []
                    }
                    """.formatted(analysisId),
                    "reviewedAiResultId"
            );
        }
    }

    @Test
    void missingCategoryCollectionProducesValidationProblem()
            throws Exception {

        assertValidationFailure(
                """
                {
                    "decision": "APPROVED",
                    "confirmedDuplicateTitleIds": []
                }
                """,
                "confirmedCategoryCodes"
        );
    }

    @Test
    void missingDuplicateCollectionProducesValidationProblem()
            throws Exception {

        assertValidationFailure(
                """
                {
                    "decision": "APPROVED",
                    "confirmedCategoryCodes": []
                }
                """,
                "confirmedDuplicateTitleIds"
        );
    }

    @Test
    void explicitNullCollectionsProduceValidationProblems()
            throws Exception {

        submit("""
                {
                    "decision": "APPROVED",
                    "confirmedCategoryCodes": null,
                    "confirmedDuplicateTitleIds": null
                }
                """)
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errors[*].field",
                        hasItem("confirmedCategoryCodes")))
                .andExpect(jsonPath("$.errors[*].field",
                        hasItem("confirmedDuplicateTitleIds")));

        verifyNoInteractions(
                purchaseSuggestionService
        );
    }

    @Test
    void invalidCategoryElementsProduceValidationProblems()
            throws Exception {

        for (String invalidArray : List.of(
                "[null]",
                "[\"   \"]",
                "[\"" + "A".repeat(51) + "\"]"
        )) {
            assertValidationFailure(
                    """
                    {
                        "decision": "APPROVED",
                        "confirmedCategoryCodes": %s,
                        "confirmedDuplicateTitleIds": []
                    }
                    """.formatted(invalidArray),
                    "confirmedCategoryCodes[0]"
            );
        }
    }

    @Test
    void invalidDuplicateIdentifiersProduceValidationProblems()
            throws Exception {

        for (String invalidArray : List.of(
                "[null]",
                "[0]",
                "[-1]"
        )) {
            assertValidationFailure(
                    """
                    {
                        "decision": "APPROVED",
                        "confirmedCategoryCodes": [],
                        "confirmedDuplicateTitleIds": %s
                    }
                    """.formatted(invalidArray),
                    "confirmedDuplicateTitleIds[0]"
            );
        }
    }

    @Test
    void malformedJsonProducesBadRequestProblem()
            throws Exception {

        submit("{")
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(
                purchaseSuggestionService
        );
    }

    @Test
    void malformedDuplicateIdentifierProducesBadRequest()
            throws Exception {

        submit("""
                {
                    "decision": "APPROVED",
                    "confirmedCategoryCodes": [],
                    "confirmedDuplicateTitleIds": ["invalid"]
                }
                """)
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_PROBLEM_JSON));

        verifyNoInteractions(
                purchaseSuggestionService
        );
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

        verifyNoInteractions(
                purchaseSuggestionService
        );
    }

    @Test
    void unsupportedContentTypeIsRejected()
            throws Exception {

        mockMvc.perform(post(PATH)
                        .with(csrf())
                        .contentType(MediaType.TEXT_PLAIN)
                        .content("APPROVED"))
                .andExpect(status().isUnsupportedMediaType());

        verifyNoInteractions(
                purchaseSuggestionService
        );
    }

    @Test
    void malformedSuggestionIdentifierProducesBadRequest()
            throws Exception {

        mockMvc.perform(
                        post(BASE_PATH + "/invalid/review")
                                .with(csrf())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(MANUAL_REQUEST)
                )
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(
                purchaseSuggestionService
        );
    }

    @Test
    void nonPositiveSuggestionIdentifierRemainsBadRequest()
            throws Exception {

        when(purchaseSuggestionService.review(
                eq(0L),
                any(PurchaseSuggestionReviewCommand.class)
        )).thenThrow(
                new InvalidPurchaseSuggestionException(
                        "Purchase suggestion ID must be positive."
                )
        );

        mockMvc.perform(
                        post(BASE_PATH + "/0/review")
                                .with(csrf())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(MANUAL_REQUEST)
                )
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
    void structuralServiceValidationRemainsBadRequest()
            throws Exception {

        when(purchaseSuggestionService.review(
                eq(10L),
                any(PurchaseSuggestionReviewCommand.class)
        )).thenThrow(
                new InvalidPurchaseSuggestionException(
                        "Review details are invalid."
                )
        );

        submit(MANUAL_REQUEST)
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.title")
                        .value("Invalid purchase suggestion data"))
                .andExpect(jsonPath("$.detail")
                        .value("Review details are invalid."));
    }

    @Test
    void missingSuggestionProducesNotFoundProblem()
            throws Exception {

        when(purchaseSuggestionService.review(
                eq(10L),
                any(PurchaseSuggestionReviewCommand.class)
        )).thenThrow(
                new PurchaseSuggestionNotFoundException(10L)
        );

        submit(MANUAL_REQUEST)
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.title")
                        .value("Purchase suggestion not found"))
                .andExpect(jsonPath("$.detail")
                        .value("Purchase suggestion not found: 10"))
                .andExpect(jsonPath("$.instance").value(PATH));
    }

    @Test
    void finalizedSuggestionProducesReviewConflict()
            throws Exception {

        when(purchaseSuggestionService.review(
                eq(10L),
                any(PurchaseSuggestionReviewCommand.class)
        )).thenThrow(
                new PurchaseSuggestionReviewConflictException()
        );

        submit(MANUAL_REQUEST)
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.title")
                        .value("Purchase suggestion review conflict"))
                .andExpect(jsonPath("$.detail")
                        .value("This purchase suggestion has already been reviewed."))
                .andExpect(jsonPath("$.instance").value(PATH))
                .andExpect(header().doesNotExist("Location"));
    }

    @Test
    void unavailableAnalysisProducesUnprocessableContent()
            throws Exception {

        assertConfirmationFailure(
                AI_REQUEST,
                "The selected AI analysis is unavailable."
        );
    }

    @Test
    void nonCompletedAnalysisProducesUnprocessableContent()
            throws Exception {

        assertConfirmationFailure(
                AI_REQUEST,
                "Only completed AI analyses can be confirmed."
        );
    }

    @Test
    void unrecommendedDuplicateProducesUnprocessableContent()
            throws Exception {

        assertConfirmationFailure(
                AI_REQUEST,
                "Confirmed duplicate titles must belong to "
                        + "the selected AI analysis."
        );
    }

    @Test
    void unavailableCategoryProducesUnprocessableContent()
            throws Exception {

        assertConfirmationFailure(
                AI_REQUEST,
                "A confirmed category is no longer available."
        );
    }

    @Test
    void unavailableCatalogTitleProducesUnprocessableContent()
            throws Exception {

        assertConfirmationFailure(
                AI_REQUEST,
                "A confirmed duplicate title is no longer available."
        );
    }

    @Test
    void repeatedCategoriesReachBusinessValidation()
            throws Exception {

        PurchaseSuggestionReviewCommand expectedCommand =
                new PurchaseSuggestionReviewCommand(
                        PurchaseSuggestionStatus.APPROVED,
                        null,
                        null,
                        List.of(
                                "TECHNOLOGY_COMPUTING",
                                "TECHNOLOGY_COMPUTING"
                        ),
                        List.of()
                );

        when(purchaseSuggestionService.review(
                10L,
                expectedCommand
        )).thenThrow(
                new InvalidPurchaseSuggestionConfirmationException(
                        "Confirmed categories must not contain duplicates."
                )
        );

        expectConfirmationProblem(
                """
                {
                    "decision": "APPROVED",
                    "confirmedCategoryCodes": [
                        "TECHNOLOGY_COMPUTING",
                        "TECHNOLOGY_COMPUTING"
                    ],
                    "confirmedDuplicateTitleIds": []
                }
                """,
                "Confirmed categories must not contain duplicates."
        );

        verify(purchaseSuggestionService).review(
                10L,
                expectedCommand
        );
    }

    @Test
    void repeatedDuplicateIdentifiersReachBusinessValidation()
            throws Exception {

        PurchaseSuggestionReviewCommand expectedCommand =
                new PurchaseSuggestionReviewCommand(
                        PurchaseSuggestionStatus.APPROVED,
                        null,
                        null,
                        List.of(),
                        List.of(42L, 42L)
                );

        when(purchaseSuggestionService.review(
                10L,
                expectedCommand
        )).thenThrow(
                new InvalidPurchaseSuggestionConfirmationException(
                        "Confirmed duplicate titles must not contain repeated IDs."
                )
        );

        expectConfirmationProblem(
                """
                {
                    "decision": "APPROVED",
                    "confirmedCategoryCodes": [],
                    "confirmedDuplicateTitleIds": [42, 42]
                }
                """,
                "Confirmed duplicate titles must not contain repeated IDs."
        );

        verify(purchaseSuggestionService).review(
                10L,
                expectedCommand
        );
    }

    @Test
    void unusableHistoricalRecommendationsProduceUnprocessableContent()
            throws Exception {

        assertConfirmationFailure(
                AI_REQUEST,
                "The selected AI analysis contains invalid duplicate "
                        + "recommendation data. Select another completed "
                        + "analysis or continue with a manual review."
        );
    }

    @Test
    void reviewWithoutCsrfIsForbidden()
            throws Exception {

        mockMvc.perform(post(PATH)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(MANUAL_REQUEST))
                .andExpect(status().isForbidden());

        verifyNoInteractions(
                purchaseSuggestionService
        );
    }

    @Test
    void reviewWithInvalidCsrfIsForbidden()
            throws Exception {

        mockMvc.perform(post(PATH)
                        .with(csrf().useInvalidToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(MANUAL_REQUEST))
                .andExpect(status().isForbidden());

        verifyNoInteractions(
                purchaseSuggestionService
        );
    }

    @Test
    @WithAnonymousUser
    void anonymousVisitorCannotReviewSuggestion()
            throws Exception {

        submit(MANUAL_REQUEST)
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));

        verifyNoInteractions(
                purchaseSuggestionService
        );
    }

    @Test
    @WithMockUser(roles = "MEMBER")
    void memberCannotReviewSuggestion()
            throws Exception {

        submit(MANUAL_REQUEST)
                .andExpect(status().isForbidden());

        verifyNoInteractions(
                purchaseSuggestionService
        );
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void administratorCanReviewWithCsrfHeader()
            throws Exception {

        stubManualApproval();

        mockMvc.perform(post(PATH)
                        .with(csrf().asHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(MANUAL_REQUEST))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"));

        verify(purchaseSuggestionService).review(
                eq(10L),
                any(PurchaseSuggestionReviewCommand.class)
        );
    }

    @Test
    void persistedAccountAccessDenialPreventsReview()
            throws Exception {

        when(purchaseSuggestionService.review(
                eq(10L),
                any(PurchaseSuggestionReviewCommand.class)
        )).thenThrow(
                new AccessDeniedException(
                        "The authenticated staff account is unavailable."
                )
        );

        submit(MANUAL_REQUEST)
                .andExpect(status().isForbidden());
    }

    @Test
    void getCannotExecuteFinalReview()
            throws Exception {

        mockMvc.perform(get(PATH))
                .andExpect(status().isMethodNotAllowed());

        verifyNoInteractions(
                purchaseSuggestionService
        );
    }

    private ResultActions submit(
            String request
    ) throws Exception {
        return mockMvc.perform(
                post(PATH)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request)
        );
    }

    private void assertValidationFailure(
            String request,
            String expectedField
    ) throws Exception {

        submit(request)
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.title")
                        .value("Invalid purchase suggestion review data"))
                .andExpect(jsonPath("$.detail")
                        .value("Request validation failed."))
                .andExpect(jsonPath("$.errors[*].field",
                        hasItem(expectedField)))
                .andExpect(jsonPath("$.instance").value(PATH));

        verifyNoInteractions(
                purchaseSuggestionService
        );
    }

    private void assertConfirmationFailure(
            String request,
            String expectedMessage
    ) throws Exception {

        when(purchaseSuggestionService.review(
                eq(10L),
                any(PurchaseSuggestionReviewCommand.class)
        )).thenThrow(
                new InvalidPurchaseSuggestionConfirmationException(
                        expectedMessage
                )
        );

        expectConfirmationProblem(
                request,
                expectedMessage
        );

        verify(purchaseSuggestionService).review(
                eq(10L),
                any(PurchaseSuggestionReviewCommand.class)
        );
    }

    private void expectConfirmationProblem(
            String request,
            String expectedMessage
    ) throws Exception {

        submit(request)
                .andExpect(status().is(422))
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(422))
                .andExpect(jsonPath("$.title")
                        .value("Invalid purchase suggestion confirmation"))
                .andExpect(jsonPath("$.detail")
                        .value(expectedMessage))
                .andExpect(jsonPath("$.instance").value(PATH))
                .andExpect(header().doesNotExist("Location"));
    }

    private void stubManualApproval() {
        when(purchaseSuggestionService.review(
                eq(10L),
                any(PurchaseSuggestionReviewCommand.class)
        )).thenReturn(
                reviewedSuggestion(
                        PurchaseSuggestionStatus.APPROVED,
                        "Approved manually.",
                        emptyManualConfirmation()
                )
        );
    }

    private ConfirmationDetails emptyManualConfirmation() {
        return new ConfirmationDetails(
                null,
                List.of(),
                List.of()
        );
    }

    private ConfirmationDetails populatedConfirmation(
            Long analysisId
    ) {
        return new ConfirmationDetails(
                analysisId,
                List.of(
                        new ConfirmedCategory(
                                "TECHNOLOGY_COMPUTING",
                                "Technology & Computing"
                        )
                ),
                List.of(
                        new ConfirmedDuplicate(
                                42L,
                                "Existing Catalog Title"
                        )
                )
        );
    }

    private PurchaseSuggestionReviewDetails reviewedSuggestion(
            PurchaseSuggestionStatus status,
            String notes,
            ConfirmationDetails confirmation
    ) {
        return new PurchaseSuggestionReviewDetails(
                10L,
                100L,
                "member@library.test",
                "Clean Code",
                "A useful addition to the library.",
                status,
                SUBMITTED_AT,
                200L,
                "librarian@library.test",
                REVIEWED_AT,
                notes,
                confirmation
        );
    }
}