package hr.algebra.librarylendingsystem;

import hr.algebra.librarylendingsystem.domain.AppUser;
import hr.algebra.librarylendingsystem.domain.Role;
import hr.algebra.librarylendingsystem.repository.AppUserRepository;
import hr.algebra.librarylendingsystem.repository.RoleRepository;
import hr.algebra.librarylendingsystem.service.AdminUserService;
import hr.algebra.librarylendingsystem.service.exception.InvalidUserAccountOperationException;
import hr.algebra.librarylendingsystem.service.exception.UserAccountNotFoundException;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class AdminUserStatusServiceAuthorizationTests {

    @Autowired
    private AdminUserService adminUserService;

    @Autowired
    private AppUserRepository appUserRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void anonymousUserCannotChangeAccountStatus() {
        assertThrows(
                AuthenticationCredentialsNotFoundException.class,
                () -> adminUserService.setAccountEnabled(1L, false)
        );
    }

    @Test
    @WithMockUser(roles = "MEMBER")
    void memberCannotChangeAccountStatus() {
        assertThrows(
                AccessDeniedException.class,
                () -> adminUserService.setAccountEnabled(1L, false)
        );
    }

    @Test
    @WithMockUser(roles = "LIBRARIAN")
    void librarianCannotChangeAccountStatus() {
        assertThrows(
                AccessDeniedException.class,
                () -> adminUserService.setAccountEnabled(1L, false)
        );
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void administratorCanDisableMemberWithoutChangingAccountDetails() {
        AppUser member = createUser(
                uniqueEmail("disable-member"),
                true,
                "MEMBER"
        );

        Long userId = member.getId();

        entityManager.clear();

        adminUserService.setAccountEnabled(userId, false);

        entityManager.flush();
        entityManager.clear();

        AppUser updated = appUserRepository.findById(userId)
                .orElseThrow();

        assertFalse(updated.isEnabled());
        assertEquals(member.getEmail(), updated.getEmail());
        assertEquals("Test", updated.getFirstName());
        assertEquals("Account", updated.getLastName());
        assertEquals(
                "test-only-password-hash",
                updated.getPasswordHash()
        );
        assertNotNull(updated.getCreatedAt());

        assertEquals(
                List.of("MEMBER"),
                updated.getRoles()
                        .stream()
                        .map(Role::getName)
                        .sorted()
                        .toList()
        );
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void administratorCanEnableDisabledLibrarian() {
        AppUser librarian = createUser(
                uniqueEmail("enable-librarian"),
                false,
                "LIBRARIAN"
        );

        Long userId = librarian.getId();

        entityManager.clear();

        adminUserService.setAccountEnabled(userId, true);

        entityManager.flush();
        entityManager.clear();

        AppUser updated = appUserRepository.findById(userId)
                .orElseThrow();

        assertTrue(updated.isEnabled());

        assertEquals(
                List.of("LIBRARIAN"),
                updated.getRoles()
                        .stream()
                        .map(Role::getName)
                        .toList()
        );
    }

    @Test
    @WithMockUser(
            username = "self-admin@example.test",
            roles = "ADMIN"
    )
    void administratorCannotDisableOwnAccount() {
        AppUser administrator = createUser(
                "self-admin@example.test",
                true,
                "ADMIN"
        );

        InvalidUserAccountOperationException exception =
                assertThrows(
                        InvalidUserAccountOperationException.class,
                        () -> adminUserService.setAccountEnabled(
                                administrator.getId(),
                                false
                        )
                );

        assertEquals(
                "You cannot disable your own account.",
                exception.getMessage()
        );
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void administratorCannotDisableAnotherAdministrator() {
        AppUser otherAdministrator = createUser(
                uniqueEmail("other-admin"),
                true,
                "ADMIN"
        );

        InvalidUserAccountOperationException exception =
                assertThrows(
                        InvalidUserAccountOperationException.class,
                        () -> adminUserService.setAccountEnabled(
                                otherAdministrator.getId(),
                                false
                        )
                );

        assertEquals(
                "Administrator accounts cannot be enabled or disabled.",
                exception.getMessage()
        );
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void missingAccountIsRejected() {
        assertThrows(
                UserAccountNotFoundException.class,
                () -> adminUserService.setAccountEnabled(-1L, false)
        );
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void repeatingExistingStatusIsAllowed() {
        AppUser member = createUser(
                uniqueEmail("unchanged-member"),
                true,
                "MEMBER"
        );

        Long userId = member.getId();

        entityManager.clear();

        assertDoesNotThrow(
                () -> adminUserService.setAccountEnabled(userId, true)
        );

        entityManager.clear();

        AppUser unchanged = appUserRepository.findById(userId)
                .orElseThrow();

        assertTrue(unchanged.isEnabled());
    }

    private AppUser createUser(
            String email,
            boolean enabled,
            String... roleNames
    ) {
        AppUser user = new AppUser(
                email,
                "test-only-password-hash",
                "Test",
                "Account"
        );

        user.setEnabled(enabled);

        for (String roleName : roleNames) {
            Role role = roleRepository.findByName(roleName)
                    .orElseThrow();

            user.addRole(role);
        }

        return appUserRepository.saveAndFlush(user);
    }

    private String uniqueEmail(String prefix) {
        return prefix + "-" + UUID.randomUUID()
                + "@example.test";
    }
}
