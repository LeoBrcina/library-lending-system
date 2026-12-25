package hr.algebra.librarylendingsystem;

import hr.algebra.librarylendingsystem.config.InternationalizationConfig;
import hr.algebra.librarylendingsystem.security.WebSecurityConfig;
import hr.algebra.librarylendingsystem.service.BookTitleService;
import hr.algebra.librarylendingsystem.service.CategoryQueryService;
import hr.algebra.librarylendingsystem.service.dto.BookCatalogSearchCriteria;
import hr.algebra.librarylendingsystem.web.BookCatalogController;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.regex.Matcher;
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
@Import({
        WebSecurityConfig.class,
        InternationalizationConfig.class
})
class LocalizedNavigationTests {

    private static final String COOKIE_NAME =
            "library-language";

    private static final Pattern LANGUAGE_SWITCHER_PATTERN =
            Pattern.compile(
                    "<nav\\b(?=[^>]*\\sclass=\"language-switcher\")"
                            + "[^>]*>(.*?)</nav\\s*>",
                    Pattern.CASE_INSENSITIVE | Pattern.DOTALL
            );

    private static final Pattern ANCHOR_PATTERN =
            Pattern.compile(
                    "<a\\b[^>]*>",
                    Pattern.CASE_INSENSITIVE
            );

    private static final Pattern CURRENT_LANGUAGE_PATTERN =
            Pattern.compile(
                    "\\saria-current=\"true\""
            );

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
    void shouldRenderEnglishNavigationByDefault()
            throws Exception {

        mockMvc.perform(get("/catalog"))
                .andExpect(status().isOk())
                .andExpect(content().string(
                        containsString("Book Catalog")
                ))
                .andExpect(content().string(
                        containsString("Library catalog")
                ))
                .andExpect(content().string(
                        containsString("Main navigation")
                ))
                .andExpect(content().string(
                        containsString("Mobile navigation")
                ))
                .andExpect(content().string(
                        containsString("Sign in")
                ));
    }

    @Test
    void shouldRenderCroatianNavigationAfterLanguageSwitch()
            throws Exception {

        mockMvc.perform(
                        get("/catalog").param("lang", "hr")
                )
                .andExpect(status().isOk())
                .andExpect(cookie().value(COOKIE_NAME, "hr"))
                .andExpect(content().string(
                        containsString("P03 Knjižnica")
                ))
                .andExpect(content().string(
                        containsString("Katalog knjižnice")
                ))
                .andExpect(content().string(
                        containsString("Glavna navigacija")
                ))
                .andExpect(content().string(
                        containsString("Mobilna navigacija")
                ))
                .andExpect(content().string(
                        containsString("Prijava")
                ));
    }

    @Test
    void shouldRenderCroatianNavigationFromExistingCookie()
            throws Exception {

        mockMvc.perform(
                        get("/catalog")
                                .cookie(languageCookie("hr"))
                )
                .andExpect(status().isOk())
                .andExpect(content().string(
                        containsString("Katalog knjiga")
                ))
                .andExpect(content().string(
                        containsString("Izradi račun")
                ))
                .andExpect(content().string(
                        not(containsString("Sign in"))
                ));
    }

    @Test
    void shouldRenderCroatianMemberNavigationWithoutStaffLinks()
            throws Exception {

        mockMvc.perform(
                        get("/catalog")
                                .cookie(languageCookie("hr"))
                                .with(user("member@library.test")
                                        .roles("MEMBER"))
                )
                .andExpect(status().isOk())
                .andExpect(content().string(
                        containsString(
                                "Moji prijedlozi za nabavu"
                        )
                ))
                .andExpect(content().string(
                        containsString("Odjava")
                ))
                .andExpect(content().string(
                        containsString("member@library.test")
                ))
                .andExpect(content().string(
                        not(containsString(
                                "href=\"/staff/acquisitions\""
                        ))
                ))
                .andExpect(content().string(
                        not(containsString(
                                "href=\"/admin/users\""
                        ))
                ));
    }

