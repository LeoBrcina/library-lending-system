package hr.algebra.librarylendingsystem;

import hr.algebra.librarylendingsystem.security.WebSecurityConfig;
import hr.algebra.librarylendingsystem.service.AdminUserService;
import hr.algebra.librarylendingsystem.service.BookTitleService;
import hr.algebra.librarylendingsystem.service.CategoryQueryService;
import hr.algebra.librarylendingsystem.service.dto.BookCatalogSearchCriteria;
import hr.algebra.librarylendingsystem.service.dto.UserAccountSummary;
import hr.algebra.librarylendingsystem.service.exception.InvalidUserAccountOperationException;
import hr.algebra.librarylendingsystem.service.exception.UserAccountNotFoundException;
import hr.algebra.librarylendingsystem.web.AdminUserManagementController;
import hr.algebra.librarylendingsystem.web.BookCatalogController;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@WebMvcTest({
        AdminUserManagementController.class,
        BookCatalogController.class
})
@Import(WebSecurityConfig.class)
class AdminUserManagementControllerTests {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AdminUserService adminUserService;

    @MockitoBean
    private BookTitleService bookTitleService;

    @MockitoBean
    private CategoryQueryService categoryQueryService;

    @Test
    void anonymousVisitorCannotOpenUserManagement()
            throws Exception {

        mockMvc.perform(get("/admin/users"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));

        verifyNoInteractions(adminUserService);
    }

    @Test
    void memberCannotOpenUserManagement()
            throws Exception {

        mockMvc.perform(
                        get("/admin/users")
                                .with(user("member@library.test")
                                        .roles("MEMBER"))
                )
                .andExpect(status().isForbidden());

        verifyNoInteractions(adminUserService);
    }

    @Test
    void librarianCannotOpenUserManagement()
            throws Exception {

        mockMvc.perform(
                        get("/admin/users")
                                .with(user("librarian@library.test")
                                        .roles("LIBRARIAN"))
                )
                .andExpect(status().isForbidden());

        verifyNoInteractions(adminUserService);
    }

    @Test
    void administratorCanOpenUserManagement()
            throws Exception {

        stubAccounts();

        mockMvc.perform(
                        get("/admin/users")
                                .with(user("admin@library.test")
                                        .roles("ADMIN"))
                )
                .andExpect(status().isOk())
                .andExpect(view().name("admin/users"))
                .andExpect(model().attribute(
                        "accounts",
                        hasSize(3)
                ))
                .andExpect(content().string(
                        containsString("User Management")
                ))
                .andExpect(content().string(
                        containsString("member@library.test")
                ))
                .andExpect(content().string(
                        containsString("librarian@library.test")
                ))
                .andExpect(content().string(
                        containsString("admin@library.test")
                ))
                .andExpect(content().string(
                        containsString("Protected administrator")
                ))
                .andExpect(content().string(
                        not(containsString("test-only-password-hash"))
                ));

        verify(adminUserService).findAllUsers();
    }

    @Test
    void accountActionsRespectRoleAndEnabledStatus()
            throws Exception {

        stubAccounts();

        mockMvc.perform(
                        get("/admin/users")
                                .with(user("admin@library.test")
                                        .roles("ADMIN"))
                )
                .andExpect(status().isOk())
                .andExpect(content().string(
                        containsString(
                                "action=\"/admin/users/10/disable\""
                        )
                ))
                .andExpect(content().string(
                        containsString(
                                "action=\"/admin/users/20/enable\""
                        )
                ))
                .andExpect(content().string(
                        not(containsString(
                                "action=\"/admin/users/30/disable\""
                        ))
                ))
                .andExpect(content().string(
                        not(containsString(
                                "action=\"/admin/users/30/enable\""
                        ))
                ));
    }

