package hr.algebra.librarylendingsystem;

import hr.algebra.librarylendingsystem.security.WebSecurityConfig;
import hr.algebra.librarylendingsystem.service.BookTitleService;
import hr.algebra.librarylendingsystem.service.PurchaseSuggestionService;
import hr.algebra.librarylendingsystem.service.dto.PurchaseSuggestionReviewCommand;
import hr.algebra.librarylendingsystem.web.api.ApiExceptionHandler;
import hr.algebra.librarylendingsystem.web.api.BookTitleApiController;
import hr.algebra.librarylendingsystem.web.api.MemberPurchaseSuggestionApiController;
import hr.algebra.librarylendingsystem.web.api.StaffAcquisitionReviewApiController;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = {
        BookTitleApiController.class,
        MemberPurchaseSuggestionApiController.class,
        StaffAcquisitionReviewApiController.class
})
@Import({
        WebSecurityConfig.class,
        ApiExceptionHandler.class
})
class ApiSecurityProblemDetailTests {

    private static final String CATALOG_PATH =
            "/api/v1/book-titles";

    private static final String MEMBER_PATH =
            "/api/v1/member/purchase-suggestions";

    private static final String REVIEW_PATH =
            "/api/v1/staff/acquisitions/10/review";

    private static final String FORBIDDEN_DETAIL =
            "You are not permitted to perform this operation.";

    private static final String REVIEW_REQUEST = """
            {
                "decision": "APPROVED",
                "confirmedCategoryCodes": [],
                "confirmedDuplicateTitleIds": []
            }
            """;

