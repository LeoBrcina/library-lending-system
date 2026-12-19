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

import java.util.List;
import java.util.regex.Pattern;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(BookCatalogController.class)
@Import(WebSecurityConfig.class)
class PurchaseSuggestionNavigationTests {

    private static final String SUGGESTION_LINK =
            "href=\"/member/purchase-suggestions\"";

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

        when(categoryQueryService.findAll())
                .thenReturn(List.of());
    }

    @Test
    void memberSeesSuggestionLinkOnDesktopAndMobile()
            throws Exception {

        String html = mockMvc.perform(
                        get("/catalog")
                                .with(user("member@library.test")
                                        .roles("MEMBER"))
                )
                .andExpect(status().isOk())
                .andExpect(content().string(
                        containsString("My Purchase Suggestions")
                ))
                .andReturn()
                .getResponse()
                .getContentAsString();

        assertEquals(
                2L,
                Pattern.compile(
                                Pattern.quote(SUGGESTION_LINK)
                        )
                        .matcher(html)
                        .results()
                        .count()
        );
    }

    @Test
    void catalogRemainsActiveWhenMemberVisitsCatalog()
            throws Exception {

        String html = mockMvc.perform(
                        get("/catalog")
                                .with(user("member@library.test")
                                        .roles("MEMBER"))
                )
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        assertEquals(
                2L,
                Pattern.compile(
                                "<a\\b(?=[^>]*href=\"/catalog\")"
                                        + "(?=[^>]*aria-current=\"page\")[^>]*>"
                        )
                        .matcher(html)
                        .results()
                        .count()
        );

        assertEquals(
                0L,
                Pattern.compile(
                                "<a\\b(?=[^>]*href=\"/member/purchase-suggestions\")"
                                        + "(?=[^>]*aria-current=\"page\")[^>]*>"
                        )
                        .matcher(html)
                        .results()
                        .count()
        );
    }

    @Test
    void anonymousVisitorDoesNotSeeSuggestionLink()
            throws Exception {

        mockMvc.perform(get("/catalog"))
                .andExpect(status().isOk())
                .andExpect(content().string(
                        not(containsString(SUGGESTION_LINK))
                ));
    }

    @Test
    void librarianWithoutMemberRoleDoesNotSeeSuggestionLink()
            throws Exception {

        mockMvc.perform(
                        get("/catalog")
                                .with(user("librarian@library.test")
                                        .roles("LIBRARIAN"))
                )
                .andExpect(status().isOk())
                .andExpect(content().string(
                        not(containsString(SUGGESTION_LINK))
                ));
    }

    @Test
    void administratorWithoutMemberRoleDoesNotSeeSuggestionLink()
            throws Exception {

        mockMvc.perform(
                        get("/catalog")
                                .with(user("admin@library.test")
                                        .roles("ADMIN"))
                )
                .andExpect(status().isOk())
                .andExpect(content().string(
                        not(containsString(SUGGESTION_LINK))
                ));
    }
}