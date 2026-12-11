package hr.algebra.librarylendingsystem;

import hr.algebra.librarylendingsystem.domain.AppUser;
import hr.algebra.librarylendingsystem.domain.Role;
import hr.algebra.librarylendingsystem.repository.AppUserRepository;
import hr.algebra.librarylendingsystem.repository.RoleRepository;
import hr.algebra.librarylendingsystem.service.MemberRegistrationService;
import hr.algebra.librarylendingsystem.service.dto.MemberRegistrationCommand;
import hr.algebra.librarylendingsystem.service.exception.DuplicateEmailException;
import org.hibernate.exception.ConstraintViolationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class MemberRegistrationDatabaseConflictTests {

    private AppUserRepository appUserRepository;
    private RoleRepository roleRepository;
    private MemberRegistrationService registrationService;

    @BeforeEach
    void setUp() {
        appUserRepository = mock(AppUserRepository.class);
        roleRepository = mock(RoleRepository.class);

        registrationService = new MemberRegistrationService(
                appUserRepository,
                roleRepository,
                new BCryptPasswordEncoder()
        );

        when(roleRepository.findByName("MEMBER"))
                .thenReturn(Optional.of(new Role("MEMBER")));
    }

    @Test
    void shouldTranslateEmailUniqueConstraintViolation() {
        ConstraintViolationException databaseCause =
                mock(ConstraintViolationException.class);

        when(databaseCause.getConstraintName())
                .thenReturn("uq_appusers_email_lower");

        DataIntegrityViolationException databaseException =
                new DataIntegrityViolationException(
                        "Email uniqueness violation",
                        databaseCause
                );

        when(appUserRepository.saveAndFlush(any(AppUser.class)))
                .thenThrow(databaseException);

        assertThrows(
                DuplicateEmailException.class,
                () -> registrationService.register(validCommand())
        );
    }

    @Test
    void shouldNotTranslateUnrelatedDatabaseConstraintViolation() {
        ConstraintViolationException databaseCause =
                mock(ConstraintViolationException.class);

        when(databaseCause.getConstraintName())
                .thenReturn("some_other_constraint");

        DataIntegrityViolationException databaseException =
                new DataIntegrityViolationException(
                        "Unrelated constraint violation",
                        databaseCause
                );

        when(appUserRepository.saveAndFlush(any(AppUser.class)))
                .thenThrow(databaseException);

        DataIntegrityViolationException thrown =
                assertThrows(
                        DataIntegrityViolationException.class,
                        () -> registrationService.register(validCommand())
                );

        assertSame(databaseException, thrown);
    }

    private MemberRegistrationCommand validCommand() {
        return new MemberRegistrationCommand(
                "New",
                "Member",
                "newmember@example.com",
                "SecurePassword123!",
                "SecurePassword123!"
        );
    }
}
