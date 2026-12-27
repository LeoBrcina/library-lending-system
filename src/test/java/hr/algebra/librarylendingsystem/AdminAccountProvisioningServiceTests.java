
package hr.algebra.librarylendingsystem;

import hr.algebra.librarylendingsystem.domain.AppUser;
import hr.algebra.librarylendingsystem.domain.Role;
import hr.algebra.librarylendingsystem.repository.AppUserRepository;
import hr.algebra.librarylendingsystem.repository.RoleRepository;
import hr.algebra.librarylendingsystem.security.AdminAccountProvisioningService;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class AdminAccountProvisioningServiceTests {

    private static final String EMAIL = "admin@example.com";
    private static final String PASSWORD = "AdministratorPassword123!";

    private AppUserRepository appUserRepository;
    private RoleRepository roleRepository;
    private PasswordEncoder passwordEncoder;
    private ValidatorFactory validatorFactory;
    private AdminAccountProvisioningService service;

    @BeforeEach
    void setUp() {
        appUserRepository = mock(AppUserRepository.class);
        roleRepository = mock(RoleRepository.class);
        passwordEncoder = new BCryptPasswordEncoder();

        validatorFactory = Validation.buildDefaultValidatorFactory();
        Validator validator = validatorFactory.getValidator();

        service = new AdminAccountProvisioningService(
                appUserRepository,
                roleRepository,
                passwordEncoder,
                validator
        );

        when(roleRepository.findByName("ADMIN"))
                .thenReturn(Optional.of(new Role("ADMIN")));

        when(appUserRepository.saveAndFlush(any(AppUser.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
    }

    @AfterEach
    void tearDown() {
        validatorFactory.close();
    }

    @Test
    void shouldCreateAdministratorWithNormalizedDetailsAndEncodedPassword() {
        boolean created = service.provision(
                " Admin@Example.com ",
                PASSWORD,
                " Admin ",
                " User "
        );

        assertTrue(created);

        ArgumentCaptor<AppUser> captor =
                ArgumentCaptor.forClass(AppUser.class);

        verify(appUserRepository).saveAndFlush(captor.capture());

        AppUser administrator = captor.getValue();

        assertEquals(EMAIL, administrator.getEmail());
        assertEquals("Admin", administrator.getFirstName());
        assertEquals("User", administrator.getLastName());
        assertTrue(administrator.isEnabled());

        assertNotEquals(PASSWORD, administrator.getPasswordHash());
        assertTrue(passwordEncoder.matches(
                PASSWORD,
                administrator.getPasswordHash()
        ));

        assertEquals(1, administrator.getRoles().size());
        assertEquals(
                "ADMIN",
                administrator.getRoles().iterator().next().getName()
        );
    }

    @Test
    void shouldRetainExistingEnabledAdministratorWithoutChangingCredentials() {
        AppUser existing = new AppUser(
                EMAIL,
                "existing-password-hash",
                "Existing",
                "Administrator"
        );

        existing.addRole(new Role("ADMIN"));

        when(appUserRepository.findWithRolesByEmailIgnoreCase(EMAIL))
                .thenReturn(Optional.of(existing));

        boolean created = service.provision(
                EMAIL,
                PASSWORD,
                "New",
                "Administrator"
        );

        assertFalse(created);

        assertEquals("existing-password-hash", existing.getPasswordHash());
        assertEquals("Existing", existing.getFirstName());

        verify(appUserRepository, never())
                .saveAndFlush(any(AppUser.class));
    }

    @Test
    void shouldRejectExistingMemberInsteadOfElevatingPrivileges() {
        AppUser existing = new AppUser(
                EMAIL,
                "existing-password-hash",
                "Existing",
                "Member"
        );

        existing.addRole(new Role("MEMBER"));

        when(appUserRepository.findWithRolesByEmailIgnoreCase(EMAIL))
                .thenReturn(Optional.of(existing));

        assertThrows(
                IllegalStateException.class,
                () -> service.provision(
                        EMAIL,
                        PASSWORD,
                        "Admin",
                        "User"
                )
        );

        assertEquals(
                "MEMBER",
                existing.getRoles().iterator().next().getName()
        );

        verify(appUserRepository, never())
                .saveAndFlush(any(AppUser.class));
    }

    @Test
    void shouldRejectExistingLibrarianInsteadOfElevatingPrivileges() {
        AppUser existing = new AppUser(
                EMAIL,
                "existing-password-hash",
                "Existing",
                "Librarian"
        );

        existing.addRole(new Role("LIBRARIAN"));

        when(appUserRepository.findWithRolesByEmailIgnoreCase(EMAIL))
                .thenReturn(Optional.of(existing));

        assertThrows(
                IllegalStateException.class,
                () -> service.provision(
                        EMAIL,
                        PASSWORD,
                        "Admin",
                        "User"
                )
        );

        verify(appUserRepository, never())
                .saveAndFlush(any(AppUser.class));
    }

    @Test
    void shouldRejectDisabledExistingAdministrator() {
        AppUser existing = new AppUser(
                EMAIL,
                "existing-password-hash",
                "Existing",
                "Administrator"
        );

        existing.addRole(new Role("ADMIN"));
        existing.setEnabled(false);

        when(appUserRepository.findWithRolesByEmailIgnoreCase(EMAIL))
                .thenReturn(Optional.of(existing));

        assertThrows(
                IllegalStateException.class,
                () -> service.provision(
                        EMAIL,
                        PASSWORD,
                        "Admin",
                        "User"
                )
        );

        assertFalse(existing.isEnabled());

        verify(appUserRepository, never())
                .saveAndFlush(any(AppUser.class));
    }

    @Test
    void shouldRejectInvalidEmailAndNames() {
        assertThrows(
                IllegalArgumentException.class,
                () -> service.provision(
                        "invalid-email",
                        PASSWORD,
                        "Admin",
                        "User"
                )
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> service.provision(
                        EMAIL,
                        PASSWORD,
                        " ",
                        "User"
                )
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> service.provision(
                        EMAIL,
                        PASSWORD,
                        "A".repeat(101),
                        "User"
                )
        );

        verifyNoInteractions(appUserRepository, roleRepository);
    }

    @Test
    void shouldRejectMissingShortAndOversizedPasswords() {
        assertThrows(
                IllegalArgumentException.class,
                () -> service.provision(
                        EMAIL,
                        null,
                        "Admin",
                        "User"
                )
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> service.provision(
                        EMAIL,
                        "short",
                        "Admin",
                        "User"
                )
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> service.provision(
                        EMAIL,
                        "é".repeat(37),
                        "Admin",
                        "User"
                )
        );

        verifyNoInteractions(appUserRepository, roleRepository);
    }

    @Test
    void shouldRejectProvisioningWhenAdminRoleDoesNotExist() {
        when(roleRepository.findByName("ADMIN"))
                .thenReturn(Optional.empty());

        assertThrows(
                IllegalStateException.class,
                () -> service.provision(
                        EMAIL,
                        PASSWORD,
                        "Admin",
                        "User"
                )
        );

        verify(appUserRepository, never())
                .saveAndFlush(any(AppUser.class));
    }
}
