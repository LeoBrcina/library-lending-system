package hr.algebra.librarylendingsystem;

import hr.algebra.librarylendingsystem.domain.PurchaseSuggestionStatus;
import hr.algebra.librarylendingsystem.security.WebSecurityConfig;
import hr.algebra.librarylendingsystem.service.AcquisitionCategoryQueryService;
import hr.algebra.librarylendingsystem.service.PurchaseSuggestionService;
import hr.algebra.librarylendingsystem.service.dto.AcquisitionCategoryOption;
import hr.algebra.librarylendingsystem.service.dto.PurchaseSuggestionReviewDetails;
import hr.algebra.librarylendingsystem.service.dto.PurchaseSuggestionReviewDetails.ConfirmationDetails;
import hr.algebra.librarylendingsystem.service.dto.PurchaseSuggestionReviewDetails.ConfirmedCategory;
import hr.algebra.librarylendingsystem.service.dto.PurchaseSuggestionReviewDetails.ConfirmedDuplicate;
import hr.algebra.librarylendingsystem.service.exception.InvalidPurchaseSuggestionException;
import hr.algebra.librarylendingsystem.service.exception.PurchaseSuggestionNotFoundException;
import hr.algebra.librarylendingsystem.web.api.ApiExceptionHandler;
import hr.algebra.librarylendingsystem.web.api.StaffAcquisitionApiController;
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

import java.time.OffsetDateTime;
import java.util.List;

import static org.hamcrest.Matchers.nullValue;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(StaffAcquisitionApiController.class)
@Import({
        WebSecurityConfig.class,
        ApiExceptionHandler.class
})
@WithMockUser(
        username = "librarian@library.test",
        roles = "LIBRARIAN"
)
class StaffAcquisitionApiControllerTests {

    private static final String PATH =
            "/api/v1/staff/acquisitions";

    private static final String DETAILS_PATH =
            PATH + "/10";

    private static final String CATEGORIES_PATH =
            PATH + "/categories";

    private static final OffsetDateTime SUBMITTED_AT =
            OffsetDateTime.parse("2026-12-22T10:00:00Z");

    private static final OffsetDateTime REVIEWED_AT =
            OffsetDateTime.parse("2026-12-22T12:00:00Z");

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PurchaseSuggestionService purchaseSuggestionService;

    @MockitoBean
    private AcquisitionCategoryQueryService categoryQueryService;

    @Test
    void librarianCanRetrievePendingAcquisitionQueue()
            throws Exception {

        when(purchaseSuggestionService.findPendingForReview())
                .thenReturn(List.of(
                        pendingSuggestion(10L, "Clean Code")
                ));

        mockMvc.perform(get(PATH))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(10))
                .andExpect(jsonPath("$[0].memberId").value(100))
                .andExpect(jsonPath("$[0].memberEmail")
                        .value("member@library.test"))
                .andExpect(jsonPath("$[0].suggestedTitle")
                        .value("Clean Code"))
                .andExpect(jsonPath("$[0].description")
                        .value("A useful addition to the library."))
                .andExpect(jsonPath("$[0].status")
                        .value("PENDING"))
                .andExpect(jsonPath("$[0].submittedAt").exists())
                .andExpect(jsonPath("$[0].confirmation")
                        .value(nullValue()));

