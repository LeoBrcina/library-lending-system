package hr.algebra.librarylendingsystem;

import hr.algebra.librarylendingsystem.repository.AppUserRepository;
import hr.algebra.librarylendingsystem.security.ActiveAccountSessionFilter;
import hr.algebra.librarylendingsystem.security.LibraryUserPrincipal;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ActiveAccountSessionFilterTests {

    private AppUserRepository appUserRepository;
    private ActiveAccountSessionFilter filter;

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() {
        appUserRepository = mock(AppUserRepository.class);

        ObjectProvider<AppUserRepository> provider =
                mock(ObjectProvider.class);

        when(provider.getObject())
                .thenReturn(appUserRepository);

        filter = new ActiveAccountSessionFilter(provider);
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void enabledDatabaseUserCanContinueRequest()
            throws Exception {

        authenticateLibraryUser("member@example.test");

        when(appUserRepository
                .existsByEmailIgnoreCaseAndEnabledTrue(
                        "member@example.test"
                ))
                .thenReturn(true);

        MockHttpServletRequest request =
                new MockHttpServletRequest("GET", "/catalog");

        MockHttpServletResponse response =
                new MockHttpServletResponse();

        MockFilterChain chain = new MockFilterChain();

        filter.doFilter(request, response, chain);

        assertSame(request, chain.getRequest());
        assertEquals(200, response.getStatus());

        assertNotNull(
                SecurityContextHolder.getContext()
                        .getAuthentication()
        );

        verify(appUserRepository)
                .existsByEmailIgnoreCaseAndEnabledTrue(
                        "member@example.test"
                );
    }

    @Test
    void disabledDatabaseUserIsLoggedOutBeforeRequest()
            throws Exception {

        authenticateLibraryUser("member@example.test");

        when(appUserRepository
                .existsByEmailIgnoreCaseAndEnabledTrue(
                        "member@example.test"
                ))
                .thenReturn(false);

        MockHttpServletRequest request =
                new MockHttpServletRequest("GET", "/catalog");

        MockHttpSession session = new MockHttpSession();
        request.setSession(session);

        MockHttpServletResponse response =
                new MockHttpServletResponse();

        MockFilterChain chain = new MockFilterChain();

        filter.doFilter(request, response, chain);

        assertEquals(302, response.getStatus());
        assertEquals("/login?error", response.getRedirectedUrl());

        assertTrue(session.isInvalid());
        assertNull(chain.getRequest());

        assertNull(
                SecurityContextHolder.getContext()
                        .getAuthentication()
        );
    }

    @Test
    void missingDatabaseAccountIsAlsoRejected()
            throws Exception {

        authenticateLibraryUser("removed@example.test");

        when(appUserRepository
                .existsByEmailIgnoreCaseAndEnabledTrue(
                        "removed@example.test"
                ))
                .thenReturn(false);

        MockHttpServletRequest request =
                new MockHttpServletRequest("GET", "/catalog");

        MockHttpServletResponse response =
                new MockHttpServletResponse();

        MockFilterChain chain = new MockFilterChain();

        filter.doFilter(request, response, chain);

        assertEquals("/login?error", response.getRedirectedUrl());
        assertNull(chain.getRequest());
    }

    @Test
    void syntheticSecurityTestUserDoesNotRequireDatabaseLookup()
            throws Exception {

        UserDetails testUser = User.withUsername("mock@example.test")
                .password("test-password")
                .roles("MEMBER")
                .build();

        authenticate(testUser, testUser.getAuthorities());

        MockHttpServletRequest request =
                new MockHttpServletRequest("GET", "/catalog");

        MockHttpServletResponse response =
                new MockHttpServletResponse();

        MockFilterChain chain = new MockFilterChain();

        filter.doFilter(request, response, chain);

        assertSame(request, chain.getRequest());

        verifyNoInteractions(appUserRepository);
    }

    @Test
    void anonymousVisitorDoesNotRequireDatabaseLookup()
            throws Exception {

        MockHttpServletRequest request =
                new MockHttpServletRequest("GET", "/catalog");

        MockHttpServletResponse response =
                new MockHttpServletResponse();

        MockFilterChain chain = new MockFilterChain();

        filter.doFilter(request, response, chain);

        assertSame(request, chain.getRequest());

        verifyNoInteractions(appUserRepository);
    }

    @Test
    void disabledUserRedirectRespectsApplicationContextPath()
            throws Exception {

        authenticateLibraryUser("member@example.test");

        when(appUserRepository
                .existsByEmailIgnoreCaseAndEnabledTrue(
                        "member@example.test"
                ))
                .thenReturn(false);

        MockHttpServletRequest request =
                new MockHttpServletRequest(
                        "GET",
                        "/library/catalog"
                );

        request.setContextPath("/library");

        MockHttpServletResponse response =
                new MockHttpServletResponse();

        MockFilterChain chain = new MockFilterChain();

        filter.doFilter(request, response, chain);

        assertEquals(
                "/library/login?error",
                response.getRedirectedUrl()
        );

        assertNull(chain.getRequest());
    }

    private void authenticateLibraryUser(String email) {
        LibraryUserPrincipal principal =
                new LibraryUserPrincipal(
                        email,
                        "test-password-hash",
                        true,
                        List.of(
                                new SimpleGrantedAuthority(
                                        "ROLE_MEMBER"
                                )
                        )
                );

        authenticate(
                principal,
                principal.getAuthorities()
        );
    }

    private void authenticate(
            Object principal,
            Collection<? extends GrantedAuthority> authorities
    ) {
        Authentication authentication =
                UsernamePasswordAuthenticationToken.authenticated(
                        principal,
                        null,
                        authorities
                );

        SecurityContext context =
                SecurityContextHolder.createEmptyContext();

        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);
    }
}