    private static final String SUBMISSION_REQUEST = """
            {
                "suggestedTitle": "Clean Code",
                "description": "A useful software development book."
            }
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private BookTitleService bookTitleService;

    @MockitoBean
    private PurchaseSuggestionService purchaseSuggestionService;

    @Test
    @WithMockUser(roles = "MEMBER")
    void memberCannotCreateCatalogTitle()
            throws Exception {

        assertForbiddenProblem(
                mockMvc.perform(
                        post(CATALOG_PATH)
                                .with(csrf().asHeader())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{}")
                ),
                CATALOG_PATH
        );

        assertNoServiceInteractions();
    }

    @Test
    @WithMockUser(roles = "MEMBER")
    void memberCannotExecuteStaffReview()
            throws Exception {

        assertForbiddenProblem(
                mockMvc.perform(
                        post(REVIEW_PATH)
                                .with(csrf().asHeader())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(REVIEW_REQUEST)
                ),
                REVIEW_PATH
        );

        assertNoServiceInteractions();
    }

    @Test
    @WithMockUser(roles = "LIBRARIAN")
    void librarianCannotAccessMemberSuggestionHistory()
            throws Exception {

        assertForbiddenProblem(
                mockMvc.perform(
                        get(MEMBER_PATH)
                ),
                MEMBER_PATH
        );

        assertNoServiceInteractions();
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void administratorCannotSubmitMemberSuggestion()
            throws Exception {

        assertForbiddenProblem(
                mockMvc.perform(
                        post(MEMBER_PATH)
                                .with(csrf().asHeader())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(SUBMISSION_REQUEST)
                ),
                MEMBER_PATH
        );

        assertNoServiceInteractions();
    }

    @Test
    @WithMockUser(roles = "LIBRARIAN")
    void missingCsrfOnCatalogWriteReturnsProblemDetail()
            throws Exception {

        assertForbiddenProblem(
                mockMvc.perform(
                        post(CATALOG_PATH)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{}")
                ),
                CATALOG_PATH
        );

        assertNoServiceInteractions();
    }

    @Test
    @WithMockUser(roles = "MEMBER")
    void missingCsrfOnMemberSubmissionReturnsProblemDetail()
            throws Exception {

        assertForbiddenProblem(
                mockMvc.perform(
                        post(MEMBER_PATH)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(SUBMISSION_REQUEST)
                ),
                MEMBER_PATH
        );

        assertNoServiceInteractions();
    }

    @Test
    @WithMockUser(roles = "LIBRARIAN")
    void missingCsrfOnStaffReviewReturnsProblemDetail()
            throws Exception {

        assertForbiddenProblem(
                mockMvc.perform(
                        post(REVIEW_PATH)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(REVIEW_REQUEST)
                ),
                REVIEW_PATH
        );

        assertNoServiceInteractions();
    }

    @Test
    @WithMockUser(roles = "LIBRARIAN")
    void invalidCsrfHeaderReturnsProblemDetail()
            throws Exception {

        assertForbiddenProblem(
                mockMvc.perform(
                        post(REVIEW_PATH)
                                .with(csrf()
                                        .asHeader()
                                        .useInvalidToken())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(REVIEW_REQUEST)
                ),
                REVIEW_PATH
        );

        assertNoServiceInteractions();
    }

    @Test
    @WithMockUser(roles = "MEMBER")
    void invalidCsrfParameterReturnsProblemDetail()
            throws Exception {

        assertForbiddenProblem(
                mockMvc.perform(
                        post(MEMBER_PATH)
                                .with(csrf().useInvalidToken())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(SUBMISSION_REQUEST)
                ),
                MEMBER_PATH
        );

        assertNoServiceInteractions();
    }

    @Test
    void anonymousWriteWithoutCsrfReturnsForbiddenProblem()
            throws Exception {

        assertForbiddenProblem(
                mockMvc.perform(
                        post(MEMBER_PATH)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(SUBMISSION_REQUEST)
                ),
                MEMBER_PATH
        );

        assertNoServiceInteractions();
    }

    @Test
    @WithMockUser(roles = "LIBRARIAN")
    void serviceAccessDenialReturnsGenericProblemDetail()
            throws Exception {

        when(purchaseSuggestionService.review(
                eq(10L),
                any(PurchaseSuggestionReviewCommand.class)
        )).thenThrow(
                new AccessDeniedException(
                        "Internal account authorization details."
                )
        );

        assertForbiddenProblem(
                mockMvc.perform(
                        post(REVIEW_PATH)
                                .with(csrf().asHeader())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(REVIEW_REQUEST)
                ),
                REVIEW_PATH
        )
                .andExpect(content().string(
                        not(containsString(
                                "Internal account authorization details."
                        ))
                ));

        verify(purchaseSuggestionService).review(
                eq(10L),
                any(PurchaseSuggestionReviewCommand.class)
        );

        verifyNoMoreInteractions(
                purchaseSuggestionService
        );

        verifyNoInteractions(bookTitleService);
    }

    @Test
    void anonymousProtectedReadRetainsLoginRedirect()
            throws Exception {

        mockMvc.perform(
                        get(MEMBER_PATH)
                )
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));

        assertNoServiceInteractions();
    }

    @Test
    void anonymousWriteWithValidCsrfRetainsLoginRedirect()
            throws Exception {

        mockMvc.perform(
                        post(REVIEW_PATH)
                                .with(csrf().asHeader())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(REVIEW_REQUEST)
                )
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));

        assertNoServiceInteractions();
    }

    @Test
    @WithMockUser(roles = "MEMBER")
    void forbiddenMvcRequestRetainsDefaultSecurityHandling()
            throws Exception {

        mockMvc.perform(
                        get("/staff/acquisitions")
                )
                .andExpect(status().isForbidden())
                .andExpect(result -> {
                    String contentType =
                            result.getResponse().getContentType();

                    org.junit.jupiter.api.Assertions.assertFalse(
                            contentType != null
                                    && contentType.startsWith(
                                    MediaType.APPLICATION_PROBLEM_JSON_VALUE
                            )
                    );
                });

        assertNoServiceInteractions();
    }

    @Test
    @WithMockUser(roles = "LIBRARIAN")
    void missingCsrfOnMvcRequestRetainsDefaultHandling()
            throws Exception {

        mockMvc.perform(
                        post("/staff/acquisitions/10/review")
                                .contentType(
                                        MediaType.APPLICATION_FORM_URLENCODED
                                )
                                .param("decision", "APPROVED")
                )
                .andExpect(status().isForbidden())
                .andExpect(result -> {
                    String contentType =
                            result.getResponse().getContentType();

                    org.junit.jupiter.api.Assertions.assertFalse(
                            contentType != null
                                    && contentType.startsWith(
                                    MediaType.APPLICATION_PROBLEM_JSON_VALUE
                            )
                    );
                });

        assertNoServiceInteractions();
    }

    @Test
    @WithMockUser(roles = "MEMBER")
    void apiProblemDetailWorksWithNonRootContextPath()
            throws Exception {

        assertForbiddenProblem(
                mockMvc.perform(
                        post("/library" + REVIEW_PATH)
                                .contextPath("/library")
                                .with(csrf().asHeader())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(REVIEW_REQUEST)
                ),
                "/library" + REVIEW_PATH
        );

        assertNoServiceInteractions();
    }

    @Test
    @WithMockUser(roles = "MEMBER")
    void apiDenialRemainsJsonEvenWhenHtmlIsRequested()
            throws Exception {

        assertForbiddenProblem(
                mockMvc.perform(
                        post(REVIEW_PATH)
                                .with(csrf().asHeader())
                                .contentType(MediaType.APPLICATION_JSON)
                                .accept(MediaType.TEXT_HTML)
                                .content(REVIEW_REQUEST)
                ),
                REVIEW_PATH
        );

        assertNoServiceInteractions();
    }

    @Test
    @WithMockUser(roles = "MEMBER")
    void similarNonApiPathDoesNotReceiveApiProblemDetail()
            throws Exception {

        mockMvc.perform(
                        post("/api/v10/example")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{}")
                )
                .andExpect(status().isForbidden())
                .andExpect(result -> {
                    String contentType =
                            result.getResponse().getContentType();

                    org.junit.jupiter.api.Assertions.assertFalse(
                            contentType != null
                                    && contentType.startsWith(
                                    MediaType.APPLICATION_PROBLEM_JSON_VALUE
                            )
                    );
                });

        assertNoServiceInteractions();
    }

    private ResultActions assertForbiddenProblem(
            ResultActions result,
            String expectedInstance
    ) throws Exception {

        return result
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_PROBLEM_JSON
                ))
                .andExpect(jsonPath("$.type")
                        .value("about:blank"))
                .andExpect(jsonPath("$.title")
                        .value("Forbidden"))
                .andExpect(jsonPath("$.status")
                        .value(403))
                .andExpect(jsonPath("$.detail")
                        .value(FORBIDDEN_DETAIL))
                .andExpect(jsonPath("$.instance")
                        .value(expectedInstance))
                .andExpect(jsonPath("$.exception")
                        .doesNotHaveJsonPath())
                .andExpect(jsonPath("$.trace")
                        .doesNotHaveJsonPath())
                .andExpect(jsonPath("$.stackTrace")
                        .doesNotHaveJsonPath())
                .andExpect(header().doesNotExist("Location"));
    }

    private void assertNoServiceInteractions() {
        verifyNoInteractions(
                bookTitleService,
                purchaseSuggestionService
        );
    }
}