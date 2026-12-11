package hr.algebra.librarylendingsystem;

import hr.algebra.librarylendingsystem.security.WebSecurityConfig;
import hr.algebra.librarylendingsystem.service.BookCopyService;
import hr.algebra.librarylendingsystem.service.BookTitleService;
import hr.algebra.librarylendingsystem.service.CategoryQueryService;
import hr.algebra.librarylendingsystem.service.dto.BookCatalogSearchCriteria;
import hr.algebra.librarylendingsystem.web.BookCatalogController;
import hr.algebra.librarylendingsystem.web.BookTitleManagementController;
import hr.algebra.librarylendingsystem.web.LoginController;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest({
        BookCatalogController.class,
        BookTitleManagementController.class,
        LoginController.class
})
@Import(WebSecurityConfig.class)
class WebSecurityConfigTests {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private BookTitleService bookTitleService;

    @MockitoBean
    private BookCopyService bookCopyService;

    @MockitoBean
    private CategoryQueryService categoryQueryService;

    @Test
    void anonymousUserCanOpenCatalog() throws Exception {
        when(bookTitleService.search(
                any(BookCatalogSearchCriteria.class)
        )).thenReturn(Page.empty());

        mockMvc.perform(get("/catalog"))
                .andExpect(status().isOk());
    }

    @Test
    void anonymousUserCanOpenLoginPage() throws Exception {
        mockMvc.perform(get("/login"))
                .andExpect(status().isOk());
    }

    @Test
    void anonymousUserIsRedirectedToLoginForManagement()
            throws Exception {

        mockMvc.perform(get("/catalog/new"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
    }

    @Test
    void memberCannotOpenManagementPage() throws Exception {
        mockMvc.perform(
                get("/catalog/new")
                        .with(user("member@library.test")
                                .roles("MEMBER"))
        ).andExpect(status().isForbidden());
    }

    @Test
    void librarianCanOpenManagementPage() throws Exception {
        mockMvc.perform(
                get("/catalog/new")
                        .with(user("librarian@library.test")
                                .roles("LIBRARIAN"))
        ).andExpect(status().isOk());
    }

    @Test
    void administratorCanOpenManagementPage() throws Exception {
        mockMvc.perform(
                get("/catalog/new")
                        .with(user("admin@library.test")
                                .roles("ADMIN"))
        ).andExpect(status().isOk());
    }

    @Test
    void postWithoutCsrfTokenIsForbidden() throws Exception {
        mockMvc.perform(
                post("/catalog/new")
                        .with(user("librarian@library.test")
                                .roles("LIBRARIAN"))
        ).andExpect(status().isForbidden());
    }

    @Test
    void memberCannotSubmitManagementFormEvenWithCsrf()
            throws Exception {

        mockMvc.perform(
                post("/catalog/new")
                        .with(user("member@library.test")
                                .roles("MEMBER"))
                        .with(csrf())
        ).andExpect(status().isForbidden());
    }

    @Test
    void librarianCanSubmitFormWithCsrf() throws Exception {
        mockMvc.perform(
                post("/catalog/new")
                        .with(user("librarian@library.test")
                                .roles("LIBRARIAN"))
                        .with(csrf())
        ).andExpect(status().isOk());
    }
}
