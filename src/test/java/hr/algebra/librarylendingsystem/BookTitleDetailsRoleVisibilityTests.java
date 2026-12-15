package hr.algebra.librarylendingsystem;

import hr.algebra.librarylendingsystem.security.WebSecurityConfig;
import hr.algebra.librarylendingsystem.service.BookCopyService;
import hr.algebra.librarylendingsystem.service.BookTitleService;
import hr.algebra.librarylendingsystem.service.CategoryQueryService;
import hr.algebra.librarylendingsystem.service.dto.BookCopyDetails;
import hr.algebra.librarylendingsystem.service.dto.BookTitleDetails;
import hr.algebra.librarylendingsystem.service.dto.CategoryOption;
import hr.algebra.librarylendingsystem.web.BookTitleManagementController;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.time.LocalDate;
import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(BookTitleManagementController.class)
@Import(WebSecurityConfig.class)
class BookTitleDetailsRoleVisibilityTests {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private BookTitleService bookTitleService;

    @MockitoBean
    private BookCopyService bookCopyService;

    @MockitoBean
    private CategoryQueryService categoryQueryService;

    @BeforeEach
    void setUp() {
        when(bookTitleService.findById(10L))
                .thenReturn(sampleBook(true));

        when(bookCopyService.findByBookTitleId(10L))
                .thenReturn(sampleCopies());

        when(categoryQueryService.findAll())
                .thenReturn(List.of(
                        new CategoryOption(1L, "Fiction")
                ));
    }

    @Test
    void anonymousVisitorCanSeeInventoryWithoutManagementActions()
            throws Exception {

        assertPublicOnly(
                mockMvc.perform(get("/catalog/10"))
        );
    }

    @Test
    void memberCanSeeInventoryWithoutManagementActions()
            throws Exception {

        assertPublicOnly(
                mockMvc.perform(
                        get("/catalog/10")
                                .with(user("member@library.test")
                                        .roles("MEMBER"))
                )
        );
    }

    @Test
    void librarianCanSeePermittedManagementActions()
            throws Exception {

        assertStaffControlsVisible(
                mockMvc.perform(
                        get("/catalog/10")
                                .with(user("librarian@library.test")
                                        .roles("LIBRARIAN"))
                )
        );
    }

    @Test
    void administratorCanSeePermittedManagementActions()
            throws Exception {

        assertStaffControlsVisible(
                mockMvc.perform(
                        get("/catalog/10")
                                .with(user("admin@library.test")
                                        .roles("ADMIN"))
                )
        );
    }

    @Test
    void inactiveTitleHidesActionsRequiringActiveTitle()
            throws Exception {

        when(bookTitleService.findById(10L))
                .thenReturn(sampleBook(false));

        mockMvc.perform(
                        get("/catalog/10")
                                .with(user("librarian@library.test")
                                        .roles("LIBRARIAN"))
                )
                .andExpect(status().isOk())
                .andExpect(content().string(
                        not(containsString("Add Physical Copy"))
                ))
                .andExpect(content().string(
                        not(containsString("Deactivate Title"))
                ))
                .andExpect(content().string(
                        not(containsString(
                                "action=\"/catalog/10/copies/12/release\""))
                ))
                .andExpect(content().string(
                        containsString("Edit Book Title")
                ))
                .andExpect(content().string(
                        containsString("Delete Title")
                ))
                .andExpect(content().string(
                        containsString(
                                "Borrowing unavailable while title is inactive")
                ));
    }

    @Test
    void onLoanCopyDoesNotExposeEditWithdrawOrDeleteActions()
            throws Exception {

        mockMvc.perform(
                        get("/catalog/10")
                                .with(user("librarian@library.test")
                                        .roles("LIBRARIAN"))
                )
                .andExpect(status().isOk())
                .andExpect(content().string(
                        containsString("LIB-003")
                ))
                .andExpect(content().string(
                        containsString("Not editable")
                ))
                .andExpect(content().string(
                        not(containsString(
                                "href=\"/catalog/10/copies/13/edit\""))
                ))
                .andExpect(content().string(
                        not(containsString(
                                "href=\"/catalog/10/copies/13/withdraw\""))
                ))
                .andExpect(content().string(
                        not(containsString(
                                "href=\"/catalog/10/copies/13/delete\""))
                ));
    }

    private void assertPublicOnly(ResultActions actions)
            throws Exception {

        actions
                .andExpect(status().isOk())
                .andExpect(content().string(
                        containsString("Clean Code")
                ))
                .andExpect(content().string(
                        containsString("LIB-001")
                ))
                .andExpect(content().string(
                        containsString("LIB-002")
                ))
                .andExpect(content().string(
                        containsString("LIB-003")
                ))
                .andExpect(content().string(
                        not(containsString("Add Physical Copy"))
                ))
                .andExpect(content().string(
                        not(containsString("Edit Book Title"))
                ))
                .andExpect(content().string(
                        not(containsString("Deactivate Title"))
                ))
                .andExpect(content().string(
                        not(containsString("Delete Title"))
                ))
                .andExpect(content().string(
                        not(containsString("book-copy-table__actions"))
                ))
                .andExpect(content().string(
                        not(containsString(
                                "href=\"/catalog/10/copies/new\""))
                ))
                .andExpect(content().string(
                        not(containsString(
                                "action=\"/catalog/10/copies/12/release\""))
                ));
    }

    private void assertStaffControlsVisible(ResultActions actions)
            throws Exception {

        actions
                .andExpect(status().isOk())
                .andExpect(content().string(
                        containsString("Add Physical Copy")
                ))
                .andExpect(content().string(
                        containsString("Edit Book Title")
                ))
                .andExpect(content().string(
                        containsString("Deactivate Title")
                ))
                .andExpect(content().string(
                        containsString("Delete Title")
                ))
                .andExpect(content().string(
                        containsString("book-copy-table__actions")
                ))
                .andExpect(content().string(
                        containsString(
                                "href=\"/catalog/10/copies/new\"")
                ))
                .andExpect(content().string(
                        containsString(
                                "href=\"/catalog/10/copies/11/edit\"")
                ))
                .andExpect(content().string(
                        containsString(
                                "href=\"/catalog/10/copies/11/withdraw\"")
                ))
                .andExpect(content().string(
                        containsString(
                                "href=\"/catalog/10/copies/11/delete\"")
                ))
                .andExpect(content().string(
                        containsString(
                                "action=\"/catalog/10/copies/12/release\"")
                ));
    }

    private BookTitleDetails sampleBook(boolean active) {
        return new BookTitleDetails(
                10L,
                "Clean Code",
                "Robert C. Martin",
                "9780132350884",
                "Prentice Hall",
                2008,
                "A software engineering book.",
                active,
                List.of(1L),
                1L
        );
    }

    private List<BookCopyDetails> sampleCopies() {
        return List.of(
                new BookCopyDetails(
                        11L,
                        10L,
                        "LIB-001",
                        "GOOD",
                        "AVAILABLE",
                        LocalDate.of(2026, 11, 12)
                ),
                new BookCopyDetails(
                        12L,
                        10L,
                        "LIB-002",
                        "FAIR",
                        "MAINTENANCE",
                        null
                ),
                new BookCopyDetails(
                        13L,
                        10L,
                        "LIB-003",
                        "GOOD",
                        "ON_LOAN",
                        null
                )
        );
    }
}
