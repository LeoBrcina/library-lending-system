package hr.algebra.librarylendingsystem;

import hr.algebra.librarylendingsystem.security.WebSecurityConfig;
import hr.algebra.librarylendingsystem.service.BookCopyService;
import hr.algebra.librarylendingsystem.service.dto.BookCopyDetails;
import hr.algebra.librarylendingsystem.service.dto.PaginationCriteria;
import hr.algebra.librarylendingsystem.service.exception.BookCopyNotFoundException;
import hr.algebra.librarylendingsystem.service.exception.BookTitleNotFoundException;
import hr.algebra.librarylendingsystem.web.api.ApiExceptionHandler;
import hr.algebra.librarylendingsystem.web.api.BookCopyApiController;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(BookCopyApiController.class)
@Import({
        WebSecurityConfig.class,
        ApiExceptionHandler.class
})
class BookCopyApiControllerTests {

    private static final String COLLECTION_PATH =
            "/api/v1/book-titles/10/copies";

    private static final PaginationCriteria DEFAULT_CRITERIA =
            new PaginationCriteria(
                    0, 10, "inventoryCode", true
            );

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private BookCopyService bookCopyService;

    @Test
    void anonymousVisitorCanListPhysicalCopies()
            throws Exception {

        when(bookCopyService.findByBookTitleId(
                10L,
                DEFAULT_CRITERIA
        )).thenReturn(samplePage());

        mockMvc.perform(get(COLLECTION_PATH))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON
                ))
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.content[0].id").value(21))
                .andExpect(jsonPath("$.content[0].bookTitleId").value(10))
                .andExpect(jsonPath("$.content[0].inventoryCode")
                        .value("LIB-001"))
                .andExpect(jsonPath("$.content[0].copyCondition")
                        .value("GOOD"))
                .andExpect(jsonPath("$.content[0].status")
                        .value("AVAILABLE"))
                .andExpect(jsonPath("$.content[0].acquiredAt")
                        .value("2026-11-12"))
                .andExpect(jsonPath("$.content[1].id").value(22))
                .andExpect(jsonPath("$.content[1].inventoryCode")
                        .value("LIB-002"))
                .andExpect(jsonPath("$.content[1].copyCondition")
                        .value("FAIR"))
                .andExpect(jsonPath("$.content[1].status")
                        .value("ON_LOAN"))
                .andExpect(jsonPath("$.content[1].acquiredAt")
                        .doesNotExist())
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(10))
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.totalPages").value(1))
                .andExpect(jsonPath("$.first").value(true))
                .andExpect(jsonPath("$.last").value(true));

        verify(bookCopyService).findByBookTitleId(
                10L,
                DEFAULT_CRITERIA
        );
    }

    @Test
    void emptyInventoryReturnsEmptyPaginatedResponse()
            throws Exception {

        when(bookCopyService.findByBookTitleId(
                10L,
                DEFAULT_CRITERIA
        )).thenReturn(
                Page.empty(PageRequest.of(0, 10))
        );

        mockMvc.perform(get(COLLECTION_PATH))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.content").isEmpty())
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(10))
                .andExpect(jsonPath("$.totalElements").value(0))
                .andExpect(jsonPath("$.totalPages").value(0))
                .andExpect(jsonPath("$.first").value(true))
                .andExpect(jsonPath("$.last").value(true));

        verify(bookCopyService).findByBookTitleId(
                10L,
                DEFAULT_CRITERIA
        );
    }

    @Test
    void memberCanListPhysicalCopies()
            throws Exception {

        when(bookCopyService.findByBookTitleId(
                10L,
                DEFAULT_CRITERIA
        )).thenReturn(samplePage());

        mockMvc.perform(
                        get(COLLECTION_PATH)
                                .with(user("member@library.test")
                                        .roles("MEMBER"))
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.totalElements").value(2));
    }

    @Test
    void missingBookTitleReturnsNotFoundForCopyList()
            throws Exception {

        when(bookCopyService.findByBookTitleId(
                999L,
                DEFAULT_CRITERIA
        )).thenThrow(
                new BookTitleNotFoundException(999L)
        );

        mockMvc.perform(
                        get("/api/v1/book-titles/999/copies")
                )
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_PROBLEM_JSON
                ))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.title")
                        .value("Book title not found"))
                .andExpect(jsonPath("$.detail")
                        .value("Book title not found: 999"))
                .andExpect(jsonPath("$.instance")
                        .value("/api/v1/book-titles/999/copies"));
    }

    @Test
    void customPaginationAndSortingArePassedToService()
            throws Exception {

        PaginationCriteria criteria = new PaginationCriteria(
                1,
                2,
                "status",
                false
        );

        when(bookCopyService.findByBookTitleId(
                10L,
                criteria
        )).thenReturn(
                new PageImpl<>(
                        sampleCopies(),
                        PageRequest.of(1, 2),
                        5
                )
        );

        mockMvc.perform(
                        get(COLLECTION_PATH)
                                .param("page", "1")
                                .param("size", "2")
                                .param("sortBy", "status")
                                .param("ascending", "false")
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.page").value(1))
                .andExpect(jsonPath("$.size").value(2))
                .andExpect(jsonPath("$.totalElements").value(5))
                .andExpect(jsonPath("$.totalPages").value(3))
                .andExpect(jsonPath("$.first").value(false))
                .andExpect(jsonPath("$.last").value(false));

        verify(bookCopyService).findByBookTitleId(
                10L,
                criteria
        );
    }

    @Test
    void pageBeyondAvailableCopiesPreservesTotalCount()
            throws Exception {

        PaginationCriteria criteria = new PaginationCriteria(
                20, 2, "inventoryCode", true
        );

        when(bookCopyService.findByBookTitleId(
                10L,
                criteria
        )).thenReturn(
                new PageImpl<>(
                        List.of(),
                        PageRequest.of(20, 2),
                        5
                )
        );

        mockMvc.perform(
                        get(COLLECTION_PATH)
                                .param("page", "20")
                                .param("size", "2")
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isEmpty())
                .andExpect(jsonPath("$.page").value(20))
                .andExpect(jsonPath("$.size").value(2))
                .andExpect(jsonPath("$.totalElements").value(5))
                .andExpect(jsonPath("$.totalPages").value(3))
                .andExpect(jsonPath("$.first").value(false))
                .andExpect(jsonPath("$.last").value(true));

        verify(bookCopyService).findByBookTitleId(
                10L,
                criteria
        );
    }

    @ParameterizedTest
    @CsvSource({
            "page, -1, Page number cannot be negative.",
            "size, 0, Page size must be between 1 and 100.",
            "size, 101, Page size must be between 1 and 100.",
            "sortBy, unknown, Unsupported sort field: unknown"
    })
    void invalidPaginationReturnsProblemDetail(
            String parameter,
            String value,
            String message
    ) throws Exception {

        when(bookCopyService.findByBookTitleId(
                eq(10L),
                any(PaginationCriteria.class)
        )).thenThrow(
                new IllegalArgumentException(message)
        );

        mockMvc.perform(
                        get(COLLECTION_PATH)
                                .param(parameter, value)
                )
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_PROBLEM_JSON
                ))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.title")
                        .value("Invalid API request"))
                .andExpect(jsonPath("$.detail").value(message))
                .andExpect(jsonPath("$.instance")
                        .value(COLLECTION_PATH));
    }

    @Test
    void excessivePageOffsetReturnsProblemDetail()
            throws Exception {

        PaginationCriteria criteria = new PaginationCriteria(
                Integer.MAX_VALUE,
                100,
                "inventoryCode",
                true
        );

        when(bookCopyService.findByBookTitleId(
                10L,
                criteria
        )).thenThrow(
                new IllegalArgumentException(
                        "Page offset exceeds the supported range."
                )
        );

        mockMvc.perform(
                        get(COLLECTION_PATH)
                                .param("page", "2147483647")
                                .param("size", "100")
                )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.detail")
                        .value("Page offset exceeds the supported range."));

        verify(bookCopyService).findByBookTitleId(
                10L,
                criteria
        );
    }

    @ParameterizedTest
    @CsvSource({
            "page, invalid",
            "size, invalid",
            "ascending, invalid"
    })
    void malformedPaginationParametersReturnBadRequest(
            String parameter,
            String value
    ) throws Exception {

        mockMvc.perform(
                        get(COLLECTION_PATH)
                                .param(parameter, value)
                )
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_PROBLEM_JSON
                ))
                .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(bookCopyService);
    }

    @Test
    void anonymousVisitorCanRetrievePhysicalCopy()
            throws Exception {

        when(bookCopyService.findById(10L, 21L))
                .thenReturn(sampleCopy());

        mockMvc.perform(
                        get("/api/v1/book-titles/10/copies/21")
                )
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON
                ))
                .andExpect(jsonPath("$.id").value(21))
                .andExpect(jsonPath("$.bookTitleId").value(10))
                .andExpect(jsonPath("$.inventoryCode")
                        .value("LIB-001"))
                .andExpect(jsonPath("$.copyCondition")
                        .value("GOOD"))
                .andExpect(jsonPath("$.status")
                        .value("AVAILABLE"))
                .andExpect(jsonPath("$.acquiredAt")
                        .value("2026-11-12"));

        verify(bookCopyService).findById(10L, 21L);
    }

    @Test
    void missingBookTitleReturnsNotFoundForCopyDetails()
            throws Exception {

        when(bookCopyService.findById(999L, 21L))
                .thenThrow(new BookTitleNotFoundException(999L));

        mockMvc.perform(
                        get("/api/v1/book-titles/999/copies/21")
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

        when(bookCopyService.findById(10L, 999L))
                .thenThrow(new BookCopyNotFoundException(999L));

        mockMvc.perform(
                        get("/api/v1/book-titles/10/copies/999")
                )
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_PROBLEM_JSON
                ))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.title")
                        .value("Book copy not found"))
                .andExpect(jsonPath("$.detail")
                        .value("Book copy not found: 999"))
                .andExpect(jsonPath("$.instance")
                        .value("/api/v1/book-titles/10/copies/999"));

        verify(bookCopyService).findById(10L, 999L);
    }

    @Test
    void copyUnderWrongBookTitleReturnsNotFound()
            throws Exception {

        when(bookCopyService.findById(11L, 21L))
                .thenThrow(new BookCopyNotFoundException(21L));

        mockMvc.perform(
                        get("/api/v1/book-titles/11/copies/21")
                )
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.title")
                        .value("Book copy not found"))
                .andExpect(jsonPath("$.detail")
                        .value("Book copy not found: 21"));

        verify(bookCopyService).findById(11L, 21L);
    }

    @Test
    void negativeCopyIdentifierReturnsNotFound()
            throws Exception {

        when(bookCopyService.findById(10L, -1L))
                .thenThrow(new BookCopyNotFoundException(-1L));

        mockMvc.perform(
                        get("/api/v1/book-titles/10/copies/-1")
                )
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.detail")
                        .value("Book copy not found: -1"));
    }

    @Test
    void nonNumericCopyIdentifierReturnsBadRequest()
            throws Exception {

        mockMvc.perform(
                        get("/api/v1/book-titles/10/copies/invalid")
                )
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_PROBLEM_JSON
                ))
                .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(bookCopyService);
    }

    @Test
    void nonNumericBookTitleIdentifierReturnsBadRequest()
            throws Exception {

        mockMvc.perform(
                        get("/api/v1/book-titles/invalid/copies")
                )
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_PROBLEM_JSON
                ))
                .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(bookCopyService);
    }

    private Page<BookCopyDetails> samplePage() {
        return new PageImpl<>(
                sampleCopies(),
                PageRequest.of(0, 10),
                2
        );
    }

    private BookCopyDetails sampleCopy() {
        return new BookCopyDetails(
                21L,
                10L,
                "LIB-001",
                "GOOD",
                "AVAILABLE",
                LocalDate.of(2026, 11, 12)
        );
    }

    private List<BookCopyDetails> sampleCopies() {
        return List.of(
                sampleCopy(),
                new BookCopyDetails(
                        22L,
                        10L,
                        "LIB-002",
                        "FAIR",
                        "ON_LOAN",
                        null
                )
        );
    }
}