package hr.algebra.librarylendingsystem.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.LocaleResolver;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.servlet.i18n.CookieLocaleResolver;
import org.springframework.web.servlet.i18n.LocaleChangeInterceptor;

import java.time.Duration;
import java.util.Locale;

@Configuration(proxyBeanMethods = false)
public class InternationalizationConfig
        implements WebMvcConfigurer {

    private static final Locale ENGLISH = Locale.ENGLISH;
    private static final Locale CROATIAN = Locale.forLanguageTag("hr");

    private static final String COOKIE_NAME = "library-language";

    @Bean
    public LocaleResolver localeResolver() {
        CookieLocaleResolver resolver =
                new CookieLocaleResolver(COOKIE_NAME) {

                    @Override
                    protected Locale parseLocaleValue(
                            String localeValue
                    ) {
                        return parseSupportedLocale(localeValue);
                    }
                };

        resolver.setDefaultLocale(ENGLISH);
        resolver.setCookieMaxAge(Duration.ofDays(365));
        resolver.setCookiePath("/");
        resolver.setCookieHttpOnly(true);
        resolver.setCookieSameSite("Lax");
        resolver.setRejectInvalidCookies(false);

        return resolver;
    }

    private LocaleChangeInterceptor languageInterceptor() {
        LocaleChangeInterceptor interceptor =
                new LocaleChangeInterceptor() {

                    @Override
                    protected Locale parseLocaleValue(
                            String localeValue
                    ) {
                        return parseSupportedLocale(localeValue);
                    }
                };

        interceptor.setParamName("lang");
        interceptor.setHttpMethods("GET");
        interceptor.setIgnoreInvalidLocale(true);

        return interceptor;
    }

    @Override
    public void addInterceptors(
            InterceptorRegistry registry
    ) {
        registry.addInterceptor(languageInterceptor())
                .excludePathPatterns(
                        "/api/**",
                        "/v3/api-docs/**",
                        "/v3/api-docs.yaml",
                        "/swagger-ui/**",
                        "/swagger-ui.html",
                        "/css/**",
                        "/js/**",
                        "/images/**",
                        "/favicon.ico",
                        "/error"
                );
    }

    private static Locale parseSupportedLocale(
            String localeValue
    ) {
        return switch (localeValue) {
            case "en" -> ENGLISH;
            case "hr" -> CROATIAN;
            default -> throw new IllegalArgumentException(
                    "Unsupported application language."
            );
        };
    }
}
