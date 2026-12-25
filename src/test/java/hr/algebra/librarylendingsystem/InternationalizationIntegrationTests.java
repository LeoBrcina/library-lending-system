package hr.algebra.librarylendingsystem;

import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.MessageSource;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.web.servlet.LocaleResolver;
import org.springframework.web.servlet.support.RequestContextUtils;

import java.util.Locale;
import java.util.Objects;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "library.ai.provider=stub",
        "library.ai.gemini.api-key="
})
@AutoConfigureMockMvc
class InternationalizationIntegrationTests {

    private static final String COOKIE_NAME =
            "library-language";

    private static final Locale ENGLISH =
            Locale.ENGLISH;

    private static final Locale CROATIAN =
            Locale.forLanguageTag("hr");

    private static final int COOKIE_MAX_AGE =
            365 * 24 * 60 * 60;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private MessageSource messageSource;

    @Autowired
    private LocaleResolver localeResolver;

    @Test
    void shouldDefaultToEnglishWithoutLanguagePreference()
            throws Exception {

        MvcResult result = mockMvc.perform(get("/login"))
                .andExpect(status().isOk())
                .andReturn();

        assertThat(resolvedLocale(result))
                .isEqualTo(ENGLISH);

        assertThat(result.getResponse().getCookie(COOKIE_NAME))
                .isNull();
    }

    @Test
    void shouldDefaultToEnglishRegardlessOfBrowserLanguage()
            throws Exception {

        MvcResult result = mockMvc.perform(
                        get("/login")
                                .header(
                                        HttpHeaders.ACCEPT_LANGUAGE,
                                        "hr-HR,hr;q=0.9"
                                )
                                .locale(CROATIAN)
                )
                .andExpect(status().isOk())
                .andReturn();

        assertThat(resolvedLocale(result))
                .isEqualTo(ENGLISH);
    }

    @Test
    void shouldSwitchToCroatianAndCreatePersistentCookie()
            throws Exception {

        MvcResult result = mockMvc.perform(
                        get("/login").param("lang", "hr")
                )
                .andExpect(status().isOk())
                .andExpect(cookie().value(COOKIE_NAME, "hr"))
                .andExpect(cookie().maxAge(
                        COOKIE_NAME,
                        COOKIE_MAX_AGE
                ))
                .andExpect(cookie().path(COOKIE_NAME, "/"))
                .andExpect(cookie().httpOnly(COOKIE_NAME, true))
                .andReturn();

        assertThat(resolvedLocale(result))
                .isEqualTo(CROATIAN);

        assertThat(result.getResponse()
                .getHeaders(HttpHeaders.SET_COOKIE))
                .anySatisfy(header ->
                        assertThat(header)
                                .contains(COOKIE_NAME + "=hr")
                                .contains("SameSite=Lax")
                );
    }

    @Test
    void shouldSwitchBackToEnglish()
            throws Exception {

        MvcResult result = mockMvc.perform(
                        get("/login")
                                .cookie(languageCookie("hr"))
                                .param("lang", "en")
                )
                .andExpect(status().isOk())
                .andExpect(cookie().value(COOKIE_NAME, "en"))
                .andReturn();

        assertThat(resolvedLocale(result))
                .isEqualTo(ENGLISH);
    }

    @Test
    void shouldRetainCroatianAcrossIndependentRequests()
            throws Exception {

        MvcResult selection = mockMvc.perform(
                        get("/login").param("lang", "hr")
                )
                .andExpect(status().isOk())
                .andReturn();

        Cookie selectedLanguage = Objects.requireNonNull(
                selection.getResponse().getCookie(COOKIE_NAME)
        );

        MvcResult nextRequest = mockMvc.perform(
                        get("/register")
                                .cookie(selectedLanguage)
                )
                .andExpect(status().isOk())
                .andReturn();

        assertThat(resolvedLocale(nextRequest))
                .isEqualTo(CROATIAN);
    }

