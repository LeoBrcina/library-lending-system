package hr.algebra.librarylendingsystem;

import hr.algebra.librarylendingsystem.domain.AppUser;
import hr.algebra.librarylendingsystem.domain.Role;
import hr.algebra.librarylendingsystem.repository.AppUserRepository;
import hr.algebra.librarylendingsystem.repository.RoleRepository;
import hr.algebra.librarylendingsystem.security.DevelopmentAccountProvisioningService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class DevelopmentAccountProvisioningServiceTests {

    private AppUserRepository appUserRepository;
    private RoleRepository roleRepository;
    private PasswordEncoder passwordEncoder;
    private DevelopmentAccountProvisioningService provisioningService;

    @BeforeEach
    void setUp() {
        appUserRepository = mock(AppUserRepository.class);
        roleRepository = mock(RoleRepository.class);
        passwordEncoder = new BCryptPasswordEncoder();

        provisioningService = new DevelopmentAccountProvisioningService(
                appUserRepository,
                roleRepository,
                passwordEncoder
        );

        when(roleRepository.findByName("MEMBER"))
                .thenReturn(Optional.of(new Role("MEMBER")));
        when(roleRepository.findByName("LIBRARIAN"))
                .thenReturn(Optional.of(new Role("LIBRARIAN")));
        when(roleRepository.findByName("ADMIN"))
                .thenReturn(Optional.of(new Role("ADMIN")));
    }

    @Test
    void shouldCreateThreeAccountsWithCorrectRolesAndHashedPasswords() {
        provisioningService.provisionAccounts(
                "MemberPassword123!",
                "LibrarianPassword123!",
                "AdministratorPassword123!"
        );

        ArgumentCaptor<AppUser> captor =
                ArgumentCaptor.forClass(AppUser.class);

        verify(appUserRepository, times(3))
                .save(captor.capture());

        List<AppUser> users = captor.getAllValues();

        assertAccount(
                users.get(0),
                "member@library.test",
                "MEMBER",
                "MemberPassword123!"
        );

        assertAccount(
                users.get(1),
                "librarian@library.test",
                "LIBRARIAN",
                "LibrarianPassword123!"
        );

        assertAccount(
                users.get(2),
                "admin@library.test",
                "ADMIN",
                "AdministratorPassword123!"
        );
    }

    @Test
    void shouldSkipExistingAccounts() {
        when(appUserRepository.existsByEmailIgnoreCase(
                "member@library.test"
        )).thenReturn(true);

        when(appUserRepository.existsByEmailIgnoreCase(
                "librarian@library.test"
        )).thenReturn(true);

        when(appUserRepository.existsByEmailIgnoreCase(
                "admin@library.test"
        )).thenReturn(true);

        provisioningService.provisionAccounts(
                "MemberPassword123!",
                "LibrarianPassword123!",
                "AdministratorPassword123!"
        );

        verify(appUserRepository, never()).save(any(AppUser.class));
    }

    @Test
    void shouldRejectMissingOrShortPasswordsBeforeCreatingAccounts() {
        assertThrows(
                IllegalStateException.class,
                () -> provisioningService.provisionAccounts(
                        "",
                        "LibrarianPassword123!",
                        "AdministratorPassword123!"
                )
        );

        assertThrows(
                IllegalStateException.class,
                () -> provisioningService.provisionAccounts(
                        "MemberPassword123!",
                        "short",
                        "AdministratorPassword123!"
                )
        );

        assertThrows(
                IllegalStateException.class,
                () -> provisioningService.provisionAccounts(
                        "MemberPassword123!",
                        "LibrarianPassword123!",
                        null
                )
        );

        verify(appUserRepository, never()).save(any(AppUser.class));
    }

    @Test
    void shouldRejectMissingRoleBeforeCreatingAccounts() {
        when(roleRepository.findByName("LIBRARIAN"))
                .thenReturn(Optional.empty());

        assertThrows(
                IllegalStateException.class,
                () -> provisioningService.provisionAccounts(
                        "MemberPassword123!",
                        "LibrarianPassword123!",
                        "AdministratorPassword123!"
                )
        );

        verify(appUserRepository, never()).save(any(AppUser.class));
    }

    private void assertAccount(
            AppUser user,
            String expectedEmail,
            String expectedRole,
            String rawPassword
    ) {
        assertEquals(expectedEmail, user.getEmail());
        assertTrue(user.isEnabled());

        assertNotEquals(rawPassword, user.getPasswordHash());
        assertTrue(
                passwordEncoder.matches(
                        rawPassword,
                        user.getPasswordHash()
                )
        );

        assertEquals(1, user.getRoles().size());
        assertEquals(
                expectedRole,
                user.getRoles().iterator().next().getName()
        );
    }
}
