package hr.algebra.librarylendingsystem;

import com.jayway.jsonpath.JsonPath;
import hr.algebra.librarylendingsystem.domain.AiProcessingStatus;
import hr.algebra.librarylendingsystem.domain.AiSuggestionResult;
import hr.algebra.librarylendingsystem.domain.AppUser;
import hr.algebra.librarylendingsystem.domain.BookTitle;
import hr.algebra.librarylendingsystem.domain.PurchaseSuggestion;
import hr.algebra.librarylendingsystem.domain.PurchaseSuggestionStatus;
import hr.algebra.librarylendingsystem.domain.Role;
import hr.algebra.librarylendingsystem.repository.AiSuggestionResultRepository;
import hr.algebra.librarylendingsystem.repository.AppUserRepository;
import hr.algebra.librarylendingsystem.repository.BookTitleRepository;
import hr.algebra.librarylendingsystem.repository.PurchaseSuggestionRepository;
import hr.algebra.librarylendingsystem.repository.RoleRepository;
import hr.algebra.librarylendingsystem.security.LibraryUserPrincipal;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = "library.ai.provider=stub")
@AutoConfigureMockMvc
class AcquisitionRestWorkflowIntegrationTests {

    private static final String MEMBER_PATH =
            "/api/v1/member/purchase-suggestions";

    private static final String STAFF_PATH =
            "/api/v1/staff/acquisitions";

    private static final String PASSWORD =
            "AcquisitionWorkflowTest123!";

    private static final String DESCRIPTION =
            "A Java programming and software book.";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AppUserRepository userRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private BookTitleRepository bookTitleRepository;

    @Autowired
    private PurchaseSuggestionRepository suggestionRepository;

    @Autowired
    private AiSuggestionResultRepository aiResultRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private PlatformTransactionManager transactionManager;

    private final List<Long> createdUserIds =
            new ArrayList<>();

    private final List<Long> createdCatalogTitleIds =
            new ArrayList<>();

    private Long memberId;
    private Long librarianId;

    private String memberEmail;
    private String otherMemberEmail;
    private String librarianEmail;
    private String administratorEmail;

    private String catalogTitle;
    private Long catalogTitleId;

    @BeforeEach
    void setUp() {
        String suffix = UUID.randomUUID().toString();

        memberEmail =
                "rest-owner-" + suffix + "@library.test";

        otherMemberEmail =
                "rest-other-" + suffix + "@library.test";

        librarianEmail =
                "rest-librarian-" + suffix + "@library.test";

        administratorEmail =
                "rest-admin-" + suffix + "@library.test";

        memberId = createAccount(
                memberEmail,
                "MEMBER"
        );

        createAccount(
                otherMemberEmail,
                "MEMBER"
        );

        librarianId = createAccount(
                librarianEmail,
                "LIBRARIAN"
        );

        createAccount(
                administratorEmail,
                "ADMIN"
        );

        catalogTitle = suffix.replace("-", "")
                + " Clean Code";

        catalogTitleId = createCatalogTitle(
                catalogTitle
        );
    }

    @AfterEach
    void cleanUp() {
        TransactionTemplate transactionTemplate =
                new TransactionTemplate(transactionManager);

        transactionTemplate.executeWithoutResult(status -> {
            for (Long userId : createdUserIds) {
                List<Long> suggestionIds =
                        jdbcTemplate.queryForList(
                                """
                                SELECT id
                                FROM purchasesuggestions
                                WHERE memberid = ?
                                """,
                                Long.class,
                                userId
                        );

                for (Long suggestionId : suggestionIds) {
                    // Remove the V6 confirmation reference
                    // before deleting analysis history.
                    jdbcTemplate.update(
                            """
                            UPDATE purchasesuggestions
                            SET reviewedairesultid = NULL
                            WHERE id = ?
                            """,
                            suggestionId
                    );

                    jdbcTemplate.update(
                            """
                            DELETE FROM aisuggestionresults
                            WHERE purchasesuggestionid = ?
                            """,
                            suggestionId
                    );

                    jdbcTemplate.update(
                            """
                            DELETE FROM purchasesuggestions
                            WHERE id = ?
                            """,
                            suggestionId
                    );
                }
            }

            bookTitleRepository.deleteAllById(
                    createdCatalogTitleIds
            );

            userRepository.deleteAllById(
                    createdUserIds
            );
        });
    }