        verify(purchaseSuggestionService).findPendingForReview();
        verifyNoMoreInteractions(purchaseSuggestionService);
        verifyNoInteractions(categoryQueryService);
    }

    @Test
    void emptyAcquisitionQueueReturnsEmptyArray()
            throws Exception {

        when(purchaseSuggestionService.findPendingForReview())
                .thenReturn(List.of());

        mockMvc.perform(get(PATH))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));

        verify(purchaseSuggestionService).findPendingForReview();
    }

    @Test
    void acquisitionQueuePreservesServiceOrdering()
            throws Exception {

        when(purchaseSuggestionService.findPendingForReview())
                .thenReturn(List.of(
                        pendingSuggestion(30L, "First Suggestion"),
                        pendingSuggestion(10L, "Second Suggestion"),
                        pendingSuggestion(20L, "Third Suggestion")
                ));

        mockMvc.perform(get(PATH))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[0].id").value(30))
                .andExpect(jsonPath("$[1].id").value(10))
                .andExpect(jsonPath("$[2].id").value(20));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void administratorCanRetrievePendingAcquisitionQueue()
            throws Exception {

        when(purchaseSuggestionService.findPendingForReview())
                .thenReturn(List.of());

        mockMvc.perform(get(PATH))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));

        verify(purchaseSuggestionService).findPendingForReview();
    }

    @Test
    void librarianCanRetrievePendingSuggestionDetails()
            throws Exception {

        when(purchaseSuggestionService.findReviewDetails(10L))
                .thenReturn(
                        pendingSuggestion(10L, "Clean Code")
                );

        mockMvc.perform(get(DETAILS_PATH))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.memberId").value(100))
                .andExpect(jsonPath("$.memberEmail")
                        .value("member@library.test"))
                .andExpect(jsonPath("$.suggestedTitle")
                        .value("Clean Code"))
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.reviewedById")
                        .value(nullValue()))
                .andExpect(jsonPath("$.reviewedByEmail")
                        .value(nullValue()))
                .andExpect(jsonPath("$.reviewedAt")
                        .value(nullValue()))
                .andExpect(jsonPath("$.reviewNotes")
                        .value(nullValue()))
                .andExpect(jsonPath("$.confirmation")
                        .value(nullValue()));

        verify(purchaseSuggestionService).findReviewDetails(10L);
        verifyNoMoreInteractions(purchaseSuggestionService);
        verifyNoInteractions(categoryQueryService);
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void administratorCanRetrieveSuggestionDetails()
            throws Exception {

        when(purchaseSuggestionService.findReviewDetails(10L))
                .thenReturn(
                        pendingSuggestion(10L, "Clean Code")
                );

        mockMvc.perform(get(DETAILS_PATH))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(10));

        verify(purchaseSuggestionService).findReviewDetails(10L);
    }

    @Test
    void approvedSuggestionIncludesReviewerAndConfirmation()
            throws Exception {

        ConfirmationDetails confirmation =
                new ConfirmationDetails(
                        101L,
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

        when(purchaseSuggestionService.findReviewDetails(10L))
                .thenReturn(
                        reviewedSuggestion(
                                PurchaseSuggestionStatus.APPROVED,
                                "Additional copies would be useful.",
                                confirmation
                        )
                );

        mockMvc.perform(get(DETAILS_PATH))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"))
                .andExpect(jsonPath("$.reviewedById").value(200))
                .andExpect(jsonPath("$.reviewedByEmail")
                        .value("librarian@library.test"))
                .andExpect(jsonPath("$.reviewedAt").exists())
                .andExpect(jsonPath("$.reviewNotes")
                        .value("Additional copies would be useful."))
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
    }

    @Test
    void rejectedSuggestionIncludesRecordedDecision()
            throws Exception {

        ConfirmationDetails confirmation =
                new ConfirmationDetails(
                        101L,
                        List.of(),
                        List.of(
                                new ConfirmedDuplicate(
                                        42L,
                                        "Existing Catalog Title"
                                )
                        )
                );

        when(purchaseSuggestionService.findReviewDetails(10L))
                .thenReturn(
                        reviewedSuggestion(
                                PurchaseSuggestionStatus.REJECTED,
                                "Already represented in the collection.",
                                confirmation
                        )
                );

        mockMvc.perform(get(DETAILS_PATH))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REJECTED"))
                .andExpect(jsonPath("$.reviewNotes")
                        .value("Already represented in the collection."))
                .andExpect(jsonPath(
                        "$.confirmation.reviewedAiResultId")
                        .value(101))
                .andExpect(jsonPath(
                        "$.confirmation.confirmedCategories.length()")
                        .value(0))
                .andExpect(jsonPath(
                        "$.confirmation.confirmedDuplicates[0].titleId")
                        .value(42));
    }

    @Test
    void explicitManualConfirmationRetainsEmptyArrays()
            throws Exception {

        when(purchaseSuggestionService.findReviewDetails(10L))
                .thenReturn(
                        reviewedSuggestion(
                                PurchaseSuggestionStatus.REJECTED,
                                null,
                                new ConfirmationDetails(
                                        null,
                                        List.of(),
                                        List.of()
                                )
                        )
                );

        mockMvc.perform(get(DETAILS_PATH))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.confirmation").isMap())
                .andExpect(jsonPath(
                        "$.confirmation.reviewedAiResultId")
                        .value(nullValue()))
                .andExpect(jsonPath(
                        "$.confirmation.confirmedCategories")
                        .isEmpty())
                .andExpect(jsonPath(
                        "$.confirmation.confirmedDuplicates")
                        .isEmpty())
                .andExpect(jsonPath("$.reviewNotes")
                        .value(nullValue()));
    }

    @Test
    void historicalReviewRetainsNullConfirmation()
            throws Exception {

        when(purchaseSuggestionService.findReviewDetails(10L))
                .thenReturn(
                        reviewedSuggestion(
                                PurchaseSuggestionStatus.APPROVED,
                                "Historical decision.",
                                null
                        )
                );

        mockMvc.perform(get(DETAILS_PATH))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"))
                .andExpect(jsonPath("$.confirmation")
                        .value(nullValue()));
    }

    @Test
    void staffResponseExcludesCredentialsAndRawEntities()
            throws Exception {

        when(purchaseSuggestionService.findReviewDetails(10L))
                .thenReturn(
                        reviewedSuggestion(
                                PurchaseSuggestionStatus.APPROVED,
                                "Approved.",
                                new ConfirmationDetails(
                                        null,
                                        List.of(),
                                        List.of()
                                )
                        )
                );

        mockMvc.perform(get(DETAILS_PATH))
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
                .andExpect(jsonPath("$.analysisHistory")
                        .doesNotHaveJsonPath());
    }

    @Test
    void librarianCanRetrieveAvailableCategories()
            throws Exception {

        when(categoryQueryService.findAll())
                .thenReturn(List.of(
                        new AcquisitionCategoryOption(
                                "SCIENCE",
                                "Science"
                        ),
                        new AcquisitionCategoryOption(
                                "TECHNOLOGY_COMPUTING",
                                "Technology & Computing"
                        )
                ));

        mockMvc.perform(get(CATEGORIES_PATH))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].code").value("SCIENCE"))
                .andExpect(jsonPath("$[0].name").value("Science"))
                .andExpect(jsonPath("$[1].code")
                        .value("TECHNOLOGY_COMPUTING"))
                .andExpect(jsonPath("$[1].name")
                        .value("Technology & Computing"));

        verify(categoryQueryService).findAll();

        // The literal categories route must not be interpreted
        // as a purchase suggestion identifier.
        verifyNoInteractions(purchaseSuggestionService);
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void administratorCanRetrieveAvailableCategories()
            throws Exception {

        when(categoryQueryService.findAll())
                .thenReturn(List.of(
                        new AcquisitionCategoryOption(
                                "SCIENCE",
                                "Science"
                        )
                ));

        mockMvc.perform(get(CATEGORIES_PATH))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].code").value("SCIENCE"));

        verify(categoryQueryService).findAll();
    }

    @Test
    void emptyCategoryCollectionReturnsEmptyArray()
            throws Exception {

        when(categoryQueryService.findAll())
                .thenReturn(List.of());

        mockMvc.perform(get(CATEGORIES_PATH))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));
    }

    @Test
    void categoryEndpointPreservesServiceOrdering()
            throws Exception {

        when(categoryQueryService.findAll())
                .thenReturn(List.of(
                        new AcquisitionCategoryOption(
                                "Z_CODE",
                                "First Category"
                        ),
                        new AcquisitionCategoryOption(
                                "A_CODE",
                                "Second Category"
                        )
                ));

        mockMvc.perform(get(CATEGORIES_PATH))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].code").value("Z_CODE"))
                .andExpect(jsonPath("$[1].code").value("A_CODE"));
    }

    @Test
    void missingSuggestionReturnsNotFoundProblem()
            throws Exception {

        when(purchaseSuggestionService.findReviewDetails(999L))
                .thenThrow(
                        new PurchaseSuggestionNotFoundException(999L)
                );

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

        verifyNoInteractions(
                purchaseSuggestionService,
                categoryQueryService
        );
    }

    @Test
    void zeroSuggestionIdentifierReturnsBadRequest()
            throws Exception {

        when(purchaseSuggestionService.findReviewDetails(0L))
                .thenThrow(
                        new InvalidPurchaseSuggestionException(
                                "Purchase suggestion ID must be positive."
                        )
                );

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
    void negativeSuggestionIdentifierReturnsBadRequest()
            throws Exception {

        when(purchaseSuggestionService.findReviewDetails(-1L))
                .thenThrow(
                        new InvalidPurchaseSuggestionException(
                                "Purchase suggestion ID must be positive."
                        )
                );

        mockMvc.perform(get(PATH + "/-1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    @WithAnonymousUser
    void anonymousVisitorCannotRetrieveAcquisitionQueue()
            throws Exception {

        mockMvc.perform(get(PATH))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));

        verifyNoInteractions(
                purchaseSuggestionService,
                categoryQueryService
        );
    }

    @Test
    @WithAnonymousUser
    void anonymousVisitorCannotRetrieveAcquisitionDetails()
            throws Exception {

        mockMvc.perform(get(DETAILS_PATH))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));

        verifyNoInteractions(
                purchaseSuggestionService,
                categoryQueryService
        );
    }

    @Test
    @WithAnonymousUser
    void anonymousVisitorCannotRetrieveAcquisitionCategories()
            throws Exception {

        mockMvc.perform(get(CATEGORIES_PATH))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));

        verifyNoInteractions(
                purchaseSuggestionService,
                categoryQueryService
        );
    }

    @Test
    @WithMockUser(roles = "MEMBER")
    void memberCannotRetrieveAcquisitionQueue()
            throws Exception {

        mockMvc.perform(get(PATH))
                .andExpect(status().isForbidden());

        verifyNoInteractions(
                purchaseSuggestionService,
                categoryQueryService
        );
    }

    @Test
    @WithMockUser(roles = "MEMBER")
    void memberCannotRetrieveAcquisitionDetails()
            throws Exception {

        mockMvc.perform(get(DETAILS_PATH))
                .andExpect(status().isForbidden());

        verifyNoInteractions(
                purchaseSuggestionService,
                categoryQueryService
        );
    }

    @Test
    @WithMockUser(roles = "MEMBER")
    void memberCannotRetrieveAcquisitionCategories()
            throws Exception {

        mockMvc.perform(get(CATEGORIES_PATH))
                .andExpect(status().isForbidden());

        verifyNoInteractions(
                purchaseSuggestionService,
                categoryQueryService
        );
    }

    @Test
    void persistedAccountAccessDenialPreventsQueueRetrieval()
            throws Exception {

        when(purchaseSuggestionService.findPendingForReview())
                .thenThrow(
                        new AccessDeniedException(
                                "The authenticated staff account is unavailable."
                        )
                );

        mockMvc.perform(get(PATH))
                .andExpect(status().isForbidden());
    }

    @Test
    void persistedAccountAccessDenialPreventsDetailsRetrieval()
            throws Exception {

        when(purchaseSuggestionService.findReviewDetails(10L))
                .thenThrow(
                        new AccessDeniedException(
                                "The authenticated staff account is unavailable."
                        )
                );

        mockMvc.perform(get(DETAILS_PATH))
                .andExpect(status().isForbidden());
    }

    @Test
    void categoryServiceAccessDenialReturnsForbidden()
            throws Exception {

        when(categoryQueryService.findAll())
                .thenThrow(
                        new AccessDeniedException(
                                "Staff authority is required."
                        )
                );

        mockMvc.perform(get(CATEGORIES_PATH))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = {"MEMBER", "LIBRARIAN"})
    void staffWithAdditionalMemberRoleCanRetrieveAcquisitionDetails()
            throws Exception {

        when(purchaseSuggestionService.findReviewDetails(10L))
                .thenReturn(
                        pendingSuggestion(10L, "Clean Code")
                );

        mockMvc.perform(get(DETAILS_PATH))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(10));

        verify(purchaseSuggestionService).findReviewDetails(10L);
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
                "A useful addition to the library.",
                PurchaseSuggestionStatus.PENDING,
                SUBMITTED_AT,
                null,
                null,
                null,
                null,
                null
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