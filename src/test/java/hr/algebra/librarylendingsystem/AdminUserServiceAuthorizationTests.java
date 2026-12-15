package hr.algebra.librarylendingsystem;

import hr.algebra.librarylendingsystem.domain.AppUser;
import hr.algebra.librarylendingsystem.domain.Role;
import hr.algebra.librarylendingsystem.repository.AppUserRepository;
import hr.algebra.librarylendingsystem.repository.RoleRepository;
import hr.algebra.librarylendingsystem.service.AdminUserService;
import hr.algebra.librarylendingsystem.service.dto.UserAccountSummary;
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
class AdminUserServiceAuthorizationTests {

    @Autowired
    private AdminUserService adminUserService;

    @Autowired
    private AppUserRepository appUserRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void anonymousUserCannotListAccounts() {
        assertThrows(
                AuthenticationCredentialsNotFoundException.class,
                () -> adminUserService.findAllUsers()
        );
    }

    @Test
    @WithMockUser(roles = "MEMBER")
    void memberCannotListAccounts() {
        assertThrows(
                AccessDeniedException.class,
                () -> adminUserService.findAllUsers()
        );
    }

    @Test
    @WithMockUser(roles = "LIBRARIAN")
    void librarianCannotListAccounts() {
        assertThrows(
                AccessDeniedException.class,
                () -> adminUserService.findAllUsers()
        );
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void administratorCanListAccounts() {
        AppUser created = createUser(
                "admin-list-member",
                "Test",
                "Member",
                true,
                "MEMBER"
        );

        entityManager.flush();
        entityManager.clear();

        List<UserAccountSummary> accounts =
                adminUserService.findAllUsers();

        UserAccountSummary account = accounts.stream()
                .filter(item -> item.id().equals(created.getId()))
                .findFirst()
                .orElseThrow();

        assertEquals(created.getId(), account.id());
        assertEquals(created.getEmail(), account.email());
        assertEquals("Test", account.firstName());
        assertEquals("Member", account.lastName());
        assertTrue(account.enabled());
        assertEquals(List.of("MEMBER"), account.roles());

        assertFalse(
                account.toString().contains(
                        "test-only-password-hash"
                )
        );
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void administratorCanSeeDisabledAccountsAndMultipleRoles() {
        AppUser first = createUser(
                "admin-list-a",
                "Disabled",
                "Staff",
                false,
                "MEMBER",
                "LIBRARIAN"
        );

        AppUser second = createUser(
                "admin-list-z",
                "Active",
                "Administrator",
                true,
                "ADMIN"
        );

        entityManager.flush();
        entityManager.clear();

        List<UserAccountSummary> accounts =
                adminUserService.findAllUsers();

        UserAccountSummary disabled = accounts.stream()
                .filter(item -> item.id().equals(first.getId()))
                .findFirst()
                .orElseThrow();

        UserAccountSummary administrator = accounts.stream()
                .filter(item -> item.id().equals(second.getId()))
                .findFirst()
                .orElseThrow();

        assertFalse(disabled.enabled());

        assertEquals(
                List.of("LIBRARIAN", "MEMBER"),
                disabled.roles()
        );

        assertTrue(administrator.enabled());

        assertEquals(
                List.of("ADMIN"),
                administrator.roles()
        );

        assertEquals(
                1,
                accounts.stream()
                        .filter(item -> item.id().equals(first.getId()))
                        .count()
        );

        List<String> emails = accounts.stream()
                .map(UserAccountSummary::email)
                .toList();

        int firstIndex = emails.indexOf(first.getEmail());
        int secondIndex = emails.indexOf(second.getEmail());

        assertTrue(firstIndex >= 0);
        assertTrue(secondIndex >= 0);

        assertTrue(
                firstIndex < secondIndex,
                "Accounts should be ordered by email."
        );
    }

    private AppUser createUser(
            String emailPrefix,
            String firstName,
            String lastName,
            boolean enabled,
            String... roleNames
    ) {
        AppUser user = new AppUser(
                emailPrefix + "-" + UUID.randomUUID() + "@example.test",
                "test-only-password-hash",
                firstName,
                lastName
        );

        user.setEnabled(enabled);

        for (String roleName : roleNames) {
            Role role = roleRepository.findByName(roleName)
                    .orElseThrow();

            user.addRole(role);
        }

        return appUserRepository.saveAndFlush(user);
    }
}
