package hr.algebra.librarylendingsystem;

import hr.algebra.librarylendingsystem.security.WebSecurityConfig;
import hr.algebra.librarylendingsystem.service.BookTitleService;
import hr.algebra.librarylendingsystem.service.dto.BookCatalogCategory;
import hr.algebra.librarylendingsystem.service.dto.BookCatalogItem;
import hr.algebra.librarylendingsystem.service.dto.BookCatalogSearchCriteria;
import hr.algebra.librarylendingsystem.web.api.ApiExceptionHandler;
import hr.algebra.librarylendingsystem.web.api.BookTitleApiController;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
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
class BookTitleApiControllerTests {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private BookTitleService bookTitleService;

    @Test
    void anonymousVisitorCanSearchBookTitles()
            throws Exception {

        when(bookTitleService.search(
                any(BookCatalogSearchCriteria.class)
        )).thenReturn(new PageImpl<>(
                List.of(sampleBook()),
                PageRequest.of(0, 10),
                1
        ));

        mockMvc.perform(get("/api/v1/book-titles"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON
                ))
                .andExpect(jsonPath("$.content[0].id")
                        .value(42))
                .andExpect(jsonPath("$.content[0].title")
                        .value("Java Fundamentals"))
                .andExpect(jsonPath("$.content[0].authors")
                        .value("Example Author"))
                .andExpect(jsonPath("$.content[0].isbn")
                        .value("9780000000001"))
                .andExpect(jsonPath("$.content[0].active")
                        .value(true))
                .andExpect(jsonPath("$.content[0].categories[0].id")
                        .value(3))
                .andExpect(jsonPath("$.content[0].categories[0].name")
                        .value("Technology"))
                .andExpect(jsonPath("$.content[0].categories[0].primary")
                        .value(true))
                .andExpect(jsonPath("$.content[0].totalCopies")
                        .value(4))
                .andExpect(jsonPath("$.content[0].availableCopies")
                        .value(3))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(10))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.totalPages").value(1))
                .andExpect(jsonPath("$.first").value(true))
                .andExpect(jsonPath("$.last").value(true));

        verify(bookTitleService).search(
                new BookCatalogSearchCriteria(
                        "",
                        null,
                        null,
                        0,
                        10,
                        "title",
                        true
                )
        );
    }

    @Test
    void filtersSortingAndPaginationArePassedToService()
            throws Exception {

        // The second page has two items because there are
        // seven total records with a page size of five.

        when(bookTitleService.search(
                any(BookCatalogSearchCriteria.class)
        )).thenReturn(new PageImpl<>(
                List.of(
                        sampleBook(),
                        new BookCatalogItem(
                                43L,
                                "Spring Boot Essentials",
                                "Another Author",
                                "9780000000002",
                                true,
                                List.of(
                                        new BookCatalogCategory(
                                                3L,
                                                "Technology",
                                                true
                                        )
                                ),
                                2,
                                1
                        )
                ),
                PageRequest.of(1, 5),
                7
        ));

        mockMvc.perform(
                        get("/api/v1/book-titles")
                                .param("searchText", "java")
                                .param("categoryId", "3")
                                .param("active", "true")
                                .param("page", "1")
                                .param("size", "5")
                                .param("sortBy", "authors")
                                .param("ascending", "false")
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()")
                        .value(2))
                .andExpect(jsonPath("$.content[0].id")
                        .value(42))
                .andExpect(jsonPath("$.content[1].id")
                        .value(43))
                .andExpect(jsonPath("$.page").value(1))
                .andExpect(jsonPath("$.size").value(5))
                .andExpect(jsonPath("$.totalElements").value(7))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.first").value(false))
                .andExpect(jsonPath("$.last").value(true));

        verify(bookTitleService).search(
                new BookCatalogSearchCriteria(
                        "java",
                        3L,
                        true,
                        1,
                        5,
                        "authors",
                        false
                )
        );
    }

    @Test
    void emptySearchReturnsEmptyContentAndPagination()
            throws Exception {

        when(bookTitleService.search(
                any(BookCatalogSearchCriteria.class)
        )).thenReturn(
                Page.empty(PageRequest.of(0, 10))
        );

        mockMvc.perform(get("/api/v1/book-titles"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.content").isEmpty())
                .andExpect(jsonPath("$.totalElements").value(0))
                .andExpect(jsonPath("$.totalPages").value(0));
    }

    @Test
    void memberCanAlsoSearchBookTitles()
            throws Exception {

        when(bookTitleService.search(
                any(BookCatalogSearchCriteria.class)
        )).thenReturn(
                Page.empty(PageRequest.of(0, 10))
        );

        mockMvc.perform(
                        get("/api/v1/book-titles")
                                .with(user("member@library.test")
                                        .roles("MEMBER"))
                )
                .andExpect(status().isOk());
    }

    @Test
    void negativePageProducesProblemDetail()
            throws Exception {

        when(bookTitleService.search(
                any(BookCatalogSearchCriteria.class)
        )).thenThrow(new IllegalArgumentException(
                "Page number cannot be negative."
        ));

        mockMvc.perform(
                        get("/api/v1/book-titles")
                                .param("page", "-1")
                )
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_PROBLEM_JSON
                ))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.title")
                        .value("Invalid API request"))
                .andExpect(jsonPath("$.detail")
                        .value("Page number cannot be negative."))
                .andExpect(jsonPath("$.instance")
                        .value("/api/v1/book-titles"));
    }

    @Test
    void oversizedPageProducesProblemDetail()
            throws Exception {

        when(bookTitleService.search(
                any(BookCatalogSearchCriteria.class)
        )).thenThrow(new IllegalArgumentException(
                "Page size must be between 1 and 100."
        ));

        mockMvc.perform(
                        get("/api/v1/book-titles")
                                .param("size", "101")
                )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.detail")
                        .value("Page size must be between 1 and 100."));
    }

    @Test
    void unsupportedSortProducesProblemDetail()
            throws Exception {

        when(bookTitleService.search(
                any(BookCatalogSearchCriteria.class)
        )).thenThrow(new IllegalArgumentException(
                "Unsupported catalog sort field: unknown"
        ));

        mockMvc.perform(
                        get("/api/v1/book-titles")
                                .param("sortBy", "unknown")
                )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.detail")
                        .value("Unsupported catalog sort field: unknown"));
    }

    @Test
    void nonNumericPageProducesBadRequestProblem()
            throws Exception {

        mockMvc.perform(
                        get("/api/v1/book-titles")
                                .param("page", "not-a-number")
                )
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_PROBLEM_JSON
                ))
                .andExpect(jsonPath("$.status").value(400));
    }

    private BookCatalogItem sampleBook() {
        return new BookCatalogItem(
                42L,
                "Java Fundamentals",
                "Example Author",
                "9780000000001",
                true,
                List.of(
                        new BookCatalogCategory(
                                3L,
                                "Technology",
                                true
                        )
                ),
                4,
                3
        );
    }
}
