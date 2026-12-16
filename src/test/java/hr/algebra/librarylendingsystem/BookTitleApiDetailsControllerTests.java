package hr.algebra.librarylendingsystem;

import hr.algebra.librarylendingsystem.security.WebSecurityConfig;
import hr.algebra.librarylendingsystem.service.BookTitleService;
import hr.algebra.librarylendingsystem.service.dto.BookTitleDetails;
import hr.algebra.librarylendingsystem.service.exception.BookTitleNotFoundException;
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

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(BookTitleApiController.class)
@Import({
        WebSecurityConfig.class,
        ApiExceptionHandler.class
})
class BookTitleApiDetailsControllerTests {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private BookTitleService bookTitleService;

    @Test
    void anonymousVisitorCanRetrieveBookTitleDetails()
            throws Exception {

        when(bookTitleService.findById(42L))
                .thenReturn(sampleBookTitle());

        mockMvc.perform(get("/api/v1/book-titles/42"))
                .andExpect(status().isOk())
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

        verify(bookTitleService).findById(42L);
    }

    @Test
    void memberCanRetrieveBookTitleDetails()
            throws Exception {

        when(bookTitleService.findById(42L))
                .thenReturn(sampleBookTitle());

        mockMvc.perform(
                        get("/api/v1/book-titles/42")
                                .with(user("member@library.test")
                                        .roles("MEMBER"))
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(42));
    }

    @Test
    void inactiveBookTitleIsStillReadable()
            throws Exception {

        BookTitleDetails inactive = new BookTitleDetails(
                43L,
                "Archived Book",
                "Example Author",
                null,
                null,
                null,
                null,
                false,
                List.of(3L),
                3L
        );

        when(bookTitleService.findById(43L))
                .thenReturn(inactive);

        mockMvc.perform(get("/api/v1/book-titles/43"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(43))
                .andExpect(jsonPath("$.active").value(false))
                .andExpect(jsonPath("$.isbn").doesNotExist())
                .andExpect(jsonPath("$.publisher").doesNotExist());
    }

    @Test
    void missingBookTitleReturnsNotFoundProblem()
            throws Exception {

        when(bookTitleService.findById(999999L))
                .thenThrow(
                        new BookTitleNotFoundException(999999L)
                );

        mockMvc.perform(
                        get("/api/v1/book-titles/999999")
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

        verify(bookTitleService).findById(999999L);
    }

    @Test
    void negativeIdentifierReturnsNotFoundProblem()
            throws Exception {

        when(bookTitleService.findById(-1L))
                .thenThrow(new BookTitleNotFoundException(-1L));

        mockMvc.perform(get("/api/v1/book-titles/-1"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_PROBLEM_JSON
                ))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.detail")
                        .value("Book title not found: -1"));
    }

    @Test
    void nonNumericIdentifierReturnsBadRequestProblem()
            throws Exception {

        mockMvc.perform(
                        get("/api/v1/book-titles/not-a-number")
                )
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_PROBLEM_JSON
                ))
                .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(bookTitleService);
    }

    private BookTitleDetails sampleBookTitle() {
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
