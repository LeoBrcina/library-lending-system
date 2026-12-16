package hr.algebra.librarylendingsystem;

import hr.algebra.librarylendingsystem.security.WebSecurityConfig;
import hr.algebra.librarylendingsystem.service.BookTitleService;
import hr.algebra.librarylendingsystem.service.dto.BookTitleCommand;
import hr.algebra.librarylendingsystem.service.dto.BookTitleDetails;
import hr.algebra.librarylendingsystem.service.exception.BookTitleNotFoundException;
import hr.algebra.librarylendingsystem.service.exception.InvalidBookTitleException;
import hr.algebra.librarylendingsystem.web.api.ApiExceptionHandler;
import hr.algebra.librarylendingsystem.web.api.BookTitleApiController;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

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
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(BookTitleApiController.class)
@Import({
        WebSecurityConfig.class,
        ApiExceptionHandler.class
})
class BookTitleApiUpdateControllerTests {

    private static final String ENDPOINT =
            "/api/v1/book-titles/42";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private BookTitleService bookTitleService;

    @Test
    void librarianCanUpdateBookTitle() throws Exception {
        when(bookTitleService.update(
                eq(42L),
                any(BookTitleCommand.class)
        )).thenReturn(sampleUpdatedTitle());

        mockMvc.perform(
                        put(ENDPOINT)
                                .with(user("librarian@library.test")
                                        .roles("LIBRARIAN"))
                                .with(csrf())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(validJson())
                )
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON
                ))
                .andExpect(header().doesNotExist("Location"))
                .andExpect(jsonPath("$.id").value(42))
                .andExpect(jsonPath("$.title")
                        .value("Java Fundamentals Updated"))
                .andExpect(jsonPath("$.authors")
                        .value("Example Author"))
                .andExpect(jsonPath("$.isbn")
                        .value("9780000000001"))
                .andExpect(jsonPath("$.publisher")
                        .value("Updated Publisher"))
                .andExpect(jsonPath("$.publicationYear")
                        .value(2025))
                .andExpect(jsonPath("$.description")
                        .value("Updated Java programming guide."))
                .andExpect(jsonPath("$.active").value(true))
                .andExpect(jsonPath("$.categoryIds[0]")
                        .value(3))
                .andExpect(jsonPath("$.categoryIds[1]")
                        .value(5))
                .andExpect(jsonPath("$.primaryCategoryId")
                        .value(5));

        verify(bookTitleService).update(
                42L,
                new BookTitleCommand(
                        "Java Fundamentals Updated",
                        "Example Author",
                        "9780000000001",
                        "Updated Publisher",
                        2025,
                        "Updated Java programming guide.",
                        List.of(3L, 5L),
                        5L
                )
        );
    }

    @Test
    void administratorCanUpdateBookTitle()
            throws Exception {

        when(bookTitleService.update(
                eq(42L),
                any(BookTitleCommand.class)
        )).thenReturn(sampleUpdatedTitle());

        mockMvc.perform(
                        put(ENDPOINT)
                                .with(user("admin@library.test")
                                        .roles("ADMIN"))
                                .with(csrf())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(validJson())
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(42));
    }

    @Test
    void anonymousVisitorCannotUpdateBookTitle()
            throws Exception {

        mockMvc.perform(
                        put(ENDPOINT)
                                .with(csrf())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(validJson())
                )
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));

        verifyNoInteractions(bookTitleService);
    }

    @Test
    void memberCannotUpdateBookTitle()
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

        verifyNoInteractions(bookTitleService);
    }

    @Test
    void librarianCannotUpdateWithoutCsrf()
            throws Exception {

        mockMvc.perform(
                        put(ENDPOINT)
                                .with(user("librarian@library.test")
                                        .roles("LIBRARIAN"))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(validJson())
                )
                .andExpect(status().isForbidden());

        verifyNoInteractions(bookTitleService);
    }

    @Test
    void missingBookTitleReturnsNotFoundProblem()
            throws Exception {

        when(bookTitleService.update(
                eq(999999L),
                any(BookTitleCommand.class)
        )).thenThrow(
                new BookTitleNotFoundException(999999L)
        );

        mockMvc.perform(
                        put("/api/v1/book-titles/999999")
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
                        .value("Book title not found: 999999"))
                .andExpect(jsonPath("$.instance")
                        .value("/api/v1/book-titles/999999"));
    }

    @Test
    void negativeIdentifierReturnsNotFound()
            throws Exception {

        when(bookTitleService.update(
                eq(-1L),
                any(BookTitleCommand.class)
        )).thenThrow(new BookTitleNotFoundException(-1L));

        mockMvc.perform(
                        put("/api/v1/book-titles/-1")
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
    void nonNumericIdentifierReturnsBadRequest()
            throws Exception {

        mockMvc.perform(
                        put("/api/v1/book-titles/invalid")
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

        verifyNoInteractions(bookTitleService);
    }

    @Test
    void missingRequiredFieldsReturnValidationProblem()
            throws Exception {

        String invalidJson = """
                {
                  "title": "",
                  "authors": " ",
                  "categoryIds": []
                }
                """;

        mockMvc.perform(
                        put(ENDPOINT)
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
                        .value("Invalid book title data"))
                .andExpect(jsonPath("$.detail")
                        .value("Request validation failed."))
                .andExpect(jsonPath(
                        "$.errors[*].field",
                        hasItems(
                                "title",
                                "authors",
                                "categoryIds",
                                "primaryCategoryId"
                        )
                ));

        verifyNoInteractions(bookTitleService);
    }

    @Test
    void invalidYearAndCategoryIdentifiersReturnBadRequest()
            throws Exception {

        String invalidJson = """
                {
                  "title": "Invalid Book",
                  "authors": "Example Author",
                  "publicationYear": 1449,
                  "categoryIds": [0],
                  "primaryCategoryId": 0
                }
                """;

        mockMvc.perform(
                        put(ENDPOINT)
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
                        hasItems(
                                "publicationYear",
                                "primaryCategoryId"
                        )
                ));

        verifyNoInteractions(bookTitleService);
    }

    @Test
    void serviceBusinessValidationReturnsBadRequest()
            throws Exception {

        when(bookTitleService.update(
                eq(42L),
                any(BookTitleCommand.class)
        )).thenThrow(new InvalidBookTitleException(
                "The primary category must be one of the selected categories."
        ));

        mockMvc.perform(
                        put(ENDPOINT)
                                .with(user("librarian@library.test")
                                        .roles("LIBRARIAN"))
                                .with(csrf())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(validJson())
                )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.title")
                        .value("Invalid book title data"))
                .andExpect(jsonPath("$.detail").value(
                        "The primary category must be one of the selected categories."
                ));

        verify(bookTitleService).update(
                eq(42L),
                any(BookTitleCommand.class)
        );
    }

    @Test
    void malformedJsonReturnsBadRequest()
            throws Exception {

        mockMvc.perform(
                        put(ENDPOINT)
                                .with(user("librarian@library.test")
                                        .roles("LIBRARIAN"))
                                .with(csrf())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"title\":")
                )
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_PROBLEM_JSON
                ))
                .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(bookTitleService);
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

        verifyNoInteractions(bookTitleService);
    }

    private String validJson() {
        return """
                {
                  "title": "Java Fundamentals Updated",
                  "authors": "Example Author",
                  "isbn": "9780000000001",
                  "publisher": "Updated Publisher",
                  "publicationYear": 2025,
                  "description": "Updated Java programming guide.",
                  "categoryIds": [3, 5],
                  "primaryCategoryId": 5
                }
                """;
    }

    private BookTitleDetails sampleUpdatedTitle() {
        return new BookTitleDetails(
                42L,
                "Java Fundamentals Updated",
                "Example Author",
                "9780000000001",
                "Updated Publisher",
                2025,
                "Updated Java programming guide.",
                true,
                List.of(3L, 5L),
                5L
        );
    }
}
