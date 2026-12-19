package hr.algebra.librarylendingsystem;

import hr.algebra.librarylendingsystem.security.WebSecurityConfig;
import hr.algebra.librarylendingsystem.service.AdminUserService;
import hr.algebra.librarylendingsystem.service.BookTitleService;
import hr.algebra.librarylendingsystem.service.CategoryQueryService;
import hr.algebra.librarylendingsystem.service.dto.BookCatalogSearchCriteria;
import hr.algebra.librarylendingsystem.web.AdminUserManagementController;
import hr.algebra.librarylendingsystem.web.BookCatalogController;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest({
        BookCatalogController.class,
        AdminUserManagementController.class
})
@Import(WebSecurityConfig.class)
class MobileNavigationTests {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private BookTitleService bookTitleService;

    @MockitoBean
    private CategoryQueryService categoryQueryService;

    @MockitoBean
    private AdminUserService adminUserService;

    @BeforeEach
    void setUp() {
        when(bookTitleService.search(
                any(BookCatalogSearchCriteria.class)
        )).thenReturn(Page.empty());

        when(categoryQueryService.findAll())
                .thenReturn(List.of());

        when(adminUserService.findAllUsers())
                .thenReturn(List.of());
    }

    @Test
    void anonymousVisitorHasPublicMobileNavigation()
            throws Exception {

        mockMvc.perform(get("/catalog"))
                .andExpect(status().isOk())
                .andExpect(content().string(
                        containsString("class=\"mobile-navigation\"")
                ))
                .andExpect(content().string(
                        containsString("mobile-navigation__toggle")
                ))
                .andExpect(content().string(
                        containsString("Mobile navigation")
                ))
                .andExpect(content().string(
                        containsString("href=\"/login\"")
                ))
                .andExpect(content().string(
                        containsString("href=\"/register\"")
                ))
                .andExpect(content().string(
                        not(containsString("href=\"/admin/users\""))
                ))
                .andExpect(content().string(
                        not(containsString("mobile-navigation__logout"))
                ));
    }

    @Test
    void memberHasAccountNavigationWithoutStaffLinks()
            throws Exception {

        mockMvc.perform(
                        get("/catalog")
                                .with(user("member@library.test")
                                        .roles("MEMBER"))
                )
                .andExpect(status().isOk())
                .andExpect(content().string(
                        containsString("mobile-navigation__account-email")
                ))
                .andExpect(content().string(
                        containsString("member@library.test")
                ))
                .andExpect(content().string(
                        containsString("mobile-navigation__logout")
                ))
                .andExpect(content().string(
                        not(containsString("Circulation (coming soon)"))
                ))
                .andExpect(content().string(
                        not(containsString("href=\"/admin/users\""))
                ));
    }

    @Test
    void librarianHasStaffNavigationButNoAdminLink()
            throws Exception {

        mockMvc.perform(
                        get("/catalog")
                                .with(user("librarian@library.test")
                                        .roles("LIBRARIAN"))
                )
                .andExpect(status().isOk())
                .andExpect(content().string(
                        containsString("Circulation (coming soon)")
                ))
                .andExpect(content().string(
                        containsString(
                                "href=\"/staff/acquisitions\""
                        )
                ))
                .andExpect(content().string(
                        not(containsString(
                                "Acquisitions (coming soon)"
                        ))
                ))
                .andExpect(content().string(
                        containsString("mobile-navigation__logout")
                ))
                .andExpect(content().string(
                        not(containsString("href=\"/admin/users\""))
                ));
    }

    @Test
    void administratorHasAdminNavigationLink()
            throws Exception {

        mockMvc.perform(
                        get("/catalog")
                                .with(user("admin@library.test")
                                        .roles("ADMIN"))
                )
                .andExpect(status().isOk())
                .andExpect(content().string(
                        containsString("class=\"mobile-navigation\"")
                ))
                .andExpect(content().string(
                        containsString("href=\"/admin/users\"")
                ))
                .andExpect(content().string(
                        containsString("User Management")
                ));
    }

    @Test
    void adminPageUsesSharedMenuAndActiveNavigation()
            throws Exception {

        mockMvc.perform(
                        get("/admin/users")
                                .with(user("admin@library.test")
                                        .roles("ADMIN"))
                )
                .andExpect(status().isOk())
                .andExpect(content().string(
                        containsString("mobile-navigation__panel")
                ))
                .andExpect(content().string(
                        containsString("mobile-navigation__link--active")
                ))
                .andExpect(content().string(
                        containsString("User administration")
                ))
                .andExpect(content().string(
                        containsString("Back to Catalog")
                ));
    }

    @Test
    void oldMobileAdminShortcutIsRemoved()
            throws Exception {

        mockMvc.perform(
                        get("/catalog")
                                .with(user("admin@library.test")
                                        .roles("ADMIN"))
                )
                .andExpect(status().isOk())
                .andExpect(content().string(
                        not(containsString("admin-mobile-shortcut"))
                ));
    }
}
