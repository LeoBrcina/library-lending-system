package hr.algebra.librarylendingsystem;

import hr.algebra.librarylendingsystem.security.WebSecurityConfig;
import hr.algebra.librarylendingsystem.service.BookCopyService;
import hr.algebra.librarylendingsystem.service.BookTitleService;
import hr.algebra.librarylendingsystem.service.CategoryQueryService;
import hr.algebra.librarylendingsystem.service.dto.BookCopyDetails;
import hr.algebra.librarylendingsystem.service.dto.BookTitleDetails;
import hr.algebra.librarylendingsystem.web.BookTitleManagementController;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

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
class BookDetailsRoleVisibilityTests {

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
        prepareBook(true);
    }

    @Test
    void anonymousVisitorShouldSeeDetailsWithoutManagementActions()
            throws Exception {

        mockMvc.perform(get("/catalog/10"))
                .andExpect(status().isOk())
                .andExpect(content().string(
                        containsString("Clean Code")
                ))
                .andExpect(content().string(
                        containsString("available for borrowing")
                ))
                .andExpect(content().string(
                        not(containsString("Add Physical Copy"))
                ))
                .andExpect(content().string(
                        not(containsString("Edit Book Title"))
                ))
                .andExpect(content().string(
                        not(containsString("Delete Title"))
                ))
                .andExpect(content().string(
                        not(containsString("scope=\"col\">Actions"))
                ));
    }

    @Test
    void memberShouldNotSeeManagementActions()
            throws Exception {

        mockMvc.perform(
                        get("/catalog/10")
                                .with(user("member@library.test")
                                        .roles("MEMBER"))
                )
                .andExpect(status().isOk())
                .andExpect(content().string(
                        containsString("Clean Code")
                ))
                .andExpect(content().string(
                        not(containsString("Add Physical Copy"))
                ))
                .andExpect(content().string(
                        not(containsString("Edit Book Title"))
                ))
                .andExpect(content().string(
                        not(containsString("/copies/20/edit"))
                ))
                .andExpect(content().string(
                        not(containsString("/copies/20/release"))
                ))
                .andExpect(content().string(
                        not(containsString("/copies/20/withdraw"))
                ));
    }

    @Test
    void librarianShouldSeeManagementActions()
            throws Exception {

        mockMvc.perform(
                        get("/catalog/10")
                                .with(user("librarian@library.test")
                                        .roles("LIBRARIAN"))
                )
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
                        containsString("/copies/20/release")
                ));
    }

    @Test
    void administratorShouldSeeManagementActions()
            throws Exception {

        mockMvc.perform(
                        get("/catalog/10")
                                .with(user("admin@library.test")
                                        .roles("ADMIN"))
                )
                .andExpect(status().isOk())
                .andExpect(content().string(
                        containsString("Add Physical Copy")
                ))
                .andExpect(content().string(
                        containsString("Edit Book Title")
                ))
                .andExpect(content().string(
                        containsString("Delete Title")
                ));
    }

    @Test
    void inactiveTitleShouldNotShowAddOrDeactivateActions()
            throws Exception {

        prepareBook(false);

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
                        containsString("Delete Title")
                ));
    }

    private void prepareBook(boolean active) {
        BookTitleDetails book = new BookTitleDetails(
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

        BookCopyDetails copy = new BookCopyDetails(
                20L,
                10L,
                "LIB-020",
                "GOOD",
                "MAINTENANCE",
                LocalDate.of(2026, 1, 15)
        );

        when(bookTitleService.findById(10L))
                .thenReturn(book);

        when(categoryQueryService.findAll())
                .thenReturn(List.of());

        when(bookCopyService.findByBookTitleId(10L))
                .thenReturn(List.of(copy));
    }
}
