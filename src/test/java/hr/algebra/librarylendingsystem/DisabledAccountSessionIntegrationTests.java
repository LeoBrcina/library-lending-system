package hr.algebra.librarylendingsystem;

import hr.algebra.librarylendingsystem.domain.AppUser;
import hr.algebra.librarylendingsystem.domain.Role;
import hr.algebra.librarylendingsystem.repository.AppUserRepository;
import hr.algebra.librarylendingsystem.repository.RoleRepository;
import hr.algebra.librarylendingsystem.security.LibraryUserPrincipal;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class DisabledAccountSessionIntegrationTests {

    private static final String PASSWORD =
            "SessionTestPassword123!";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AppUserRepository appUserRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private String administratorEmail;
    private String librarianEmail;

    private Long administratorId;
    private Long librarianId;

    @BeforeEach
    void setUp() {
        String suffix = UUID.randomUUID().toString();

        administratorEmail =
                "session-admin-" + suffix + "@example.test";

        librarianEmail =
                "session-librarian-" + suffix + "@example.test";

        administratorId = createAccount(
                administratorEmail,
                "ADMIN"
        );

        librarianId = createAccount(
                librarianEmail,
                "LIBRARIAN"
        );
    }

    @AfterEach
    void cleanUp() {
        deleteAccountIfPresent(librarianId);
        deleteAccountIfPresent(administratorId);
    }

    @Test
    void disabledLibrarianCannotReuseExistingSessionForProtectedPage()
            throws Exception {

        // Establish two real authenticated HTTP sessions.

        MockHttpSession librarianSession = login(librarianEmail);
        MockHttpSession administratorSession =
                login(administratorEmail);

        // Verify that the librarian session initially works.

        mockMvc.perform(
                        get("/catalog/new")
                                .session(librarianSession)
                )
                .andExpect(status().isOk());

        assertFalse(librarianSession.isInvalid());

        // The administrator disables the librarian account
        // through the actual secured MVC endpoint.

        disableLibrarian(administratorSession);

        AppUser disabled = appUserRepository
                .findById(librarianId)
                .orElseThrow();

        assertFalse(disabled.isEnabled());

        // Reusing the existing authenticated session must fail.

        mockMvc.perform(
                        get("/catalog/new")
                                .session(librarianSession)
                )
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?error"));

        // The original session must be invalidated.

        assertTrue(librarianSession.isInvalid());
    }

    @Test
    void disabledSessionIsRejectedEvenOnPublicCatalog()
            throws Exception {

        MockHttpSession librarianSession = login(librarianEmail);
        MockHttpSession administratorSession =
                login(administratorEmail);

        // A public catalog request works before deactivation.

        mockMvc.perform(
                        get("/catalog")
                                .session(librarianSession)
                )
                .andExpect(status().isOk());

        disableLibrarian(administratorSession);

        // Even a public route must terminate a disabled user's
        // existing authenticated session.

        mockMvc.perform(
                        get("/catalog")
                                .session(librarianSession)
                )
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?error"));

        assertTrue(librarianSession.isInvalid());
    }

    @Test
    void disabledAccountCannotSignInUntilAdministratorReenablesIt()
            throws Exception {

        MockHttpSession administratorSession =
                login(administratorEmail);

        disableLibrarian(administratorSession);

        // A brand-new login with correct credentials is rejected
        // while the account is disabled.

        mockMvc.perform(
                        formLogin()
                                .user(librarianEmail)
                                .password(PASSWORD)
                )
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?error"));

        // An administrator restores the account.

        mockMvc.perform(
                        post(
                                "/admin/users/{userId}/enable",
                                librarianId
                        )
                                .session(administratorSession)
                                .with(csrf())
                )
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/users"));

        AppUser enabled = appUserRepository
                .findById(librarianId)
                .orElseThrow();

        assertTrue(enabled.isEnabled());

        // Authentication and protected access work again.

        MockHttpSession restoredSession = login(librarianEmail);

        mockMvc.perform(
                        get("/catalog/new")
                                .session(restoredSession)
                )
                .andExpect(status().isOk());

        assertFalse(restoredSession.isInvalid());
    }

    private MockHttpSession login(String email)
            throws Exception {

        MvcResult result = mockMvc.perform(
                        formLogin()
                                .user(email)
                                .password(PASSWORD)
                )
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/catalog"))
                .andReturn();

        MockHttpSession session = assertInstanceOf(
                MockHttpSession.class,
                result.getRequest().getSession(false)
        );

        // Verify that this is a real database-authenticated
        // library principal, not a synthetic test user.

        SecurityContext context = assertInstanceOf(
                SecurityContext.class,
                session.getAttribute(
                        HttpSessionSecurityContextRepository
                                .SPRING_SECURITY_CONTEXT_KEY
                )
        );

        Authentication authentication = context.getAuthentication();

        assertNotNull(authentication);
        assertTrue(authentication.isAuthenticated());

        assertInstanceOf(
                LibraryUserPrincipal.class,
                authentication.getPrincipal()
        );

        assertEquals(email, authentication.getName());

        return session;
    }

    private void disableLibrarian(
            MockHttpSession administratorSession
    ) throws Exception {

        mockMvc.perform(
                        post(
                                "/admin/users/{userId}/disable",
                                librarianId
                        )
                                .session(administratorSession)
                                .with(csrf())
                )
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/users"));
    }

    private Long createAccount(
            String email,
            String roleName
    ) {
        Role role = roleRepository.findByName(roleName)
                .orElseThrow();

        AppUser account = new AppUser(
                email,
                passwordEncoder.encode(PASSWORD),
                "Session",
                "Test"
        );

        account.addRole(role);

        return appUserRepository.saveAndFlush(account).getId();
    }

    private void deleteAccountIfPresent(Long userId) {
        if (userId == null) {
            return;
        }

        appUserRepository.findById(userId)
                .ifPresent(appUserRepository::delete);
    }
}
