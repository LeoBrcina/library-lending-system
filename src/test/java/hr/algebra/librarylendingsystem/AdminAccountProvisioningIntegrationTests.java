
package hr.algebra.librarylendingsystem;

import hr.algebra.librarylendingsystem.domain.AppUser;
import hr.algebra.librarylendingsystem.domain.Role;
import hr.algebra.librarylendingsystem.repository.AppUserRepository;
import hr.algebra.librarylendingsystem.repository.RoleRepository;
import hr.algebra.librarylendingsystem.security.AdminAccountProvisioningService;
import hr.algebra.librarylendingsystem.support.PostgresTestcontainersConfiguration;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = {
        "spring.jpa.hibernate.ddl-auto=validate",
        "spring.flyway.enabled=true",
        "spring.flyway.locations=classpath:db/migration",
        "spring.datasource.password=library_test",
        "library.ai.provider=stub",
        "library.ai.gemini.api-key="
})
@Import(PostgresTestcontainersConfiguration.class)
@Transactional
class AdminAccountProvisioningIntegrationTests {

    private static final String EMAIL =
            "bootstrap-admin@integration.test";

    private static final String PASSWORD =
            "IntegrationAdminPassword123!";

    @Autowired
    private AdminAccountProvisioningService provisioningService;

    @Autowired
    private AppUserRepository appUserRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private EntityManager entityManager;

    @Test
    void shouldPersistAdministratorAndRetainItOnRepeatedProvisioning() {
        assertTrue(provisioningService.provision(
                EMAIL,
                PASSWORD,
                "Integration",
                "Administrator"
        ));

        entityManager.flush();
        entityManager.clear();

        AppUser persisted = findAdministrator();

        assertTrue(persisted.isEnabled());
        assertEquals("Integration", persisted.getFirstName());
        assertEquals("Administrator", persisted.getLastName());

        assertNotEquals(PASSWORD, persisted.getPasswordHash());

        assertTrue(passwordEncoder.matches(
                PASSWORD,
                persisted.getPasswordHash()
        ));

        assertEquals(1, persisted.getRoles().size());
        assertEquals(
                "ADMIN",
                persisted.getRoles().iterator().next().getName()
        );

        String originalHash = persisted.getPasswordHash();

        assertFalse(provisioningService.provision(
                EMAIL.toUpperCase(),
                "DifferentAdministratorPassword123!",
                "Changed",
                "Details"
        ));

        entityManager.flush();
        entityManager.clear();

        AppUser retained = findAdministrator();

        assertEquals(originalHash, retained.getPasswordHash());
        assertEquals("Integration", retained.getFirstName());
        assertEquals("Administrator", retained.getLastName());
    }

    @Test
    void shouldNotElevateExistingMember() {
        Role memberRole = roleRepository.findByName("MEMBER")
                .orElseThrow();

        AppUser member = new AppUser(
                EMAIL,
                passwordEncoder.encode(PASSWORD),
                "Existing",
                "Member"
        );

        member.addRole(memberRole);
        appUserRepository.saveAndFlush(member);

        assertThrows(
                IllegalStateException.class,
                () -> provisioningService.provision(
                        EMAIL,
                        PASSWORD,
                        "Administrator",
                        "Account"
                )
        );

        assertEquals(1, member.getRoles().size());
        assertEquals(
                "MEMBER",
                member.getRoles().iterator().next().getName()
        );
    }

    @Test
    void shouldNotReactivateDisabledAdministrator() {
        Role adminRole = roleRepository.findByName("ADMIN")
                .orElseThrow();

        AppUser administrator = new AppUser(
                EMAIL,
                passwordEncoder.encode(PASSWORD),
                "Disabled",
                "Administrator"
        );

        administrator.addRole(adminRole);
        administrator.setEnabled(false);

        appUserRepository.saveAndFlush(administrator);

        assertThrows(
                IllegalStateException.class,
                () -> provisioningService.provision(
                        EMAIL,
                        PASSWORD,
                        "Administrator",
                        "Account"
                )
        );

        assertFalse(administrator.isEnabled());
    }

    private AppUser findAdministrator() {
        return appUserRepository
                .findWithRolesByEmailIgnoreCase(EMAIL)
                .orElseThrow();
    }
}