    @Test
    void shouldRenderCroatianLibrarianNavigation()
            throws Exception {

        mockMvc.perform(
                        get("/catalog")
                                .cookie(languageCookie("hr"))
                                .with(user("librarian@library.test")
                                        .roles("LIBRARIAN"))
                )
                .andExpect(status().isOk())
                .andExpect(content().string(
                        containsString(
                                "Radni prostor knjižničara"
                        )
                ))
                .andExpect(content().string(
                        containsString("Upravljanje knjigama")
                ))
                .andExpect(content().string(
                        containsString(
                                "Posudba i povrat (uskoro)"
                        )
                ))
                .andExpect(content().string(
                        containsString(
                                "href=\"/staff/acquisitions\""
                        )
                ))
                .andExpect(content().string(
                        not(containsString(
                                "href=\"/admin/users\""
                        ))
                ));
    }

    @Test
    void shouldRenderCroatianAdministratorNavigation()
            throws Exception {

        mockMvc.perform(
                        get("/catalog")
                                .cookie(languageCookie("hr"))
                                .with(user("admin@library.test")
                                        .roles("ADMIN"))
                )
                .andExpect(status().isOk())
                .andExpect(content().string(
                        containsString(
                                "Upravljanje korisnicima"
                        )
                ))
                .andExpect(content().string(
                        containsString(
                                "href=\"/admin/users\""
                        )
                ))
                .andExpect(content().string(
                        containsString("Odjava")
                ));
    }

    @Test
    void shouldRenderLanguageSelector()
            throws Exception {

        mockMvc.perform(get("/catalog"))
                .andExpect(status().isOk())
                .andExpect(content().string(
                        containsString(
                                "class=\"language-switcher\""
                        )
                ))
                .andExpect(content().string(
                        containsString(
                                "href=\"/catalog?lang=en\""
                        )
                ))
                .andExpect(content().string(
                        containsString(
                                "href=\"/catalog?lang=hr\""
                        )
                ))
                .andExpect(content().string(
                        containsString("hreflang=\"en\"")
                ))
                .andExpect(content().string(
                        containsString("hreflang=\"hr\"")
                ));
    }

    @Test
    void shouldMarkEnglishAsCurrentLanguage()
            throws Exception {

        String html = mockMvc.perform(get("/catalog"))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        assertCurrentLanguage(html, "en");
    }

    @Test
    void shouldMarkCroatianAsCurrentLanguage()
            throws Exception {

        String html = mockMvc.perform(
                        get("/catalog")
                                .cookie(languageCookie("hr"))
                )
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        assertCurrentLanguage(html, "hr");
    }

    @Test
    void shouldPreserveCatalogSearchWhenGeneratingLanguageLinks()
            throws Exception {

        mockMvc.perform(
                        get("/catalog?searchText=Java&page=0")
                )
                .andExpect(status().isOk())
                .andExpect(content().string(
                        containsString(
                                "/catalog?searchText=Java"
                                        + "&amp;page=0"
                                        + "&amp;lang=hr"
                        )
                ))
                .andExpect(content().string(
                        containsString(
                                "/catalog?searchText=Java"
                                        + "&amp;page=0"
                                        + "&amp;lang=en"
                        )
                ));
    }

    @Test
    void shouldPreserveActiveCatalogNavigationInCroatian()
            throws Exception {

        mockMvc.perform(
                        get("/catalog")
                                .cookie(languageCookie("hr"))
                )
                .andExpect(status().isOk())
                .andExpect(content().string(
                        containsString(
                                "sidebar-navigation__item--active"
                        )
                ))
                .andExpect(content().string(
                        containsString(
                                "mobile-navigation__link--active"
                        )
                ))
                .andExpect(content().string(
                        containsString("aria-current=\"page\"")
                ));
    }