    @Test
    void anonymousVisitorCannotSubmitAccountChanges()
            throws Exception {

        mockMvc.perform(
                        post("/admin/users/10/disable")
                                .with(csrf())
                )
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));

        verifyNoInteractions(adminUserService);
    }

    @Test
    void memberCannotSubmitAccountChanges()
            throws Exception {

        mockMvc.perform(
                        post("/admin/users/10/disable")
                                .with(user("member@library.test")
                                        .roles("MEMBER"))
                                .with(csrf())
                )
                .andExpect(status().isForbidden());

        verifyNoInteractions(adminUserService);
    }

    @Test
    void librarianCannotSubmitAccountChanges()
            throws Exception {

        mockMvc.perform(
                        post("/admin/users/10/disable")
                                .with(user("librarian@library.test")
                                        .roles("LIBRARIAN"))
                                .with(csrf())
                )
                .andExpect(status().isForbidden());

        verifyNoInteractions(adminUserService);
    }

    @Test
    void administratorCannotSubmitWithoutCsrfToken()
            throws Exception {

        mockMvc.perform(
                        post("/admin/users/10/disable")
                                .with(user("admin@library.test")
                                        .roles("ADMIN"))
                )
                .andExpect(status().isForbidden());

        verifyNoInteractions(adminUserService);
    }

    @Test
    void administratorCanDisableAccount()
            throws Exception {

        mockMvc.perform(
                        post("/admin/users/10/disable")
                                .with(user("admin@library.test")
                                        .roles("ADMIN"))
                                .with(csrf())
                )
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/users"))
                .andExpect(flash().attribute(
                        "successMessage",
                        "Account disabled successfully."
                ));

        verify(adminUserService).setAccountEnabled(
                10L,
                false
        );
    }

    @Test
    void administratorCanEnableAccount()
            throws Exception {

        mockMvc.perform(
                        post("/admin/users/20/enable")
                                .with(user("admin@library.test")
                                        .roles("ADMIN"))
                                .with(csrf())
                )
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/users"))
                .andExpect(flash().attribute(
                        "successMessage",
                        "Account enabled successfully."
                ));

        verify(adminUserService).setAccountEnabled(
                20L,
                true
        );
    }

    @Test
    void invalidAccountOperationShowsError()
            throws Exception {

        doThrow(new InvalidUserAccountOperationException(
                "Administrator accounts cannot be enabled or disabled."
        )).when(adminUserService).setAccountEnabled(
                30L,
                false
        );

        mockMvc.perform(
                        post("/admin/users/30/disable")
                                .with(user("admin@library.test")
                                        .roles("ADMIN"))
                                .with(csrf())
                )
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/users"))
                .andExpect(flash().attribute(
                        "errorMessage",
                        "Administrator accounts cannot be enabled or disabled."
                ));
    }

    @Test
    void missingAccountReturnsNotFound()
            throws Exception {

        doThrow(new UserAccountNotFoundException(
                999L
        )).when(adminUserService).setAccountEnabled(
                999L,
                false
        );

        mockMvc.perform(
                        post("/admin/users/999/disable")
                                .with(user("admin@library.test")
                                        .roles("ADMIN"))
                                .with(csrf())
                )
                .andExpect(status().isNotFound());
    }

    @Test
    void anonymousVisitorCannotSeeAdminNavigation()
            throws Exception {

        stubCatalog();

        mockMvc.perform(get("/catalog"))
                .andExpect(status().isOk())
                .andExpect(content().string(
                        not(containsString("href=\"/admin/users\""))
                ));
    }

    @Test
    void memberCannotSeeAdminNavigation()
            throws Exception {

        stubCatalog();

        mockMvc.perform(
                        get("/catalog")
                                .with(user("member@library.test")
                                        .roles("MEMBER"))
                )
                .andExpect(status().isOk())
                .andExpect(content().string(
                        not(containsString("href=\"/admin/users\""))
                ));
    }

    @Test
    void librarianCannotSeeAdminNavigation()
            throws Exception {

        stubCatalog();

        mockMvc.perform(
                        get("/catalog")
                                .with(user("librarian@library.test")
                                        .roles("LIBRARIAN"))
                )
                .andExpect(status().isOk())
                .andExpect(content().string(
                        not(containsString("href=\"/admin/users\""))
                ));
    }

    @Test
    void administratorCanSeeAdminNavigation()
            throws Exception {

        stubCatalog();

        mockMvc.perform(
                        get("/catalog")
                                .with(user("admin@library.test")
                                        .roles("ADMIN"))
                )
                .andExpect(status().isOk())
                .andExpect(content().string(
                        containsString("User Management")
                ))
                .andExpect(content().string(
                        containsString("href=\"/admin/users\"")
                ));
    }

    private void stubCatalog() {
        when(bookTitleService.search(
                any(BookCatalogSearchCriteria.class)
        )).thenReturn(Page.empty());

        when(categoryQueryService.findAll())
                .thenReturn(List.of());
    }

    private void stubAccounts() {
        when(adminUserService.findAllUsers())
                .thenReturn(List.of(
                        new UserAccountSummary(
                                10L,
                                "member@library.test",
                                "Test",
                                "Member",
                                true,
                                List.of("MEMBER")
                        ),
                        new UserAccountSummary(
                                20L,
                                "librarian@library.test",
                                "Test",
                                "Librarian",
                                false,
                                List.of("LIBRARIAN")
                        ),
                        new UserAccountSummary(
                                30L,
                                "admin@library.test",
                                "Test",
                                "Administrator",
                                true,
                                List.of("ADMIN")
                        )
                ));
    }
}
