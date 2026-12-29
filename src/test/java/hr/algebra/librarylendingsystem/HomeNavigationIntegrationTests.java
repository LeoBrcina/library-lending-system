package hr.algebra.librarylendingsystem;

import hr.algebra.librarylendingsystem.domain.AppUser;
import hr.algebra.librarylendingsystem.domain.Role;
import hr.algebra.librarylendingsystem.repository.AppUserRepository;
import hr.algebra.librarylendingsystem.repository.RoleRepository;
import hr.algebra.librarylendingsystem.security.LibraryUserPrincipal;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.net.URI;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class HomeNavigationIntegrationTests {

    private static final String PASSWORD =
            "HomeNavigationTestPassword123!";

    private static final String SAVED_REQUEST_ATTRIBUTE =
            "SPRING_SECURITY_SAVED_REQUEST";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AppUserRepository appUserRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private Long accountId;

    @AfterEach
    void cleanUp() {

        if (accountId != null) {
            appUserRepository.findById(accountId)
                    .ifPresent(appUserRepository::delete);
        }
    }

    @Test
    void anonymousRootRequestRedirectsToPublicCatalog()
            throws Exception {

        MockHttpSession session = new MockHttpSession();

        mockMvc.perform(
                        get("/")
                                .session(session)
                )
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/catalog"));

        assertNull(
                session.getAttribute(SAVED_REQUEST_ATTRIBUTE)
        );

        mockMvc.perform(
                        get("/catalog")
                                .session(session)
                )
                .andExpect(status().isOk());
    }

    @Test
    void rootRequestWithContinueParameterRedirectsToCatalog()
            throws Exception {

        MockHttpSession session = new MockHttpSession();

        mockMvc.perform(
                        get("/")
                                .param("continue", "")
                                .session(session)
                )
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/catalog"));

        assertNull(
                session.getAttribute(SAVED_REQUEST_ATTRIBUTE)
        );
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "MEMBER",
            "LIBRARIAN",
            "ADMIN"
    })
    void loginAfterVisitingRootRedirectsToCatalog(
            String roleName
    ) throws Exception {

        String email = createAccount(roleName);

        MockHttpSession session = new MockHttpSession();

        mockMvc.perform(
                        get("/")
                                .session(session)
                )
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/catalog"));

        mockMvc.perform(
                        get("/catalog")
                                .session(session)
                )
                .andExpect(status().isOk());

        mockMvc.perform(
                        get("/login")
                                .session(session)
                )
                .andExpect(status().isOk());

        assertNull(
                session.getAttribute(SAVED_REQUEST_ATTRIBUTE)
        );

        MvcResult result = login(session, email);

        assertEquals(
                "/catalog",
                result.getResponse().getRedirectedUrl()
        );

        MockHttpSession authenticatedSession =
                assertAuthenticated(result, email);

        mockMvc.perform(
                        get("/catalog")
                                .session(authenticatedSession)
                )
                .andExpect(status().isOk());

        mockMvc.perform(
                        get("/")
                                .param("continue", "")
                                .session(authenticatedSession)
                )
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/catalog"));
    }

    @Test
    void administratorDirectLoginRedirectsToCatalog()
            throws Exception {

        String email = createAccount("ADMIN");

        MvcResult result = login(
                new MockHttpSession(),
                email
        );

        assertEquals(
                "/catalog",
                result.getResponse().getRedirectedUrl()
        );

        assertAuthenticated(result, email);
    }

    @Test
    void administratorLoginPreservesProtectedPageRequest()
            throws Exception {

        String email = createAccount("ADMIN");

        MockHttpSession session = new MockHttpSession();

        mockMvc.perform(
                        get("/admin/users")
                                .session(session)
                )
                .andExpect(status().is3xxRedirection());

        assertNotNull(
                session.getAttribute(SAVED_REQUEST_ATTRIBUTE)
        );

        MvcResult result = login(session, email);

        String redirectUrl =
                result.getResponse().getRedirectedUrl();

        assertNotNull(redirectUrl);

        assertEquals(
                "/admin/users",
                URI.create(redirectUrl).getPath()
        );

        MockHttpSession authenticatedSession =
                assertAuthenticated(result, email);

        mockMvc.perform(
                        get("/admin/users")
                                .param("continue", "")
                                .session(authenticatedSession)
                )
                .andExpect(status().isOk());
    }

    private MvcResult login(
            MockHttpSession session,
            String email
    ) throws Exception {

        return mockMvc.perform(
                        post("/login")
                                .session(session)
                                .with(csrf())
                                .param("username", email)
                                .param("password", PASSWORD)
                )
                .andExpect(status().is3xxRedirection())
                .andReturn();
    }

    private MockHttpSession assertAuthenticated(
            MvcResult result,
            String expectedEmail
    ) {

        MockHttpSession session = assertInstanceOf(
                MockHttpSession.class,
                result.getRequest().getSession(false)
        );

        SecurityContext context = assertInstanceOf(
                SecurityContext.class,
                session.getAttribute(
                        HttpSessionSecurityContextRepository
                                .SPRING_SECURITY_CONTEXT_KEY
                )
        );

        assertNotNull(context.getAuthentication());

        assertTrue(
                context.getAuthentication().isAuthenticated()
        );

        assertInstanceOf(
                LibraryUserPrincipal.class,
                context.getAuthentication().getPrincipal()
        );

        assertEquals(
                expectedEmail,
                context.getAuthentication().getName()
        );

        return session;
    }

    private String createAccount(String roleName) {

        String email =
                "home-navigation-"
                        + UUID.randomUUID()
                        + "@example.test";

        Role role = roleRepository.findByName(roleName)
                .orElseThrow();

        AppUser account = new AppUser(
                email,
                passwordEncoder.encode(PASSWORD),
                "Home Navigation",
                "Test"
        );

        account.addRole(role);

        accountId = appUserRepository
                .saveAndFlush(account)
                .getId();

        return email;
    }
}