    @Test
    void shouldRetainCsrfProtectedLogoutInCroatian()
            throws Exception {

        mockMvc.perform(
                        get("/catalog")
                                .cookie(languageCookie("hr"))
                                .with(user("member@library.test")
                                        .roles("MEMBER"))
                )
                .andExpect(status().isOk())
                .andExpect(content().string(
                        containsString("action=\"/logout\"")
                ))
                .andExpect(content().string(
                        containsString("method=\"post\"")
                ))
                .andExpect(content().string(
                        containsString("name=\"_csrf\"")
                ))
                .andExpect(content().string(
                        containsString("Odjava")
                ));
    }

    @Test
    void shouldSwitchBackToEnglishNavigation()
            throws Exception {

        mockMvc.perform(
                        get("/catalog")
                                .cookie(languageCookie("hr"))
                                .param("lang", "en")
                )
                .andExpect(status().isOk())
                .andExpect(cookie().value(COOKIE_NAME, "en"))
                .andExpect(content().string(
                        containsString("Library catalog")
                ))
                .andExpect(content().string(
                        containsString("Sign in")
                ))
                .andExpect(content().string(
                        not(containsString("Katalog knjižnice"))
                ));
    }

    private void assertCurrentLanguage(
            String html,
            String expectedLanguage
    ) {
        String inactiveLanguage =
                "en".equals(expectedLanguage) ? "hr" : "en";

        Pattern expectedLanguagePattern = Pattern.compile(
                "\\shreflang=\""
                        + Pattern.quote(expectedLanguage)
                        + "\""
        );

        Pattern inactiveLanguagePattern = Pattern.compile(
                "\\shreflang=\""
                        + Pattern.quote(inactiveLanguage)
                        + "\""
        );

        Matcher switcherMatcher =
                LANGUAGE_SWITCHER_PATTERN.matcher(html);

        int switcherCount = 0;

        while (switcherMatcher.find()) {
            switcherCount++;

            Matcher anchorMatcher =
                    ANCHOR_PATTERN.matcher(
                            switcherMatcher.group(1)
                    );

            int currentLinkCount = 0;
            int expectedLinkCount = 0;
            int inactiveLinkCount = 0;
            int expectedCurrentCount = 0;
            int inactiveCurrentCount = 0;

            while (anchorMatcher.find()) {
                String anchor = anchorMatcher.group();

                boolean current =
                        CURRENT_LANGUAGE_PATTERN
                                .matcher(anchor)
                                .find();

                boolean expected =
                        expectedLanguagePattern
                                .matcher(anchor)
                                .find();

                boolean inactive =
                        inactiveLanguagePattern
                                .matcher(anchor)
                                .find();

                if (current) {
                    currentLinkCount++;
                }

                if (expected) {
                    expectedLinkCount++;

                    if (current) {
                        expectedCurrentCount++;
                    }
                }

                if (inactive) {
                    inactiveLinkCount++;

                    if (current) {
                        inactiveCurrentCount++;
                    }
                }
            }

            String context =
                    "Language switcher " + switcherCount;

            assertEquals(
                    1,
                    expectedLinkCount,
                    context + " must contain the selected language"
            );

            assertEquals(
                    1,
                    inactiveLinkCount,
                    context + " must contain the alternative language"
            );

            assertEquals(
                    1,
                    currentLinkCount,
                    context + " must have exactly one current language"
            );

            assertEquals(
                    1,
                    expectedCurrentCount,
                    context + " must mark "
                            + expectedLanguage + " as current"
            );

            assertEquals(
                    0,
                    inactiveCurrentCount,
                    context + " must not mark "
                            + inactiveLanguage + " as current"
            );
        }

        assertEquals(
                2,
                switcherCount,
                "Desktop and mobile language switchers must exist"
        );
    }

    private Cookie languageCookie(String language) {
        return new Cookie(COOKIE_NAME, language);
    }
}