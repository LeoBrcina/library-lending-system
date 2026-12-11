package hr.algebra.librarylendingsystem;

import hr.algebra.librarylendingsystem.domain.AppUser;
import hr.algebra.librarylendingsystem.domain.Role;
import hr.algebra.librarylendingsystem.repository.AppUserRepository;
import hr.algebra.librarylendingsystem.security.AuthenticationProviderConfig;
import hr.algebra.librarylendingsystem.security.LibraryUserDetailsService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AuthenticationProviderTests {

    private AppUserRepository appUserRepository;
    private PasswordEncoder passwordEncoder;
    private DaoAuthenticationProvider authenticationProvider;

    @BeforeEach
    void setUp() {
        appUserRepository = mock(AppUserRepository.class);
        passwordEncoder = new BCryptPasswordEncoder();

        LibraryUserDetailsService userDetailsService =
                new LibraryUserDetailsService(appUserRepository);

        authenticationProvider = new AuthenticationProviderConfig()
                .authenticationProvider(userDetailsService, passwordEncoder);
    }

    @Test
    void shouldAuthenticateWithCorrectPassword() {
        AppUser user = createUser(true);
        user.addRole(new Role("MEMBER"));

        mockUser(user);

        Authentication result = authenticationProvider.authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated(
                        "member@example.com",
                        "CorrectPassword123!"
                )
        );

        assertNotNull(result);
        assertTrue(result.isAuthenticated());
        assertEquals("member@example.com", result.getName());

        assertTrue(result.getAuthorities().stream()
                .anyMatch(authority ->
                        "ROLE_MEMBER".equals(authority.getAuthority())
                ));
    }

    @Test
    void shouldRejectIncorrectPassword() {
        AppUser user = createUser(true);
        user.addRole(new Role("MEMBER"));

        mockUser(user);

        assertThrows(
                BadCredentialsException.class,
                () -> authenticationProvider.authenticate(
                        UsernamePasswordAuthenticationToken.unauthenticated(
                                "member@example.com",
                                "WrongPassword123!"
                        )
                )
        );
    }

    @Test
    void shouldRejectDisabledAccount() {
        AppUser user = createUser(false);
        user.addRole(new Role("MEMBER"));

        mockUser(user);

        assertThrows(
                DisabledException.class,
                () -> authenticationProvider.authenticate(
                        UsernamePasswordAuthenticationToken.unauthenticated(
                                "member@example.com",
                                "CorrectPassword123!"
                        )
                )
        );
    }

    @Test
    void shouldAuthenticateUserWithMultipleRoles() {
        AppUser user = createUser(true);
        user.addRole(new Role("MEMBER"));
        user.addRole(new Role("LIBRARIAN"));

        mockUser(user);

        Authentication result = authenticationProvider.authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated(
                        "member@example.com",
                        "CorrectPassword123!"
                )
        );

        assertTrue(result.isAuthenticated());
        assertTrue(
                result.getAuthorities().stream()
                        .anyMatch(authority ->
                                "ROLE_MEMBER".equals(authority.getAuthority())
                        )
        );

        assertTrue(
                result.getAuthorities().stream()
                        .anyMatch(authority ->
                                "ROLE_LIBRARIAN".equals(authority.getAuthority())
                        )
        );
    }

    private AppUser createUser(boolean enabled) {
        AppUser user = new AppUser(
                "member@example.com",
                passwordEncoder.encode("CorrectPassword123!"),
                "Test",
                "Member"
        );

        user.setEnabled(enabled);

        return user;
    }

    private void mockUser(AppUser user) {
        when(appUserRepository.findWithRolesByEmailIgnoreCase(
                "member@example.com"
        )).thenReturn(Optional.of(user));
    }
}
