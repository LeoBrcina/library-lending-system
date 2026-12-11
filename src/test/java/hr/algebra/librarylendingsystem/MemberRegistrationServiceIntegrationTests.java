package hr.algebra.librarylendingsystem;

import hr.algebra.librarylendingsystem.domain.AppUser;
import hr.algebra.librarylendingsystem.repository.AppUserRepository;
import hr.algebra.librarylendingsystem.security.LibraryUserDetailsService;
import hr.algebra.librarylendingsystem.service.MemberRegistrationService;
import hr.algebra.librarylendingsystem.service.dto.MemberRegistrationCommand;
import hr.algebra.librarylendingsystem.service.exception.DuplicateEmailException;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class MemberRegistrationServiceIntegrationTests {

    private static final String PASSWORD = "SecurePassword123!";

    @Autowired
    private MemberRegistrationService registrationService;

    @Autowired
    private AppUserRepository appUserRepository;

    @Autowired
    private LibraryUserDetailsService userDetailsService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private EntityManager entityManager;

    @Test
    void shouldPersistRegisteredMemberWithCorrectRole() {
        String email = uniqueEmail();

        registrationService.register(command(email, PASSWORD, PASSWORD));

        entityManager.flush();
        entityManager.clear();

        AppUser savedUser = appUserRepository
                .findWithRolesByEmailIgnoreCase(email)
                .orElseThrow();

        assertNotNull(savedUser.getId());
        assertEquals("New", savedUser.getFirstName());
        assertEquals("Member", savedUser.getLastName());
        assertTrue(savedUser.isEnabled());
        assertNotNull(savedUser.getCreatedAt());

        assertEquals(1, savedUser.getRoles().size());
        assertEquals(
                "MEMBER",
                savedUser.getRoles().iterator().next().getName()
        );
    }

    @Test
    void shouldAuthenticateRegisteredMemberWithBcryptPassword() {
        String email = uniqueEmail();

        registrationService.register(command(email, PASSWORD, PASSWORD));

        entityManager.flush();
        entityManager.clear();

        AppUser savedUser = appUserRepository
                .findWithRolesByEmailIgnoreCase(email)
                .orElseThrow();

        assertNotEquals(PASSWORD, savedUser.getPasswordHash());
        assertTrue(savedUser.getPasswordHash().startsWith("$2"));
        assertTrue(passwordEncoder.matches(
                PASSWORD,
                savedUser.getPasswordHash()
        ));

        UserDetails userDetails =
                userDetailsService.loadUserByUsername(email);

        assertEquals(email, userDetails.getUsername());
        assertTrue(userDetails.isEnabled());

        assertTrue(userDetails.getAuthorities().stream()
                .anyMatch(authority ->
                        "ROLE_MEMBER".equals(authority.getAuthority())
                ));

        assertFalse(userDetails.getAuthorities().stream()
                .anyMatch(authority ->
                        "ROLE_LIBRARIAN".equals(authority.getAuthority())
                                || "ROLE_ADMIN".equals(authority.getAuthority())
                ));
    }

    @Test
    void shouldNormalizeEmailAndRejectCaseInsensitiveDuplicate() {
        String email = uniqueEmail();

        registrationService.register(command(
                "  " + email.toUpperCase() + "  ",
                PASSWORD,
                PASSWORD
        ));

        entityManager.flush();
        entityManager.clear();

        AppUser originalUser = appUserRepository
                .findWithRolesByEmailIgnoreCase(email)
                .orElseThrow();

        assertEquals(email, originalUser.getEmail());

        assertThrows(
                DuplicateEmailException.class,
                () -> registrationService.register(
                        command(
                                email.toUpperCase(),
                                "AnotherPassword123!",
                                "AnotherPassword123!"
                        )
                )
        );

        assertEquals(
                1L,
                appUserRepository.findAll().stream()
                        .filter(user ->
                                email.equalsIgnoreCase(user.getEmail())
                        )
                        .count()
        );
    }

    @Test
    void shouldNotPersistMemberWhenPasswordsDoNotMatch() {
        String email = uniqueEmail();

        assertThrows(
                IllegalArgumentException.class,
                () -> registrationService.register(
                        command(
                                email,
                                PASSWORD,
                                "DifferentPassword123!"
                        )
                )
        );

        assertFalse(
                appUserRepository.existsByEmailIgnoreCase(email)
        );
    }

    private MemberRegistrationCommand command(
            String email,
            String password,
            String confirmPassword
    ) {
        return new MemberRegistrationCommand(
                "New",
                "Member",
                email,
                password,
                confirmPassword
        );
    }

    private String uniqueEmail() {
        return "registered-" + UUID.randomUUID() + "@example.com";
    }
}
