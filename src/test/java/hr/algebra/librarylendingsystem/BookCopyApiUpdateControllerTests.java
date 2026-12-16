package hr.algebra.librarylendingsystem;

import hr.algebra.librarylendingsystem.security.WebSecurityConfig;
import hr.algebra.librarylendingsystem.service.BookCopyService;
import hr.algebra.librarylendingsystem.service.dto.BookCopyCommand;
import hr.algebra.librarylendingsystem.service.dto.BookCopyDetails;
import hr.algebra.librarylendingsystem.service.exception.BookCopyNotFoundException;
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
import org.springframework.test.web.servlet.ResultActions;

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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(BookCopyApiController.class)
@Import({
        WebSecurityConfig.class,
        ApiExceptionHandler.class
})
class BookCopyApiUpdateControllerTests {

    private static final String ENDPOINT =
            "/api/v1/book-titles/10/copies/21";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private BookCopyService bookCopyService;

    @Test
    void librarianCanUpdateAvailableCopy()
            throws Exception {

        when(bookCopyService.update(
                eq(10L),
                eq(21L),
                any(BookCopyCommand.class)
        )).thenReturn(updatedCopy());

        librarianPut(ENDPOINT, validJson())
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON
                ))
                .andExpect(jsonPath("$.id").value(21))
                .andExpect(jsonPath("$.bookTitleId").value(10))
                .andExpect(jsonPath("$.inventoryCode")
                        .value("REST-COPY-001-UPDATED"))
                .andExpect(jsonPath("$.copyCondition")
                        .value("FAIR"))
                .andExpect(jsonPath("$.status")
                        .value("AVAILABLE"))
                .andExpect(jsonPath("$.acquiredAt")
                        .value("2026-11-12"));

        verify(bookCopyService).update(
                10L,
                21L,
                new BookCopyCommand(
                        "REST-COPY-001-UPDATED",
                        "FAIR",
                        LocalDate.of(2026, 11, 12)
                )
        );
    }

    @Test
    void administratorCanUpdateCopy()
            throws Exception {

        when(bookCopyService.update(
                eq(10L),
                eq(21L),
                any(BookCopyCommand.class)
        )).thenReturn(updatedCopy());

        mockMvc.perform(
                        put(ENDPOINT)
                                .with(user("admin@library.test")
                                        .roles("ADMIN"))
                                .with(csrf())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(validJson())
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(21));

        verify(bookCopyService).update(
                eq(10L),
                eq(21L),
                any(BookCopyCommand.class)
        );
    }

    @Test
    void damagedConditionCanReturnMaintenanceStatus()
            throws Exception {

        when(bookCopyService.update(
                eq(10L),
                eq(21L),
                any(BookCopyCommand.class)
        )).thenReturn(new BookCopyDetails(
                21L,
                10L,
                "REST-COPY-001-UPDATED",
                "DAMAGED",
                "MAINTENANCE",
                null
        ));

        String json = """
                {
                  "inventoryCode": "REST-COPY-001-UPDATED",
                  "copyCondition": "DAMAGED"
                }
                """;

        librarianPut(ENDPOINT, json)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.copyCondition")
                        .value("DAMAGED"))
                .andExpect(jsonPath("$.status")
                        .value("MAINTENANCE"));
    }

    @Test
    void repairedCopyCanRemainInMaintenance()
            throws Exception {

        when(bookCopyService.update(
                eq(10L),
                eq(21L),
                any(BookCopyCommand.class)
        )).thenReturn(new BookCopyDetails(
                21L,
                10L,
                "REST-COPY-001-UPDATED",
                "GOOD",
                "MAINTENANCE",
                null
        ));

        String json = """
                {
                  "inventoryCode": "REST-COPY-001-UPDATED",
                  "copyCondition": "GOOD"
                }
                """;

        librarianPut(ENDPOINT, json)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.copyCondition")
                        .value("GOOD"))
                .andExpect(jsonPath("$.status")
                        .value("MAINTENANCE"));
    }

    @Test
    void anonymousVisitorCannotUpdateCopy()
            throws Exception {

        mockMvc.perform(
                        put(ENDPOINT)
                                .with(csrf())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(validJson())
                )
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));

        verifyNoInteractions(bookCopyService);
    }

    @Test
    void memberCannotUpdateCopy()
            throws Exception {

        mockMvc.perform(
                        put(ENDPOINT)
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
    void updateWithoutCsrfIsForbidden()
            throws Exception {

        mockMvc.perform(
                        put(ENDPOINT)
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

        librarianPut(ENDPOINT, invalidJson)
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_PROBLEM_JSON
                ))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.title")
                        .value("Invalid book copy data"))
                .andExpect(jsonPath("$.detail")
                        .value("Request validation failed."))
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
                  "inventoryCode": "REST-COPY-001-UPDATED",
                  "copyCondition": "BROKEN"
                }
                """;

        librarianPut(ENDPOINT, invalidJson)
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
                  "inventoryCode": "REST-COPY-001-UPDATED",
                  "copyCondition": "FAIR",
                  "acquiredAt": "%s"
                }
                """.formatted(futureDate);

        librarianPut(ENDPOINT, json)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath(
                        "$.errors[*].field",
                        hasItems("acquiredAt")
                ));

        verifyNoInteractions(bookCopyService);
    }

    @Test
    void duplicateInventoryCodeReturnsConflict()
            throws Exception {

        when(bookCopyService.update(
                eq(10L),
                eq(21L),
                any(BookCopyCommand.class)
        )).thenThrow(
                new DuplicateInventoryCodeException(
                        "REST-COPY-001-UPDATED"
                )
        );

        librarianPut(ENDPOINT, validJson())
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_PROBLEM_JSON
                ))
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.title")
                        .value("Inventory code conflict"))
                .andExpect(jsonPath("$.detail")
                        .value(
                                "Inventory code already exists: " +
                                        "REST-COPY-001-UPDATED"
                        ));

        verify(bookCopyService).update(
                eq(10L),
                eq(21L),
                any(BookCopyCommand.class)
        );
    }

    @Test
    void missingParentBookTitleReturnsNotFound()
            throws Exception {

        when(bookCopyService.update(
                eq(999L),
                eq(21L),
                any(BookCopyCommand.class)
        )).thenThrow(
                new BookTitleNotFoundException(999L)
        );

        librarianPut(
                "/api/v1/book-titles/999/copies/21",
                validJson()
        )
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.title")
                        .value("Book title not found"))
                .andExpect(jsonPath("$.detail")
                        .value("Book title not found: 999"));
    }

    @Test
    void missingPhysicalCopyReturnsNotFound()
            throws Exception {

        when(bookCopyService.update(
                eq(10L),
                eq(999L),
                any(BookCopyCommand.class)
        )).thenThrow(
                new BookCopyNotFoundException(999L)
        );

        librarianPut(
                "/api/v1/book-titles/10/copies/999",
                validJson()
        )
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.title")
                        .value("Book copy not found"))
                .andExpect(jsonPath("$.detail")
                        .value("Book copy not found: 999"));
    }

    @Test
    void copyBelongingToDifferentTitleReturnsNotFound()
            throws Exception {

        when(bookCopyService.update(
                eq(11L),
                eq(21L),
                any(BookCopyCommand.class)
        )).thenThrow(
                new BookCopyNotFoundException(21L)
        );

        librarianPut(
                "/api/v1/book-titles/11/copies/21",
                validJson()
        )
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.detail")
                        .value("Book copy not found: 21"));
    }

    @Test
    void protectedCirculationStatusRejectsUpdate()
            throws Exception {

        String message =
                "Cannot edit a copy while it is on loan, " +
                        "reserved or withdrawn.";

        when(bookCopyService.update(
                eq(10L),
                eq(21L),
                any(BookCopyCommand.class)
        )).thenThrow(
                new InvalidBookCopyException(message)
        );

        librarianPut(ENDPOINT, validJson())
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.title")
                        .value("Invalid book copy data"))
                .andExpect(jsonPath("$.detail").value(message));
    }

    @Test
    void malformedParentIdentifierReturnsBadRequest()
            throws Exception {

        librarianPut(
                "/api/v1/book-titles/invalid/copies/21",
                validJson()
        )
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_PROBLEM_JSON
                ))
                .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(bookCopyService);
    }

    @Test
    void malformedCopyIdentifierReturnsBadRequest()
            throws Exception {

        librarianPut(
                "/api/v1/book-titles/10/copies/invalid",
                validJson()
        )
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_PROBLEM_JSON
                ))
                .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(bookCopyService);
    }

    @Test
    void malformedJsonReturnsBadRequest()
            throws Exception {

        librarianPut(ENDPOINT, "{\"inventoryCode\":")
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
                        put(ENDPOINT)
                                .with(user("librarian@library.test")
                                        .roles("LIBRARIAN"))
                                .with(csrf())
                                .contentType(MediaType.TEXT_PLAIN)
                                .content("Invalid text payload")
                )
                .andExpect(status().isUnsupportedMediaType());

        verifyNoInteractions(bookCopyService);
    }

    private ResultActions librarianPut(
            String endpoint,
            String json
    ) throws Exception {
        return mockMvc.perform(
                put(endpoint)
                        .with(user("librarian@library.test")
                                .roles("LIBRARIAN"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json)
        );
    }

    private String validJson() {
        return """
                {
                  "inventoryCode": "REST-COPY-001-UPDATED",
                  "copyCondition": "FAIR",
                  "acquiredAt": "2026-11-12"
                }
                """;
    }

    private BookCopyDetails updatedCopy() {
        return new BookCopyDetails(
                21L,
                10L,
                "REST-COPY-001-UPDATED",
                "FAIR",
                "AVAILABLE",
                LocalDate.of(2026, 11, 12)
        );
    }
}
