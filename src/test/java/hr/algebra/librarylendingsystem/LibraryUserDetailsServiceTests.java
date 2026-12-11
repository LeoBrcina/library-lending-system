package hr.algebra.librarylendingsystem;

import hr.algebra.librarylendingsystem.domain.AppUser;
import hr.algebra.librarylendingsystem.domain.Role;
import hr.algebra.librarylendingsystem.repository.AppUserRepository;
import hr.algebra.librarylendingsystem.security.LibraryUserDetailsService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class LibraryUserDetailsServiceTests {

    private AppUserRepository appUserRepository;
    private LibraryUserDetailsService userDetailsService;

    @BeforeEach
    void setUp() {
        appUserRepository = mock(AppUserRepository.class);
        userDetailsService = new LibraryUserDetailsService(
                appUserRepository
        );
    }

    @Test
    void shouldLoadMemberWithCorrectAuthority() {
        AppUser user = createUser();
        user.addRole(new Role("MEMBER"));

        when(appUserRepository.findWithRolesByEmailIgnoreCase(
                "member@example.com"
        )).thenReturn(Optional.of(user));

        UserDetails details = userDetailsService.loadUserByUsername(
                "member@example.com"
        );

        assertEquals("member@example.com", details.getUsername());
        assertEquals("stored-password-hash", details.getPassword());
        assertTrue(details.isEnabled());

        assertTrue(
                details.getAuthorities().stream()
                        .anyMatch(authority ->
                                "ROLE_MEMBER".equals(
                                        authority.getAuthority()
                                )
                        )
        );
    }

    @Test
    void shouldLoadMultipleRoles() {
        AppUser user = createUser();
        user.addRole(new Role("MEMBER"));
        user.addRole(new Role("LIBRARIAN"));

        when(appUserRepository.findWithRolesByEmailIgnoreCase(
                "member@example.com"
        )).thenReturn(Optional.of(user));

        UserDetails details = userDetailsService.loadUserByUsername(
                "member@example.com"
        );

        assertEquals(2, details.getAuthorities().size());

        assertTrue(
                details.getAuthorities().stream()
                        .anyMatch(authority ->
                                "ROLE_MEMBER".equals(
                                        authority.getAuthority()
                                )
                        )
        );

        assertTrue(
                details.getAuthorities().stream()
                        .anyMatch(authority ->
                                "ROLE_LIBRARIAN".equals(
                                        authority.getAuthority()
                                )
                        )
        );
    }

    @Test
    void shouldNormalizeEmailBeforeLookup() {
        AppUser user = createUser();
        user.addRole(new Role("MEMBER"));

        when(appUserRepository.findWithRolesByEmailIgnoreCase(
                "member@example.com"
        )).thenReturn(Optional.of(user));

        UserDetails details = userDetailsService.loadUserByUsername(
                "  MEMBER@EXAMPLE.COM  "
        );

        assertEquals("member@example.com", details.getUsername());

        verify(appUserRepository)
                .findWithRolesByEmailIgnoreCase(
                        "member@example.com"
                );
    }

    @Test
    void shouldPreserveDisabledAccountStatus() {
        AppUser user = createUser();
        user.addRole(new Role("MEMBER"));
        user.setEnabled(false);

        when(appUserRepository.findWithRolesByEmailIgnoreCase(
                "member@example.com"
        )).thenReturn(Optional.of(user));

        UserDetails details = userDetailsService.loadUserByUsername(
                "member@example.com"
        );

        assertFalse(details.isEnabled());
    }

    @Test
    void shouldRejectMissingUserAndUserWithoutRoles() {
        when(appUserRepository.findWithRolesByEmailIgnoreCase(
                "missing@example.com"
        )).thenReturn(Optional.empty());

        assertThrows(
                UsernameNotFoundException.class,
                () -> userDetailsService.loadUserByUsername(
                        "missing@example.com"
                )
        );

        assertThrows(
                UsernameNotFoundException.class,
                () -> userDetailsService.loadUserByUsername(null)
        );

        AppUser user = createUser();

        when(appUserRepository.findWithRolesByEmailIgnoreCase(
                "member@example.com"
        )).thenReturn(Optional.of(user));

        assertThrows(
                UsernameNotFoundException.class,
                () -> userDetailsService.loadUserByUsername(
                        "member@example.com"
                )
        );
    }

    private AppUser createUser() {
        return new AppUser(
                "member@example.com",
                "stored-password-hash",
                "Test",
                "Member"
        );
    }
}
