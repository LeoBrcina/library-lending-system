package hr.algebra.librarylendingsystem;

import hr.algebra.librarylendingsystem.domain.PurchaseSuggestionStatus;
import hr.algebra.librarylendingsystem.security.WebSecurityConfig;
import hr.algebra.librarylendingsystem.service.PurchaseSuggestionService;
import hr.algebra.librarylendingsystem.service.dto.PurchaseSuggestionReviewCommand;
import hr.algebra.librarylendingsystem.service.dto.PurchaseSuggestionReviewDetails;
import hr.algebra.librarylendingsystem.service.dto.PurchaseSuggestionReviewDetails.ConfirmationDetails;
import hr.algebra.librarylendingsystem.web.api.ApiExceptionHandler;
import hr.algebra.librarylendingsystem.web.api.StaffAcquisitionReviewApiController;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.time.OffsetDateTime;
import java.util.List;

import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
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
class PurchaseSuggestionReviewJsonContractTests {

    private static final String PATH =
            "/api/v1/staff/acquisitions/10/review";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PurchaseSuggestionService purchaseSuggestionService;

    @BeforeEach
    void setUp() {
        when(purchaseSuggestionService.review(
                eq(10L),
                any(PurchaseSuggestionReviewCommand.class)
        )).thenReturn(
                new PurchaseSuggestionReviewDetails(
                        10L,
                        100L,
                        "member@library.test",
                        "Clean Code",
                        "A useful addition to the library.",
                        PurchaseSuggestionStatus.APPROVED,
                        OffsetDateTime.parse(
                                "2026-12-22T10:00:00Z"
                        ),
                        200L,
                        "librarian@library.test",
                        OffsetDateTime.parse(
                                "2026-12-22T12:00:00Z"
                        ),
                        null,
                        new ConfirmationDetails(
                                null,
                                List.of(),
                                List.of()
                        )
                )
        );
    }

    @Test
    void integerAnalysisIdentifierIsAccepted()
            throws Exception {

        submit(request("101", "[]"))
                .andExpect(status().isOk());

        verify(purchaseSuggestionService).review(
                10L,
                new PurchaseSuggestionReviewCommand(
                        PurchaseSuggestionStatus.APPROVED,
                        null,
                        101L,
                        List.of(),
                        List.of()
                )
        );
    }

    @Test
    void integerDuplicateIdentifiersAreAccepted()
            throws Exception {

        submit(request("null", "[42, 43]"))
                .andExpect(status().isOk());

        verify(purchaseSuggestionService).review(
                10L,
                new PurchaseSuggestionReviewCommand(
                        PurchaseSuggestionStatus.APPROVED,
                        null,
                        null,
                        List.of(),
                        List.of(42L, 43L)
                )
        );
    }

    @Test
    void explicitNullAnalysisIdentifierAllowsManualReview()
            throws Exception {

        submit(request("null", "[]"))
                .andExpect(status().isOk());

        verify(purchaseSuggestionService).review(
                10L,
                new PurchaseSuggestionReviewCommand(
                        PurchaseSuggestionStatus.APPROVED,
                        null,
                        null,
                        List.of(),
                        List.of()
                )
        );
    }

    @Test
    void omittedAnalysisIdentifierAllowsManualReview()
            throws Exception {

        submit("""
                {
                    "decision": "APPROVED",
                    "confirmedCategoryCodes": [],
                    "confirmedDuplicateTitleIds": []
                }
                """)
                .andExpect(status().isOk());

        verify(purchaseSuggestionService).review(
                10L,
                new PurchaseSuggestionReviewCommand(
                        PurchaseSuggestionStatus.APPROVED,
                        null,
                        null,
                        List.of(),
                        List.of()
                )
        );
    }

    @Test
    void fractionalAnalysisIdentifierIsRejected()
            throws Exception {

        assertRejected(
                request("101.7", "[]")
        );
    }

    @Test
    void fractionalDuplicateIdentifierIsRejected()
            throws Exception {

        assertRejected(
                request("null", "[42.9]")
        );
    }

    @Test
    void decimalAnalysisIdentifierIsRejectedEvenWhenIntegral()
            throws Exception {

        assertRejected(
                request("101.0", "[]")
        );
    }

    @Test
    void decimalDuplicateIdentifierIsRejectedEvenWhenIntegral()
            throws Exception {

        assertRejected(
                request("null", "[42.0]")
        );
    }

