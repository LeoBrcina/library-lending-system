package hr.algebra.librarylendingsystem;

import hr.algebra.librarylendingsystem.security.WebSecurityConfig;
import hr.algebra.librarylendingsystem.service.BookCopyService;
import hr.algebra.librarylendingsystem.service.dto.BookCopyDetails;
import hr.algebra.librarylendingsystem.service.exception.BookCopyNotFoundException;
import hr.algebra.librarylendingsystem.service.exception.BookTitleNotFoundException;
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
import java.util.List;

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

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private BookCopyService bookCopyService;

    @Test
    void anonymousVisitorCanListPhysicalCopies()
            throws Exception {

        when(bookCopyService.findByBookTitleId(10L))
                .thenReturn(sampleCopies());

        mockMvc.perform(
                        get("/api/v1/book-titles/10/copies")
                )
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON
                ))
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value(21))
                .andExpect(jsonPath("$[0].bookTitleId").value(10))
                .andExpect(jsonPath("$[0].inventoryCode")
                        .value("LIB-001"))
                .andExpect(jsonPath("$[0].copyCondition")
                        .value("GOOD"))
                .andExpect(jsonPath("$[0].status")
                        .value("AVAILABLE"))
                .andExpect(jsonPath("$[0].acquiredAt")
                        .value("2026-11-12"))
                .andExpect(jsonPath("$[1].id").value(22))
                .andExpect(jsonPath("$[1].inventoryCode")
                        .value("LIB-002"))
                .andExpect(jsonPath("$[1].copyCondition")
                        .value("FAIR"))
                .andExpect(jsonPath("$[1].status")
                        .value("ON_LOAN"))
                .andExpect(jsonPath("$[1].acquiredAt")
                        .doesNotExist());

        verify(bookCopyService).findByBookTitleId(10L);
    }

    @Test
    void emptyInventoryReturnsEmptyJsonArray()
            throws Exception {

        when(bookCopyService.findByBookTitleId(10L))
                .thenReturn(List.of());

        mockMvc.perform(
                        get("/api/v1/book-titles/10/copies")
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$").isEmpty());

        verify(bookCopyService).findByBookTitleId(10L);
    }

    @Test
    void memberCanListPhysicalCopies()
            throws Exception {

        when(bookCopyService.findByBookTitleId(10L))
                .thenReturn(sampleCopies());

        mockMvc.perform(
                        get("/api/v1/book-titles/10/copies")
                                .with(user("member@library.test")
                                        .roles("MEMBER"))
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    void missingBookTitleReturnsNotFoundForCopyList()
            throws Exception {

        when(bookCopyService.findByBookTitleId(999L))
                .thenThrow(new BookTitleNotFoundException(999L));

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

        // The real service rejects a copy that belongs to
        // a different Book Title. This checks its HTTP mapping.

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