    @Test
    void completeAiAssistedAcquisitionWorkflowThroughRest()
            throws Exception {

        MockHttpSession memberSession =
                login(memberEmail);

        MockHttpSession librarianSession =
                login(librarianEmail);

        // 1. Member submits a purchase suggestion.

        MvcResult submitted = submitSuggestion(
                memberSession,
                catalogTitle
        );

        Long suggestionId = responseId(submitted);

        String memberDetailsPath =
                MEMBER_PATH + "/" + suggestionId;

        String staffDetailsPath =
                STAFF_PATH + "/" + suggestionId;

        assertEquals(
                memberDetailsPath,
                submitted.getResponse()
                        .getHeader("Location")
        );

        // 2. Member retrieves the newly created resource.

        mockMvc.perform(
                        get(memberDetailsPath)
                                .session(memberSession)
                )
                .andExpect(status().isOk())
                .andExpect(content().json(
                        submitted.getResponse()
                                .getContentAsString()
                ));

        mockMvc.perform(
                        get(MEMBER_PATH)
                                .session(memberSession)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].id")
                        .value(suggestionId))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(10))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.totalPages").value(1))
                .andExpect(jsonPath("$.first").value(true))
                .andExpect(jsonPath("$.last").value(true));

        PurchaseSuggestion persistedSubmission =
                suggestionRepository.findById(suggestionId)
                        .orElseThrow();

        assertEquals(
                PurchaseSuggestionStatus.PENDING,
                persistedSubmission.getStatus()
        );

        assertEquals(
                memberId,
                jdbcTemplate.queryForObject(
                        """
                        SELECT memberid
                        FROM purchasesuggestions
                        WHERE id = ?
                        """,
                        Long.class,
                        suggestionId
                )
        );

        // 3. Librarian discovers the pending suggestion.

        mockMvc.perform(
                        get(STAFF_PATH)
                                .param("size", "100")
                                .session(librarianSession)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(100))
                .andExpect(jsonPath("$.totalElements").isNumber())
                .andExpect(jsonPath(
                        "$.content[?(@.id == " + suggestionId + ")].id"
                ).isNotEmpty());

        mockMvc.perform(
                        get(staffDetailsPath)
                                .session(librarianSession)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status")
                        .value("PENDING"))
                .andExpect(jsonPath("$.memberEmail")
                        .value(memberEmail))
                .andExpect(jsonPath("$.confirmation")
                        .value(nullValue()));

        mockMvc.perform(
                        get(STAFF_PATH + "/categories")
                                .session(librarianSession)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].code",
                        hasItem("TECHNOLOGY_COMPUTING")));

        // 4. Librarian explicitly executes offline AI analysis.

        MvcResult analysis = createAnalysis(
                librarianSession,
                suggestionId
        );

        Long analysisId = responseId(analysis);

        String analysisPath =
                staffDetailsPath
                        + "/analyses/"
                        + analysisId;

        assertEquals(
                analysisPath,
                analysis.getResponse()
                        .getHeader("Location")
        );

        assertEquals(
                "COMPLETED",
                JsonPath.read(
                        analysis.getResponse()
                                .getContentAsString(),
                        "$.processingStatus"
                )
        );

        List<String> suggestedCategoryCodes =
                JsonPath.read(
                        analysis.getResponse()
                                .getContentAsString(),
                        "$.suggestedCategories[*].code"
                );

        assertTrue(
                suggestedCategoryCodes.contains(
                        "TECHNOLOGY_COMPUTING"
                )
        );

        List<Number> duplicateIds =
                JsonPath.read(
                        analysis.getResponse()
                                .getContentAsString(),
                        "$.duplicateCandidates[*].titleId"
                );

        assertTrue(
                duplicateIds.stream()
                        .anyMatch(id ->
                                id.longValue()
                                        == catalogTitleId
                        )
        );

        AiSuggestionResult persistedAnalysis =
                aiResultRepository.findById(analysisId)
                        .orElseThrow();

        assertEquals(
                AiProcessingStatus.COMPLETED,
                persistedAnalysis.getProcessingStatus()
        );

        // 5. Persisted analysis and creation response match.

        mockMvc.perform(
                        get(analysisPath)
                                .session(librarianSession)
                )
                .andExpect(status().isOk())
                .andExpect(content().json(
                        analysis.getResponse()
                                .getContentAsString()
                ));

        mockMvc.perform(
                        get(staffDetailsPath + "/analyses")
                                .session(librarianSession)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].id")
                        .value(analysisId))
                .andExpect(jsonPath("$.content[0].processingStatus")
                        .value("COMPLETED"))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(10))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.totalPages").value(1))
                .andExpect(jsonPath("$.first").value(true))
                .andExpect(jsonPath("$.last").value(true));

        // AI must not finalize the purchase suggestion.

        mockMvc.perform(
                        get(memberDetailsPath)
                                .session(memberSession)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status")
                        .value("PENDING"));

        // 6. Librarian explicitly confirms recommendations.

        String reviewRequest = """
                {
                    "decision": "APPROVED",
                    "reviewNotes": "Additional copies would be useful.",
                    "reviewedAiResultId": %d,
                    "confirmedCategoryCodes": [
                        "TECHNOLOGY_COMPUTING"
                    ],
                    "confirmedDuplicateTitleIds": [%d]
                }
                """.formatted(
                analysisId,
                catalogTitleId
        );

        MvcResult reviewed = mockMvc.perform(
                        post(staffDetailsPath + "/review")
                                .session(librarianSession)
                                .with(csrf().asHeader())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(reviewRequest)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status")
                        .value("APPROVED"))
                .andExpect(jsonPath("$.reviewedById")
                        .value(librarianId))
                .andExpect(jsonPath("$.reviewedByEmail")
                        .value(librarianEmail))
                .andExpect(jsonPath(
                        "$.confirmation.reviewedAiResultId"
                ).value(analysisId))
                .andExpect(jsonPath(
                        "$.confirmation.confirmedCategories[0].code"
                ).value("TECHNOLOGY_COMPUTING"))
                .andExpect(jsonPath(
                        "$.confirmation.confirmedCategories[0].name"
                ).value("Technology & Computing"))
                .andExpect(jsonPath(
                        "$.confirmation.confirmedDuplicates[0].titleId"
                ).value(catalogTitleId))
                .andExpect(jsonPath(
                        "$.confirmation.confirmedDuplicates[0].title"
                ).value(catalogTitle))
                .andReturn();

        // 7. Staff retrieval returns the persisted final review.

        mockMvc.perform(
                        get(staffDetailsPath)
                                .session(librarianSession)
                )
                .andExpect(status().isOk())
                .andExpect(content().json(
                        reviewed.getResponse()
                                .getContentAsString()
                ));

        // Reviewed suggestions leave the pending queue.

        mockMvc.perform(
                        get(STAFF_PATH)
                                .param("size", "100")
                                .session(librarianSession)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(100))
                .andExpect(jsonPath("$.totalElements").isNumber())
                .andExpect(jsonPath(
                        "$.content[?(@.id == " + suggestionId + ")].id"
                ).isEmpty());

        // 8. Member receives only the final member-visible data.

        mockMvc.perform(
                        get(memberDetailsPath)
                                .session(memberSession)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status")
                        .value("APPROVED"))
                .andExpect(jsonPath("$.reviewedAt").exists())
                .andExpect(jsonPath("$.reviewNotes")
                        .value("Additional copies would be useful."))
                .andExpect(jsonPath("$.confirmation")
                        .doesNotHaveJsonPath())
                .andExpect(jsonPath("$.reviewedByEmail")
                        .doesNotHaveJsonPath())
                .andExpect(jsonPath("$.reviewedAiResultId")
                        .doesNotHaveJsonPath())
                .andExpect(jsonPath("$.memberId")
                        .doesNotHaveJsonPath());

        // 9. PostgreSQL retains the final confirmation snapshots.

        PurchaseSuggestion persistedReview =
                suggestionRepository.findById(suggestionId)
                        .orElseThrow();

        assertEquals(
                PurchaseSuggestionStatus.APPROVED,
                persistedReview.getStatus()
        );

        assertEquals(
                analysisId,
                persistedReview.getReviewedAiResultId()
        );

        assertEquals(
                librarianId,
                jdbcTemplate.queryForObject(
                        """
                        SELECT reviewedbyid
                        FROM purchasesuggestions
                        WHERE id = ?
                        """,
                        Long.class,
                        suggestionId
                )
        );

        assertEquals(
                "TECHNOLOGY_COMPUTING",
                persistedReview.getConfirmedCategories()
                        .getFirst()
                        .get("code")
        );

        assertEquals(
                catalogTitleId.longValue(),
                ((Number) persistedReview
                        .getConfirmedDuplicates()
                        .getFirst()
                        .get("titleId"))
                        .longValue()
        );

        // Historical AI output remains unchanged.

        mockMvc.perform(
                        get(analysisPath)
                                .session(librarianSession)
                )
                .andExpect(status().isOk())
                .andExpect(content().json(
                        analysis.getResponse()
                                .getContentAsString()
                ));
    }

    @Test
    void membersCannotAccessEachOthersSuggestionsOrStaffOperations()
            throws Exception {

        MockHttpSession ownerSession =
                login(memberEmail);

        MockHttpSession otherSession =
                login(otherMemberEmail);

        Long suggestionId = responseId(
                submitSuggestion(
                        ownerSession,
                        catalogTitle
                )
        );

        String memberDetailsPath =
                MEMBER_PATH + "/" + suggestionId;

        String staffDetailsPath =
                STAFF_PATH + "/" + suggestionId;

        mockMvc.perform(
                        get(memberDetailsPath)
                                .session(otherSession)
                )
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.title")
                        .value("Purchase suggestion not found"));

        mockMvc.perform(
                        get(MEMBER_PATH)
                                .session(otherSession)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.content").isEmpty())
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(10))
                .andExpect(jsonPath("$.totalElements").value(0))
                .andExpect(jsonPath("$.totalPages").value(0))
                .andExpect(jsonPath("$.first").value(true))
                .andExpect(jsonPath("$.last").value(true));

        mockMvc.perform(
                        get(STAFF_PATH)
                                .session(ownerSession)
                )
                .andExpect(status().isForbidden());

        mockMvc.perform(
                        get(staffDetailsPath)
                                .session(ownerSession)
                )
                .andExpect(status().isForbidden());

        mockMvc.perform(
                        post(staffDetailsPath + "/analyses")
                                .session(ownerSession)
                                .with(csrf().asHeader())
                )
                .andExpect(status().isForbidden());

        mockMvc.perform(
                        post(staffDetailsPath + "/review")
                                .session(ownerSession)
                                .with(csrf().asHeader())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(manualReviewRequest())
                )
                .andExpect(status().isForbidden());

        assertPendingWithoutConfirmation(
                suggestionId
        );

        assertTrue(
                aiResultRepository
                        .findByPurchaseSuggestion_IdOrderByCreatedAtDescIdDesc(
                                suggestionId
                        )
                        .isEmpty()
        );
    }

    @Test
    void realBusinessValidationReturns422WithoutPersistingReview()
            throws Exception {

        MockHttpSession memberSession =
                login(memberEmail);

        MockHttpSession librarianSession =
                login(librarianEmail);

        Long suggestionId = responseId(
                submitSuggestion(
                        memberSession,
                        catalogTitle
                )
        );

        Long analysisId = responseId(
                createAnalysis(
                        librarianSession,
                        suggestionId
                )
        );

        String reviewPath =
                STAFF_PATH + "/" + suggestionId + "/review";

        // A structurally valid but unavailable category.

        String invalidCategoryRequest = """
                {
                    "decision": "APPROVED",
                    "reviewedAiResultId": %d,
                    "confirmedCategoryCodes": [
                        "UNKNOWN_REST_CATEGORY"
                    ],
                    "confirmedDuplicateTitleIds": []
                }
                """.formatted(analysisId);

        mockMvc.perform(
                        post(reviewPath)
                                .session(librarianSession)
                                .with(csrf().asHeader())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(invalidCategoryRequest)
                )
                .andExpect(status().is(422))
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(422))
                .andExpect(jsonPath("$.title")
                        .value(
                                "Invalid purchase suggestion confirmation"
                        ))
                .andExpect(jsonPath("$.detail")
                        .value(
                                "A confirmed category is no longer available."
                        ));

        assertPendingWithoutConfirmation(
                suggestionId
        );

        // Create a valid catalog title after analysis.
        // It cannot belong to that historical analysis.

        Long unrecommendedTitleId = createCatalogTitle(
                UUID.randomUUID()
                        + " Independent Catalog Title"
        );

        String invalidDuplicateRequest = """
                {
                    "decision": "APPROVED",
                    "reviewedAiResultId": %d,
                    "confirmedCategoryCodes": [],
                    "confirmedDuplicateTitleIds": [%d]
                }
                """.formatted(
                analysisId,
                unrecommendedTitleId
        );

        mockMvc.perform(
                        post(reviewPath)
                                .session(librarianSession)
                                .with(csrf().asHeader())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(invalidDuplicateRequest)
                )
                .andExpect(status().is(422))
                .andExpect(jsonPath("$.detail")
                        .value(
                                "Confirmed duplicate titles must belong to "
                                        + "the selected AI analysis."
                        ));

        assertPendingWithoutConfirmation(
                suggestionId
        );

        // Structural validation still returns HTTP 400.

        String malformedSelection = """
                {
                    "decision": "APPROVED",
                    "confirmedCategoryCodes": [],
                    "confirmedDuplicateTitleIds": [-1]
                }
                """;

        mockMvc.perform(
                        post(reviewPath)
                                .session(librarianSession)
                                .with(csrf().asHeader())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(malformedSelection)
                )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        assertPendingWithoutConfirmation(
                suggestionId
        );

        // A corrected review can still succeed.

        mockMvc.perform(
                        post(reviewPath)
                                .session(librarianSession)
                                .with(csrf().asHeader())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(manualReviewRequest())
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status")
                        .value("REJECTED"));

        assertEquals(
                1,
                aiResultRepository
                        .findByPurchaseSuggestion_IdOrderByCreatedAtDescIdDesc(
                                suggestionId
                        )
                        .size()
        );
    }

    @Test
    void finalizedSuggestionCannotBeReviewedOrAnalyzedAgain()
            throws Exception {

        MockHttpSession memberSession =
                login(memberEmail);

        MockHttpSession librarianSession =
                login(librarianEmail);

        Long suggestionId = responseId(
                submitSuggestion(
                        memberSession,
                        catalogTitle
                )
        );

        Long analysisId = responseId(
                createAnalysis(
                        librarianSession,
                        suggestionId
                )
        );

        String staffDetailsPath =
                STAFF_PATH + "/" + suggestionId;

        MvcResult initialReview = mockMvc.perform(
                        post(staffDetailsPath + "/review")
                                .session(librarianSession)
                                .with(csrf().asHeader())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(manualReviewRequest())
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status")
                        .value("REJECTED"))
                .andReturn();

        String secondReview = """
                {
                    "decision": "APPROVED",
                    "reviewNotes": "Attempt to overwrite.",
                    "confirmedCategoryCodes": [],
                    "confirmedDuplicateTitleIds": []
                }
                """;

        mockMvc.perform(
                        post(staffDetailsPath + "/review")
                                .session(librarianSession)
                                .with(csrf().asHeader())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(secondReview)
                )
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.title")
                        .value("Purchase suggestion review conflict"));

        mockMvc.perform(
                        post(staffDetailsPath + "/analyses")
                                .session(librarianSession)
                                .with(csrf().asHeader())
                )
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title")
                        .value("AI analysis conflict"));

        mockMvc.perform(
                        get(staffDetailsPath)
                                .session(librarianSession)
                )
                .andExpect(status().isOk())
                .andExpect(content().json(
                        initialReview.getResponse()
                                .getContentAsString()
                ));

        mockMvc.perform(
                        get(staffDetailsPath
                                + "/analyses/"
                                + analysisId)
                                .session(librarianSession)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.processingStatus")
                        .value("COMPLETED"));

        assertEquals(
                1,
                aiResultRepository
                        .findByPurchaseSuggestion_IdOrderByCreatedAtDescIdDesc(
                                suggestionId
                        )
                        .size()
        );
    }

    @Test
    void analysisCannotBeRetrievedOrConfirmedUnderAnotherSuggestion()
            throws Exception {

        MockHttpSession memberSession =
                login(memberEmail);

        MockHttpSession librarianSession =
                login(librarianEmail);

        Long firstSuggestionId = responseId(
                submitSuggestion(
                        memberSession,
                        catalogTitle
                )
        );

        Long secondSuggestionId = responseId(
                submitSuggestion(
                        memberSession,
                        "Another acquisition request"
                )
        );

        Long analysisId = responseId(
                createAnalysis(
                        librarianSession,
                        firstSuggestionId
                )
        );

        String secondStaffPath =
                STAFF_PATH + "/" + secondSuggestionId;

        mockMvc.perform(
                        get(secondStaffPath
                                + "/analyses/"
                                + analysisId)
                                .session(librarianSession)
                )
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title")
                        .value("AI analysis not found"));

        String foreignAnalysisReview = """
                {
                    "decision": "APPROVED",
                    "reviewedAiResultId": %d,
                    "confirmedCategoryCodes": [],
                    "confirmedDuplicateTitleIds": []
                }
                """.formatted(analysisId);

        mockMvc.perform(
                        post(secondStaffPath + "/review")
                                .session(librarianSession)
                                .with(csrf().asHeader())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(foreignAnalysisReview)
                )
                .andExpect(status().is(422))
                .andExpect(jsonPath("$.detail")
                        .value(
                                "The selected AI analysis is unavailable."
                        ));

        assertPendingWithoutConfirmation(
                firstSuggestionId
        );

        assertPendingWithoutConfirmation(
                secondSuggestionId
        );
    }

    @Test
    void administratorCanCompleteIndependentManualReview()
            throws Exception {

        MockHttpSession memberSession =
                login(memberEmail);

        MockHttpSession administratorSession =
                login(administratorEmail);

        Long suggestionId = responseId(
                submitSuggestion(
                        memberSession,
                        catalogTitle
                )
        );

        String staffDetailsPath =
                STAFF_PATH + "/" + suggestionId;

        mockMvc.perform(
                        get(staffDetailsPath)
                                .session(administratorSession)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status")
                        .value("PENDING"));

        mockMvc.perform(
                        post(staffDetailsPath + "/review")
                                .session(administratorSession)
                                .with(csrf().asHeader())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(manualReviewRequest())
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status")
                        .value("REJECTED"))
                .andExpect(jsonPath("$.reviewedByEmail")
                        .value(administratorEmail))
                .andExpect(jsonPath("$.confirmation")
                        .isMap())
                .andExpect(jsonPath(
                        "$.confirmation.reviewedAiResultId"
                ).value(nullValue()))
                .andExpect(jsonPath(
                        "$.confirmation.confirmedCategories.length()"
                ).value(0))
                .andExpect(jsonPath(
                        "$.confirmation.confirmedDuplicates.length()"
                ).value(0));

        mockMvc.perform(
                        get(MEMBER_PATH + "/" + suggestionId)
                                .session(memberSession)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status")
                        .value("REJECTED"))
                .andExpect(jsonPath("$.reviewNotes")
                        .value("Reviewed independently."));

        assertTrue(
                aiResultRepository
                        .findByPurchaseSuggestion_IdOrderByCreatedAtDescIdDesc(
                                suggestionId
                        )
                        .isEmpty()
        );

        PurchaseSuggestion persisted =
                suggestionRepository.findById(suggestionId)
                        .orElseThrow();

        assertNull(
                persisted.getReviewedAiResultId()
        );

        assertNotNull(
                persisted.getConfirmedCategories()
        );

        assertNotNull(
                persisted.getConfirmedDuplicates()
        );

        assertTrue(
                persisted.getConfirmedCategories().isEmpty()
        );

        assertTrue(
                persisted.getConfirmedDuplicates().isEmpty()
        );
    }

    @Test
    void csrfProtectionPreventsRealDatabaseMutations()
            throws Exception {

        MockHttpSession memberSession =
                login(memberEmail);

        MockHttpSession librarianSession =
                login(librarianEmail);

        String submissionRequest = """
                {
                    "suggestedTitle": "%s",
                    "description": "%s"
                }
                """.formatted(
                catalogTitle,
                DESCRIPTION
        );

        mockMvc.perform(
                        post(MEMBER_PATH)
                                .session(memberSession)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(submissionRequest)
                )
                .andExpect(status().isForbidden());

        assertTrue(
                suggestionRepository
                        .findByMember_IdOrderBySubmittedAtDescIdDesc(
                                memberId
                        )
                        .isEmpty()
        );

        Long suggestionId = responseId(
                submitSuggestion(
                        memberSession,
                        catalogTitle
                )
        );

        String staffDetailsPath =
                STAFF_PATH + "/" + suggestionId;

        mockMvc.perform(
                        post(staffDetailsPath + "/analyses")
                                .session(librarianSession)
                )
                .andExpect(status().isForbidden());

        mockMvc.perform(
                        post(staffDetailsPath + "/review")
                                .session(librarianSession)
                                .with(csrf().useInvalidToken())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(manualReviewRequest())
                )
                .andExpect(status().isForbidden());

        assertPendingWithoutConfirmation(
                suggestionId
        );

        assertTrue(
                aiResultRepository
                        .findByPurchaseSuggestion_IdOrderByCreatedAtDescIdDesc(
                                suggestionId
                        )
                        .isEmpty()
        );
    }

    private MvcResult submitSuggestion(
            MockHttpSession session,
            String title
    ) throws Exception {

        String request = """
                {
                    "suggestedTitle": "%s",
                    "description": "%s"
                }
                """.formatted(
                title,
                DESCRIPTION
        );

        return mockMvc.perform(
                        post(MEMBER_PATH)
                                .session(session)
                                .with(csrf().asHeader())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(request)
                )
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status")
                        .value("PENDING"))
                .andExpect(header().exists("Location"))
                .andReturn();
    }

    private MvcResult createAnalysis(
            MockHttpSession session,
            Long suggestionId
    ) throws Exception {

        return mockMvc.perform(
                        post(STAFF_PATH
                                + "/"
                                + suggestionId
                                + "/analyses")
                                .session(session)
                                .with(csrf().asHeader())
                )
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.processingStatus")
                        .value("COMPLETED"))
                .andExpect(header().exists("Location"))
                .andReturn();
    }

    private Long responseId(
            MvcResult result
    ) throws Exception {

        Number id = JsonPath.read(
                result.getResponse()
                        .getContentAsString(),
                "$.id"
        );

        assertNotNull(id);

        return id.longValue();
    }

    private String manualReviewRequest() {
        return """
                {
                    "decision": "REJECTED",
                    "reviewNotes": "Reviewed independently.",
                    "confirmedCategoryCodes": [],
                    "confirmedDuplicateTitleIds": []
                }
                """;
    }

    private void assertPendingWithoutConfirmation(
            Long suggestionId
    ) {
        PurchaseSuggestion persisted =
                suggestionRepository.findById(suggestionId)
                        .orElseThrow();

        assertEquals(
                PurchaseSuggestionStatus.PENDING,
                persisted.getStatus()
        );

        assertNull(persisted.getReviewedAt());
        assertNull(persisted.getReviewNotes());
        assertNull(persisted.getReviewedAiResultId());
        assertNull(persisted.getConfirmedCategories());
        assertNull(persisted.getConfirmedDuplicates());

        assertNull(
                jdbcTemplate.queryForObject(
                        """
                        SELECT reviewedbyid
                        FROM purchasesuggestions
                        WHERE id = ?
                        """,
                        Long.class,
                        suggestionId
                )
        );
    }

    private MockHttpSession login(
            String email
    ) throws Exception {

        MvcResult result = mockMvc.perform(
                        formLogin()
                                .user(email)
                                .password(PASSWORD)
                )
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/catalog"))
                .andReturn();

        MockHttpSession session = assertInstanceOf(
                MockHttpSession.class,
                result.getRequest().getSession(false)
        );

        SecurityContext context = assertInstanceOf(
                SecurityContext.class,
                session.getAttribute(
                        HttpSessionSecurityContextRepository
                                .SPRING_SECURITY_CONTEXT_KEY
                )
        );

        Authentication authentication =
                context.getAuthentication();

        assertNotNull(authentication);
        assertTrue(authentication.isAuthenticated());

        assertInstanceOf(
                LibraryUserPrincipal.class,
                authentication.getPrincipal()
        );

        assertEquals(
                email,
                authentication.getName()
        );

        return session;
    }

    private Long createAccount(
            String email,
            String roleName
    ) {
        Role role = roleRepository.findByName(roleName)
                .orElseThrow();

        AppUser account = new AppUser(
                email,
                passwordEncoder.encode(PASSWORD),
                "Acquisition REST",
                "Test User"
        );

        account.addRole(role);

        Long accountId = userRepository
                .saveAndFlush(account)
                .getId();

        createdUserIds.add(accountId);

        return accountId;
    }

    private Long createCatalogTitle(
            String title
    ) {
        BookTitle catalogEntry =
                bookTitleRepository.saveAndFlush(
                        new BookTitle(
                                title,
                                "Test Author"
                        )
                );

        Long titleId = catalogEntry.getId();

        createdCatalogTitleIds.add(titleId);

        return titleId;
    }
}