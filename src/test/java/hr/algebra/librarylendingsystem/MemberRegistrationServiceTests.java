package hr.algebra.librarylendingsystem;

import hr.algebra.librarylendingsystem.domain.AppUser;
import hr.algebra.librarylendingsystem.domain.Role;
import hr.algebra.librarylendingsystem.repository.AppUserRepository;
import hr.algebra.librarylendingsystem.repository.RoleRepository;
import hr.algebra.librarylendingsystem.service.MemberRegistrationService;
import hr.algebra.librarylendingsystem.service.dto.MemberRegistrationCommand;
import hr.algebra.librarylendingsystem.service.exception.DuplicateEmailException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class MemberRegistrationServiceTests {

    private AppUserRepository appUserRepository;
    private RoleRepository roleRepository;
    private PasswordEncoder passwordEncoder;
    private MemberRegistrationService registrationService;

    @BeforeEach
    void setUp() {
        appUserRepository = mock(AppUserRepository.class);
        roleRepository = mock(RoleRepository.class);
        passwordEncoder = new BCryptPasswordEncoder();

        registrationService = new MemberRegistrationService(
                appUserRepository,
                roleRepository,
                passwordEncoder
        );

        when(roleRepository.findByName("MEMBER"))
                .thenReturn(Optional.of(new Role("MEMBER")));
    }

    @Test
    void shouldRegisterMemberWithEncodedPassword() {
        registrationService.register(validCommand());

        ArgumentCaptor<AppUser> captor =
                ArgumentCaptor.forClass(AppUser.class);

        verify(appUserRepository).saveAndFlush(captor.capture());

        AppUser savedUser = captor.getValue();

        assertEquals("newmember@library.test", savedUser.getEmail());
        assertEquals("New", savedUser.getFirstName());
        assertEquals("Member", savedUser.getLastName());
        assertTrue(savedUser.isEnabled());

        assertTrue(passwordEncoder.matches(
                "SecurePassword123!",
                savedUser.getPasswordHash()
        ));

        assertEquals(1, savedUser.getRoles().size());
        assertEquals(
                "MEMBER",
                savedUser.getRoles().iterator().next().getName()
        );
    }

    @Test
    void shouldNormalizeEmailBeforeCheckingAndSaving() {
        MemberRegistrationCommand command =
                new MemberRegistrationCommand(
                        "New",
                        "Member",
                        "  NEWMEMBER@LIBRARY.TEST  ",
                        "SecurePassword123!",
                        "SecurePassword123!"
                );

        registrationService.register(command);

        verify(appUserRepository)
                .existsByEmailIgnoreCase("newmember@library.test");

        ArgumentCaptor<AppUser> captor =
                ArgumentCaptor.forClass(AppUser.class);

        verify(appUserRepository).saveAndFlush(captor.capture());

        assertEquals(
                "newmember@library.test",
                captor.getValue().getEmail()
        );
    }

    @Test
    void shouldRejectDuplicateEmail() {
        when(appUserRepository.existsByEmailIgnoreCase(
                "newmember@library.test"
        )).thenReturn(true);

        assertThrows(
                DuplicateEmailException.class,
                () -> registrationService.register(validCommand())
        );

        verify(appUserRepository, never())
                .saveAndFlush(any(AppUser.class));
    }

    @Test
    void shouldRejectMismatchedPasswords() {
        MemberRegistrationCommand command =
                new MemberRegistrationCommand(
                        "New",
                        "Member",
                        "newmember@library.test",
                        "SecurePassword123!",
                        "DifferentPassword123!"
                );

        assertThrows(
                IllegalArgumentException.class,
                () -> registrationService.register(command)
        );

        verify(appUserRepository, never())
                .saveAndFlush(any(AppUser.class));
    }

    @Test
    void shouldRejectShortPassword() {
        MemberRegistrationCommand command =
                new MemberRegistrationCommand(
                        "New",
                        "Member",
                        "newmember@library.test",
                        "short",
                        "short"
                );

        assertThrows(
                IllegalArgumentException.class,
                () -> registrationService.register(command)
        );

        verify(appUserRepository, never())
                .saveAndFlush(any(AppUser.class));
    }

    @Test
    void shouldRejectPasswordExceedingBcryptLimit() {
        String longPassword = "a".repeat(73);

        MemberRegistrationCommand command =
                new MemberRegistrationCommand(
                        "New",
                        "Member",
                        "newmember@library.test",
                        longPassword,
                        longPassword
                );

        assertThrows(
                IllegalArgumentException.class,
                () -> registrationService.register(command)
        );

        verify(appUserRepository, never())
                .saveAndFlush(any(AppUser.class));
    }

    @Test
    void shouldRejectMissingMemberRole() {
        when(roleRepository.findByName("MEMBER"))
                .thenReturn(Optional.empty());

        assertThrows(
                IllegalStateException.class,
                () -> registrationService.register(validCommand())
        );

        verify(appUserRepository, never())
                .saveAndFlush(any(AppUser.class));
    }

    private MemberRegistrationCommand validCommand() {
        return new MemberRegistrationCommand(
                "New",
                "Member",
                "newmember@library.test",
                "SecurePassword123!",
                "SecurePassword123!"
        );
    }
}