    @Test
    void quotedAnalysisIdentifierIsRejected()
            throws Exception {

        assertRejected(
                request("\"101\"", "[]")
        );
    }

    @Test
    void quotedDuplicateIdentifierIsRejected()
            throws Exception {

        assertRejected(
                request("null", "[\"42\"]")
        );
    }

    @Test
    void scientificNotationAnalysisIdentifierIsRejected()
            throws Exception {

        assertRejected(
                request("1e2", "[]")
        );
    }

    @Test
    void scientificNotationDuplicateIdentifierIsRejected()
            throws Exception {

        assertRejected(
                request("null", "[4.2e1]")
        );
    }

    @Test
    void booleanAnalysisIdentifierIsRejected()
            throws Exception {

        assertRejected(
                request("true", "[]")
        );
    }

    @Test
    void booleanDuplicateIdentifierIsRejected()
            throws Exception {

        assertRejected(
                request("null", "[true]")
        );
    }

    @Test
    void overflowingAnalysisIdentifierIsRejected()
            throws Exception {

        assertRejected(
                request(
                        "9223372036854775808",
                        "[]"
                )
        );
    }

    @Test
    void overflowingDuplicateIdentifierIsRejected()
            throws Exception {

        assertRejected(
                request(
                        "null",
                        "[9223372036854775808]"
                )
        );
    }

    @Test
    void negativeAnalysisIdentifierIsRejected()
            throws Exception {

        assertRejected(
                request("-101", "[]")
        );
    }

    @Test
    void negativeDuplicateIdentifierIsRejected()
            throws Exception {

        assertRejected(
                request("null", "[-42]")
        );
    }

    @Test
    void zeroAnalysisIdentifierIsRejected()
            throws Exception {

        assertRejected(
                request("0", "[]")
        );
    }

    @Test
    void zeroDuplicateIdentifierIsRejected()
            throws Exception {

        assertRejected(
                request("null", "[0]")
        );
    }

    @Test
    void nullDuplicateIdentifierIsRejected()
            throws Exception {

        assertRejected(
                request("null", "[null]")
        );
    }

    @Test
    void mixedValidAndFractionalDuplicateIdentifiersAreRejected()
            throws Exception {

        assertRejected(
                request("101", "[42, 43.9]")
        );
    }

    @Test
    void maximumLongAnalysisIdentifierIsStructurallyAccepted()
            throws Exception {

        submit(
                request(
                        "9223372036854775807",
                        "[]"
                )
        )
                .andExpect(status().isOk());

        verify(purchaseSuggestionService).review(
                10L,
                new PurchaseSuggestionReviewCommand(
                        PurchaseSuggestionStatus.APPROVED,
                        null,
                        Long.MAX_VALUE,
                        List.of(),
                        List.of()
                )
        );
    }

    @Test
    void maximumLongDuplicateIdentifierIsStructurallyAccepted()
            throws Exception {

        submit(
                request(
                        "null",
                        "[9223372036854775807]"
                )
        )
                .andExpect(status().isOk());

        verify(purchaseSuggestionService).review(
                10L,
                new PurchaseSuggestionReviewCommand(
                        PurchaseSuggestionStatus.APPROVED,
                        null,
                        null,
                        List.of(),
                        List.of(Long.MAX_VALUE)
                )
        );
    }

    @Test
    void emptyStringAnalysisIdentifierIsRejected()
            throws Exception {

        assertRejected(
                request("\"\"", "[]")
        );
    }

    @Test
    void emptyStringDuplicateIdentifierIsRejected()
            throws Exception {

        assertRejected(
                request("null", "[\"\"]")
        );
    }

    private String request(
            String analysisIdentifier,
            String duplicateIdentifiers
    ) {
        return """
                {
                    "decision": "APPROVED",
                    "reviewedAiResultId": %s,
                    "confirmedCategoryCodes": [],
                    "confirmedDuplicateTitleIds": %s
                }
                """.formatted(
                analysisIdentifier,
                duplicateIdentifiers
        );
    }

    private ResultActions submit(
            String request
    ) throws Exception {

        return mockMvc.perform(
                post(PATH)
                        .with(csrf().asHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request)
        );
    }

    private void assertRejected(
            String request
    ) throws Exception {

        submit(request)
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(
                purchaseSuggestionService
        );
    }
}