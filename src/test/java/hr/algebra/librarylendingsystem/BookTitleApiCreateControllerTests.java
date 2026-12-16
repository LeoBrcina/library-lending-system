package hr.algebra.librarylendingsystem;

import hr.algebra.librarylendingsystem.security.WebSecurityConfig;
import hr.algebra.librarylendingsystem.service.BookTitleService;
import hr.algebra.librarylendingsystem.service.dto.BookTitleCommand;
import hr.algebra.librarylendingsystem.service.dto.BookTitleDetails;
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

@WebMvcTest(BookTitleApiController.class)
@Import({
        WebSecurityConfig.class,
        ApiExceptionHandler.class
})
class BookTitleApiCreateControllerTests {

    private static final String ENDPOINT =
            "/api/v1/book-titles";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private BookTitleService bookTitleService;

    @Test
    void librarianCanCreateBookTitle() throws Exception {
        when(bookTitleService.create(
                any(BookTitleCommand.class)
        )).thenReturn(sampleCreatedTitle());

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
                        "/api/v1/book-titles/42"
                ))
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON
                ))
                .andExpect(jsonPath("$.id").value(42))
                .andExpect(jsonPath("$.title")
                        .value("Java Fundamentals"))
                .andExpect(jsonPath("$.authors")
                        .value("Example Author"))
                .andExpect(jsonPath("$.isbn")
                        .value("9780000000001"))
                .andExpect(jsonPath("$.publisher")
                        .value("Example Publisher"))
                .andExpect(jsonPath("$.publicationYear")
                        .value(2024))
                .andExpect(jsonPath("$.description")
                        .value("Introduction to Java programming."))
                .andExpect(jsonPath("$.active").value(true))
                .andExpect(jsonPath("$.categoryIds[0]")
                        .value(3))
                .andExpect(jsonPath("$.categoryIds[1]")
                        .value(5))
                .andExpect(jsonPath("$.primaryCategoryId")
                        .value(3));

        verify(bookTitleService).create(
                new BookTitleCommand(
                        "Java Fundamentals",
                        "Example Author",
                        "9780000000001",
                        "Example Publisher",
                        2024,
                        "Introduction to Java programming.",
                        List.of(3L, 5L),
                        3L
                )
        );
    }

    @Test
    void administratorCanCreateBookTitle()
            throws Exception {

        when(bookTitleService.create(
                any(BookTitleCommand.class)
        )).thenReturn(sampleCreatedTitle());

        mockMvc.perform(
                        post(ENDPOINT)
                                .with(user("admin@library.test")
                                        .roles("ADMIN"))
                                .with(csrf())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(validJson())
                )
                .andExpect(status().isCreated())
                .andExpect(header().string(
                        "Location",
                        "/api/v1/book-titles/42"
                ));
    }

    @Test
    void anonymousVisitorCannotCreateBookTitle()
            throws Exception {

        mockMvc.perform(
                        post(ENDPOINT)
                                .with(csrf())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(validJson())
                )
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));

        verifyNoInteractions(bookTitleService);
    }

    @Test
    void memberCannotCreateBookTitle()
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

        verifyNoInteractions(bookTitleService);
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

        verifyNoInteractions(bookTitleService);
    }

    @Test
    void missingRequiredFieldsReturnValidationProblem()
            throws Exception {

        String invalidJson = """
                {
                  "title": " ",
                  "authors": "",
                  "categoryIds": []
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
                        .value("Invalid book title data"))
                .andExpect(jsonPath("$.detail")
                        .value("Request validation failed."))
                .andExpect(jsonPath("$.instance")
                        .value(ENDPOINT))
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
    void invalidYearAndIdentifiersReturnBadRequest()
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
                        hasItems(
                                "publicationYear",
                                "primaryCategoryId"
                        )
                ));

        verifyNoInteractions(bookTitleService);
    }

    @Test
    void primaryCategoryOutsideSelectionReturnsBadRequest()
            throws Exception {

        when(bookTitleService.create(
                any(BookTitleCommand.class)
        )).thenThrow(new InvalidBookTitleException(
                "The primary category must be one of the selected categories."
        ));

        mockMvc.perform(
                        post(ENDPOINT)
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
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.title")
                        .value("Invalid book title data"))
                .andExpect(jsonPath("$.detail").value(
                        "The primary category must be one of the selected categories."
                ));

        verify(bookTitleService).create(
                any(BookTitleCommand.class)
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
                                .content("{\"title\":")
                )
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_PROBLEM_JSON
                ))
                .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(bookTitleService);
    }

    private String validJson() {
        return """
                {
                  "title": "Java Fundamentals",
                  "authors": "Example Author",
                  "isbn": "9780000000001",
                  "publisher": "Example Publisher",
                  "publicationYear": 2024,
                  "description": "Introduction to Java programming.",
                  "categoryIds": [3, 5],
                  "primaryCategoryId": 3
                }
                """;
    }

    private BookTitleDetails sampleCreatedTitle() {
        return new BookTitleDetails(
                42L,
                "Java Fundamentals",
                "Example Author",
                "9780000000001",
                "Example Publisher",
                2024,
                "Introduction to Java programming.",
                true,
                List.of(3L, 5L),
                3L
        );
    }
}
