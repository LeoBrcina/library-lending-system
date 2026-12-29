package hr.algebra.librarylendingsystem.security;

import hr.algebra.librarylendingsystem.repository.AppUserRepository;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.AuthorizationFilter;
import tools.jackson.databind.json.JsonMapper;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class WebSecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            ObjectProvider<AppUserRepository> appUserRepository,
            JsonMapper jsonMapper
    ) throws Exception {

        http.authorizeHttpRequests(authorize -> authorize
                .requestMatchers(
                        "/login",
                        "/register",
                        "/css/**",
                        "/js/**",
                        "/images/**",
                        "/favicon.ico",
                        "/error"
                ).permitAll()

                // Prevent Chrome DevTools discovery requests
                // from becoming saved login destinations.
                .requestMatchers(
                        HttpMethod.GET,
                        "/.well-known/appspecific/com.chrome.devtools.json"
                ).permitAll()

                .requestMatchers(
                        HttpMethod.GET,
                        "/swagger-ui.html",
                        "/swagger-ui/**",
                        "/v3/api-docs",
                        "/v3/api-docs/**",
                        "/v3/api-docs.yaml"
                ).permitAll()

                .requestMatchers(
                        HttpMethod.GET,
                        "/api/v1/book-titles",
                        "/api/v1/book-titles/{id}",
                        "/api/v1/book-titles/{bookTitleId}/copies",
                        "/api/v1/book-titles/{bookTitleId}/copies/{copyId}"
                ).permitAll()

                .requestMatchers(
                        HttpMethod.POST,
                        "/api/v1/book-titles"
                ).hasAnyRole("LIBRARIAN", "ADMIN")

                .requestMatchers(
                        HttpMethod.PUT,
                        "/api/v1/book-titles/{id}"
                ).hasAnyRole("LIBRARIAN", "ADMIN")

                .requestMatchers(
                        HttpMethod.POST,
                        "/api/v1/book-titles/{id}/deactivate"
                ).hasAnyRole("LIBRARIAN", "ADMIN")

                .requestMatchers(
                        HttpMethod.DELETE,
                        "/api/v1/book-titles/{id}"
                ).hasAnyRole("LIBRARIAN", "ADMIN")

                .requestMatchers(
                        HttpMethod.POST,
                        "/api/v1/book-titles/{bookTitleId}/copies"
                ).hasAnyRole("LIBRARIAN", "ADMIN")

                .requestMatchers(
                        HttpMethod.PUT,
                        "/api/v1/book-titles/{bookTitleId}/copies/{copyId}"
                ).hasAnyRole("LIBRARIAN", "ADMIN")

                .requestMatchers(
                        HttpMethod.POST,
                        "/api/v1/book-titles/{bookTitleId}/copies/{copyId}/release",
                        "/api/v1/book-titles/{bookTitleId}/copies/{copyId}/withdraw"
                ).hasAnyRole("LIBRARIAN", "ADMIN")

                .requestMatchers(
                        HttpMethod.DELETE,
                        "/api/v1/book-titles/{bookTitleId}/copies/{copyId}"
                ).hasAnyRole("LIBRARIAN", "ADMIN")

                .requestMatchers("/api/v1/member/**")
                .hasRole("MEMBER")

                .requestMatchers("/api/v1/staff/**")
                .hasAnyRole("LIBRARIAN", "ADMIN")

                .requestMatchers(
                        HttpMethod.GET,
                        "/",
                        "/catalog"
                ).permitAll()

                .requestMatchers(
                        HttpMethod.GET,
                        "/catalog/{id:[0-9]+}"
                ).permitAll()

                .requestMatchers("/catalog/**")
                .hasAnyRole("LIBRARIAN", "ADMIN")

                .requestMatchers("/admin/**")
                .hasRole("ADMIN")

                .requestMatchers("/member/**")
                .hasRole("MEMBER")

                .requestMatchers("/staff/**")
                .hasAnyRole("LIBRARIAN", "ADMIN")

                .anyRequest()
                .authenticated()
        );

        http.exceptionHandling(exceptions -> exceptions
                .accessDeniedHandler(
                        new ApiAccessDeniedHandler(jsonMapper)
                )
        );

        http.formLogin(form -> form
                .loginPage("/login")
                .defaultSuccessUrl("/catalog", false)
                .permitAll()
        );

        http.logout(logout -> logout
                .logoutUrl("/logout")
                .logoutSuccessUrl("/login?logout")
                .invalidateHttpSession(true)
                .clearAuthentication(true)
                .permitAll()
        );

        http.addFilterBefore(
                new ActiveAccountSessionFilter(appUserRepository),
                AuthorizationFilter.class
        );

        return http.build();
    }
}