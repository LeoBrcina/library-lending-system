package hr.algebra.librarylendingsystem;

import hr.algebra.librarylendingsystem.security.WebSecurityConfig;
import hr.algebra.librarylendingsystem.service.BookCopyService;
import hr.algebra.librarylendingsystem.service.dto.BookCopyCommand;
import hr.algebra.librarylendingsystem.service.dto.BookCopyDetails;
import hr.algebra.librarylendingsystem.service.exception.BookTitleNotFoundException;
import hr.algebra.librarylendingsystem.service.exception.DuplicateInventoryCodeException;
import hr.algebra.librarylendingsystem.service.exception.InvalidBookCopyException;
import hr.algebra.librarylendingsystem.web.api.ApiExceptionHandler;
import hr.algebra.librarylendingsystem.web.api.BookCopyApiController;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.time.ZoneId;

import static org.hamcrest.Matchers.hasItems;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(BookCopyApiController.class)
@Import({
        WebSecurityConfig.class,
        ApiExceptionHandler.class
})
class BookCopyApiCreateControllerTests {

    private static final String ENDPOINT =
            "/api/v1/book-titles/10/copies";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private BookCopyService bookCopyService;

    @Test
    void librarianCanCreateAvailableCopy() throws Exception {
        when(bookCopyService.create(
                eq(10L),
                any(BookCopyCommand.class)
        )).thenReturn(availableCopy());

        mockMvc.perform(
                        post(ENDPOINT)
                                .with(user("librarian@library.test")
                                        .roles("LIBRARIAN"))
                                .with(csrf())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(validJson())
                )
                .andExpect(status().isCreated())
                .andExpect(header().string(
                        "Location",
                        "/api/v1/book-titles/10/copies/21"
                ))
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON
                ))
                .andExpect(jsonPath("$.id").value(21))
                .andExpect(jsonPath("$.bookTitleId").value(10))
                .andExpect(jsonPath("$.inventoryCode")
                        .value("LIB-REST-001"))
                .andExpect(jsonPath("$.copyCondition")
                        .value("GOOD"))
                .andExpect(jsonPath("$.status")
                        .value("AVAILABLE"))
                .andExpect(jsonPath("$.acquiredAt")
                        .value("2026-11-12"));

        verify(bookCopyService).create(
                10L,
                new BookCopyCommand(
                        "LIB-REST-001",
                        "GOOD",
                        LocalDate.of(2026, 11, 12)
                )
        );
    }

    @Test
    void administratorCanCreateDamagedCopy()
            throws Exception {

        when(bookCopyService.create(
                eq(10L),
                any(BookCopyCommand.class)
        )).thenReturn(new BookCopyDetails(
                22L,
                10L,
                "LIB-REST-002",
                "DAMAGED",
                "MAINTENANCE",
                null
        ));

        String json = """
                {
                  "inventoryCode": "LIB-REST-002",
                  "copyCondition": "DAMAGED"
                }
                """;

        mockMvc.perform(
                        post(ENDPOINT)
                                .with(user("admin@library.test")
                                        .roles("ADMIN"))
                                .with(csrf())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(json)
                )
                .andExpect(status().isCreated())
                .andExpect(header().string(
                        "Location",
                        "/api/v1/book-titles/10/copies/22"
                ))
                .andExpect(jsonPath("$.copyCondition")
                        .value("DAMAGED"))
                .andExpect(jsonPath("$.status")
                        .value("MAINTENANCE"))
                .andExpect(jsonPath("$.acquiredAt")
                        .doesNotExist());

        verify(bookCopyService).create(
                10L,
                new BookCopyCommand(
                        "LIB-REST-002",
                        "DAMAGED",
                        null
                )
        );
    }

    @Test
    void anonymousVisitorCannotCreateCopy()
            throws Exception {

        mockMvc.perform(
                        post(ENDPOINT)
                                .with(csrf())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(validJson())
                )
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));

        verifyNoInteractions(bookCopyService);
    }

    @Test
    void memberCannotCreateCopy()
            throws Exception {

        mockMvc.perform(
                        post(ENDPOINT)
                                .with(user("member@library.test")
                                        .roles("MEMBER"))
                                .with(csrf())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(validJson())
                )
                .andExpect(status().isForbidden());

        verifyNoInteractions(bookCopyService);
    }

    @Test
    void librarianCannotCreateWithoutCsrf()
            throws Exception {

        mockMvc.perform(
                        post(ENDPOINT)
                                .with(user("librarian@library.test")
                                        .roles("LIBRARIAN"))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(validJson())
                )
                .andExpect(status().isForbidden());

        verifyNoInteractions(bookCopyService);
    }

    @Test
    void missingRequiredFieldsReturnValidationProblem()
            throws Exception {

        String invalidJson = """
                {
                  "inventoryCode": " ",
                  "copyCondition": ""
                }
                """;

        mockMvc.perform(
                        post(ENDPOINT)
                                .with(user("librarian@library.test")
                                        .roles("LIBRARIAN"))
                                .with(csrf())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(invalidJson)
                )
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_PROBLEM_JSON
                ))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.title")
                        .value("Invalid book copy data"))
                .andExpect(jsonPath("$.detail")
                        .value("Request validation failed."))
                .andExpect(jsonPath("$.instance")
                        .value(ENDPOINT))
                .andExpect(jsonPath(
                        "$.errors[*].field",
                        hasItems(
                                "inventoryCode",
                                "copyCondition"
                        )
                ));

        verifyNoInteractions(bookCopyService);
    }

    @Test
    void invalidPhysicalConditionReturnsBadRequest()
            throws Exception {

        String invalidJson = """
                {
                  "inventoryCode": "LIB-REST-001",
                  "copyCondition": "BROKEN"
                }
                """;

        mockMvc.perform(
                        post(ENDPOINT)
                                .with(user("librarian@library.test")
                                        .roles("LIBRARIAN"))
                                .with(csrf())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(invalidJson)
                )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath(
                        "$.errors[*].field",
                        hasItems("copyCondition")
                ));

        verifyNoInteractions(bookCopyService);
    }

    @Test
    void futureAcquisitionDateReturnsBadRequest()
            throws Exception {

        LocalDate futureDate = LocalDate.now(
                ZoneId.of("Europe/Zagreb")
        ).plusDays(3);

        String json = """
                {
                  "inventoryCode": "LIB-REST-001",
                  "copyCondition": "GOOD",
                  "acquiredAt": "%s"
                }
                """.formatted(futureDate);

        mockMvc.perform(
                        post(ENDPOINT)
                                .with(user("librarian@library.test")
                                        .roles("LIBRARIAN"))
                                .with(csrf())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(json)
                )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath(
                        "$.errors[*].field",
                        hasItems("acquiredAt")
                ));

        verifyNoInteractions(bookCopyService);
    }

    @Test
    void missingParentBookTitleReturnsNotFound()
            throws Exception {

        when(bookCopyService.create(
                eq(999L),
                any(BookCopyCommand.class)
        )).thenThrow(new BookTitleNotFoundException(999L));

        mockMvc.perform(
                        post("/api/v1/book-titles/999/copies")
                                .with(user("librarian@library.test")
                                        .roles("LIBRARIAN"))
                                .with(csrf())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(validJson())
                )
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_PROBLEM_JSON
                ))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.title")
                        .value("Book title not found"))
                .andExpect(jsonPath("$.detail")
                        .value("Book title not found: 999"));

        verify(bookCopyService).create(
                eq(999L),
                any(BookCopyCommand.class)
        );
    }

    @Test
    void negativeParentIdentifierReturnsNotFound()
            throws Exception {

        when(bookCopyService.create(
                eq(-1L),
                any(BookCopyCommand.class)
        )).thenThrow(new BookTitleNotFoundException(-1L));

        mockMvc.perform(
                        post("/api/v1/book-titles/-1/copies")
                                .with(user("librarian@library.test")
                                        .roles("LIBRARIAN"))
                                .with(csrf())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(validJson())
                )
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.detail")
                        .value("Book title not found: -1"));
    }

    @Test
    void malformedParentIdentifierReturnsBadRequest()
            throws Exception {

        mockMvc.perform(
                        post("/api/v1/book-titles/invalid/copies")
                                .with(user("librarian@library.test")
                                        .roles("LIBRARIAN"))
                                .with(csrf())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(validJson())
                )
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_PROBLEM_JSON
                ))
                .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(bookCopyService);
    }

    @Test
    void duplicateInventoryCodeReturnsConflict()
            throws Exception {

        when(bookCopyService.create(
                eq(10L),
                any(BookCopyCommand.class)
        )).thenThrow(
                new DuplicateInventoryCodeException("LIB-REST-001")
        );

        mockMvc.perform(
                        post(ENDPOINT)
                                .with(user("librarian@library.test")
                                        .roles("LIBRARIAN"))
                                .with(csrf())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(validJson())
                )
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_PROBLEM_JSON
                ))
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.title")
                        .value("Inventory code conflict"))
                .andExpect(jsonPath("$.detail")
                        .value(
                                "Inventory code already exists: LIB-REST-001"
                        ));

        verify(bookCopyService).create(
                eq(10L),
                any(BookCopyCommand.class)
        );
    }

    @Test
    void inactiveBookTitleRejectsCopyCreation()
            throws Exception {

        String message =
                "Cannot add physical copies to an inactive book title.";

        when(bookCopyService.create(
                eq(10L),
                any(BookCopyCommand.class)
        )).thenThrow(new InvalidBookCopyException(message));

        mockMvc.perform(
                        post(ENDPOINT)
                                .with(user("librarian@library.test")
                                        .roles("LIBRARIAN"))
                                .with(csrf())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(validJson())
                )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.title")
                        .value("Invalid book copy data"))
                .andExpect(jsonPath("$.detail").value(message));

        verify(bookCopyService).create(
                eq(10L),
                any(BookCopyCommand.class)
        );
    }

    @Test
    void malformedJsonReturnsBadRequest()
            throws Exception {

        mockMvc.perform(
                        post(ENDPOINT)
                                .with(user("librarian@library.test")
                                        .roles("LIBRARIAN"))
                                .with(csrf())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"inventoryCode\":")
                )
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_PROBLEM_JSON
                ))
                .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(bookCopyService);
    }

    @Test
    void unsupportedContentTypeReturns415()
            throws Exception {

        mockMvc.perform(
                        post(ENDPOINT)
                                .with(user("librarian@library.test")
                                        .roles("LIBRARIAN"))
                                .with(csrf())
                                .contentType(MediaType.TEXT_PLAIN)
                                .content("Invalid text payload")
                )
                .andExpect(status().isUnsupportedMediaType());

        verifyNoInteractions(bookCopyService);
    }

    private String validJson() {
        return """
                {
                  "inventoryCode": "LIB-REST-001",
                  "copyCondition": "GOOD",
                  "acquiredAt": "2026-11-12"
                }
                """;
    }

    private BookCopyDetails availableCopy() {
        return new BookCopyDetails(
                21L,
                10L,
                "LIB-REST-001",
                "GOOD",
                "AVAILABLE",
                LocalDate.of(2026, 11, 12)
        );
    }
}
