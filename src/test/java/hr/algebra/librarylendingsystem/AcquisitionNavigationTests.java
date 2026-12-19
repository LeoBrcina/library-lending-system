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
class AcquisitionNavigationTests {

    private static final String ACQUISITIONS_LINK =
            "href=\"/staff/acquisitions\"";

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
    void librarianSeesAcquisitionLinkOnDesktopAndMobile()
            throws Exception {

        String html = mockMvc.perform(
                        get("/catalog")
                                .with(user("librarian@library.test")
                                        .roles("LIBRARIAN"))
                )
                .andExpect(status().isOk())
                .andExpect(content().string(
                        containsString(ACQUISITIONS_LINK)
                ))
                .andReturn()
                .getResponse()
                .getContentAsString();

        assertEquals(
                2L,
                Pattern.compile(
                                Pattern.quote(ACQUISITIONS_LINK)
                        )
                        .matcher(html)
                        .results()
                        .count()
        );
    }

    @Test
    void administratorSeesAcquisitionLinkOnDesktopAndMobile()
            throws Exception {

        String html = mockMvc.perform(
                        get("/catalog")
                                .with(user("admin@library.test")
                                        .roles("ADMIN"))
                )
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        assertEquals(
                2L,
                Pattern.compile(
                                Pattern.quote(ACQUISITIONS_LINK)
                        )
                        .matcher(html)
                        .results()
                        .count()
        );
    }

    @Test
    void memberDoesNotSeeAcquisitionLink()
            throws Exception {

        mockMvc.perform(
                        get("/catalog")
                                .with(user("member@library.test")
                                        .roles("MEMBER"))
                )
                .andExpect(status().isOk())
                .andExpect(content().string(
                        not(containsString(ACQUISITIONS_LINK))
                ));
    }

    @Test
    void anonymousVisitorDoesNotSeeAcquisitionLink()
            throws Exception {

        mockMvc.perform(get("/catalog"))
                .andExpect(status().isOk())
                .andExpect(content().string(
                        not(containsString(ACQUISITIONS_LINK))
                ));
    }

    @Test
    void catalogRemainsActiveWhenStaffVisitCatalog()
            throws Exception {

        String html = mockMvc.perform(
                        get("/catalog")
                                .with(user("librarian@library.test")
                                        .roles("LIBRARIAN"))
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
                                "<a\\b(?=[^>]*href=\"/staff/acquisitions\")"
                                        + "(?=[^>]*aria-current=\"page\")[^>]*>"
                        )
                        .matcher(html)
                        .results()
                        .count()
        );
    }
}