    @Test
    void shouldResolveExistingEnglishCookie()
            throws Exception {

        MvcResult result = mockMvc.perform(
                        get("/login")
                                .cookie(languageCookie("en"))
                )
                .andExpect(status().isOk())
                .andReturn();

        assertThat(resolvedLocale(result))
                .isEqualTo(ENGLISH);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "de",
            "fr",
            "hr-HR",
            "en-US",
            "HR",
            "",
            "invalid_locale"
    })
    void shouldIgnoreUnsupportedLanguageParameter(
            String language
    ) throws Exception {

        MvcResult result = mockMvc.perform(
                        get("/login")
                                .cookie(languageCookie("hr"))
                                .param("lang", language)
                )
                .andExpect(status().isOk())
                .andReturn();

        assertThat(resolvedLocale(result))
                .isEqualTo(CROATIAN);

        assertThat(result.getResponse().getCookie(COOKIE_NAME))
                .isNull();
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "de",
            "fr",
            "hr-HR",
            "en-US",
            "invalid_locale"
    })
    void shouldFallbackToEnglishForInvalidLanguageCookie(
            String language
    ) throws Exception {

        MvcResult result = mockMvc.perform(
                        get("/login")
                                .cookie(languageCookie(language))
                )
                .andExpect(status().isOk())
                .andReturn();

        assertThat(resolvedLocale(result))
                .isEqualTo(ENGLISH);
    }

    @Test
    void shouldAllowValidParameterToReplaceInvalidCookie()
            throws Exception {

        MvcResult result = mockMvc.perform(
                        get("/login")
                                .cookie(languageCookie("de"))
                                .param("lang", "hr")
                )
                .andExpect(status().isOk())
                .andExpect(cookie().value(COOKIE_NAME, "hr"))
                .andReturn();

        assertThat(resolvedLocale(result))
                .isEqualTo(CROATIAN);
    }

    @Test
    void shouldNotChangeLanguageThroughRestApi()
            throws Exception {

        MvcResult result = mockMvc.perform(
                        get("/api/v1/book-titles")
                                .cookie(languageCookie("en"))
                                .param("lang", "hr")
                )
                .andExpect(status().isOk())
                .andReturn();

        assertThat(resolvedLocale(result))
                .isEqualTo(ENGLISH);

        assertThat(result.getResponse().getCookie(COOKIE_NAME))
                .isNull();
    }

    @Test
    void shouldNotChangeLanguageThroughRegistrationPost()
            throws Exception {

        MvcResult result = mockMvc.perform(
                        post("/register")
                                .with(csrf())
                                .cookie(languageCookie("hr"))
                                .param("lang", "en")
                )
                .andExpect(status().isOk())
                .andReturn();

        assertThat(resolvedLocale(result))
                .isEqualTo(CROATIAN);

        assertThat(result.getResponse().getCookie(COOKIE_NAME))
                .isNull();
    }

    @Test
    void shouldResolveEnglishMessages() {
        assertThat(messageSource.getMessage(
                "nav.catalog",
                null,
                ENGLISH
        )).isEqualTo("Catalog");

        assertThat(messageSource.getMessage(
                "common.save",
                null,
                ENGLISH
        )).isEqualTo("Save");

        assertThat(messageSource.getMessage(
                "role.librarian",
                null,
                ENGLISH
        )).isEqualTo("Librarian");
    }

    @Test
    void shouldResolveCroatianMessagesWithCorrectCharacters() {
        assertThat(messageSource.getMessage(
                "nav.catalog",
                null,
                CROATIAN
        )).isEqualTo("Katalog");

        assertThat(messageSource.getMessage(
                "common.search",
                null,
                CROATIAN
        )).isEqualTo("Pretraži");

        assertThat(messageSource.getMessage(
                "role.librarian",
                null,
                CROATIAN
        )).isEqualTo("Knjižničar");

        assertThat(messageSource.getMessage(
                "role.member",
                null,
                CROATIAN
        )).isEqualTo("Član");
    }

    @Test
    void shouldUseEnglishBundleForUnsupportedMessageLocale() {
        assertThat(messageSource.getMessage(
                "nav.catalog",
                null,
                Locale.GERMAN
        )).isEqualTo("Catalog");
    }

    @Test
    void shouldRegisterConfiguredLocaleResolver() {
        assertThat(localeResolver)
                .isNotNull()
                .isInstanceOf(
                        org.springframework.web.servlet.i18n
                                .CookieLocaleResolver.class
                );
    }

    private Cookie languageCookie(String language) {
        return new Cookie(COOKIE_NAME, language);
    }

    private Locale resolvedLocale(MvcResult result) {
        return RequestContextUtils.getLocale(
                result.getRequest()
        );
    }
}
