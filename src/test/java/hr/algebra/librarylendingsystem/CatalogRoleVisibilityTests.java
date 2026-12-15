package hr.algebra.librarylendingsystem;

import hr.algebra.librarylendingsystem.security.WebSecurityConfig;
import hr.algebra.librarylendingsystem.service.BookTitleService;
import hr.algebra.librarylendingsystem.service.CategoryQueryService;
import hr.algebra.librarylendingsystem.service.dto.BookCatalogSearchCriteria;
import hr.algebra.librarylendingsystem.web.BookCatalogController;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(BookCatalogController.class)
@Import(WebSecurityConfig.class)
class CatalogRoleVisibilityTests {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private BookTitleService bookTitleService;

    @MockitoBean
    private CategoryQueryService categoryQueryService;

    @BeforeEach
    void setUp() {
        when(bookTitleService.search(
                any(BookCatalogSearchCriteria.class)
        )).thenReturn(Page.empty());
    }

    @Test
    void anonymousVisitorShouldNotSeeManagementButton()
            throws Exception {

        mockMvc.perform(get("/catalog"))
                .andExpect(status().isOk())
                .andExpect(content().string(
                        not(containsString("Add Book Title"))
                ))
                .andExpect(content().string(
                        not(containsString("href=\"/catalog/new\""))
                ));
    }

    @Test
    void memberShouldNotSeeManagementButton()
            throws Exception {

        mockMvc.perform(
                        get("/catalog")
                                .with(user("member@library.test")
                                        .roles("MEMBER"))
                )
                .andExpect(status().isOk())
                .andExpect(content().string(
                        not(containsString("Add Book Title"))
                ))
                .andExpect(content().string(
                        not(containsString("href=\"/catalog/new\""))
                ));
    }

    @Test
    void librarianShouldSeeManagementButton()
            throws Exception {

        mockMvc.perform(
                        get("/catalog")
                                .with(user("librarian@library.test")
                                        .roles("LIBRARIAN"))
                )
                .andExpect(status().isOk())
                .andExpect(content().string(
                        containsString("Add Book Title")
                ))
                .andExpect(content().string(
                        containsString("href=\"/catalog/new\"")
                ));
    }

    @Test
    void administratorShouldSeeManagementButton()
            throws Exception {

        mockMvc.perform(
                        get("/catalog")
                                .with(user("admin@library.test")
                                        .roles("ADMIN"))
                )
                .andExpect(status().isOk())
                .andExpect(content().string(
                        containsString("Add Book Title")
                ))
                .andExpect(content().string(
                        containsString("href=\"/catalog/new\"")
                ));
    }

    @Test
    void anonymousVisitorShouldSeeSignInInsteadOfSignOut()
            throws Exception {

        mockMvc.perform(get("/catalog"))
                .andExpect(status().isOk())
                .andExpect(content().string(
                        containsString("Sign in")
                ))
                .andExpect(content().string(
                        not(containsString("Sign out"))
                ));
    }

    @Test
    void authenticatedMemberShouldNotSeeStaffNavigation()
            throws Exception {

        mockMvc.perform(
                        get("/catalog")
                                .with(user("member@library.test")
                                        .roles("MEMBER"))
                )
                .andExpect(status().isOk())
                .andExpect(content().string(
                        containsString("Sign out")
                ))
                .andExpect(content().string(
                        not(containsString("Circulation"))
                ))
                .andExpect(content().string(
                        not(containsString("Acquisitions"))
                ));
    }

    @Test
    void anonymousVisitorShouldNotSeeStaffNavigation()
            throws Exception {

        mockMvc.perform(get("/catalog"))
                .andExpect(status().isOk())
                .andExpect(content().string(
                        not(containsString("Circulation"))
                ))
                .andExpect(content().string(
                        not(containsString("Acquisitions"))
                ));
    }

    @Test
    void librarianShouldSeeStaffNavigation()
            throws Exception {

        mockMvc.perform(
                        get("/catalog")
                                .with(user("librarian@library.test")
                                        .roles("LIBRARIAN"))
                )
                .andExpect(status().isOk())
                .andExpect(content().string(
                        containsString("Circulation")
                ))
                .andExpect(content().string(
                        containsString("Acquisitions")
                ));
    }

    @Test
    void administratorShouldSeeStaffNavigation()
            throws Exception {

        mockMvc.perform(
                        get("/catalog")
                                .with(user("admin@library.test")
                                        .roles("ADMIN"))
                )
                .andExpect(status().isOk())
                .andExpect(content().string(
                        containsString("Circulation")
                ))
                .andExpect(content().string(
                        containsString("Acquisitions")
                ));
    }

    @Test
    void authenticatedMemberShouldSeeTheirEmail()
            throws Exception {

        mockMvc.perform(
                        get("/catalog")
                                .with(user("member@library.test")
                                        .roles("MEMBER"))
                )
                .andExpect(status().isOk())
                .andExpect(content().string(
                        containsString("member@library.test")
                ))
                .andExpect(content().string(
                        containsString("Sign out")
                ))
                .andExpect(content().string(
                        not(containsString("Sign in"))
                ));
    }
}
