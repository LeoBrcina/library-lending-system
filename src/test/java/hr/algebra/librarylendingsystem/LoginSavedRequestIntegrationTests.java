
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
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class LoginSavedRequestIntegrationTests {

    private static final String PASSWORD =
            "SavedRequestTestPassword123!";

    private static final String DEVTOOLS_PATH =
            "/.well-known/appspecific/com.chrome.devtools.json";

    private static final String STAFF_PATH =
            "/staff/acquisitions";

    private static final String MEMBER_PATH =
            "/member/purchase-suggestions";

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

    private String librarianEmail;
    private String memberEmail;

    private Long librarianId;
    private Long memberId;

    @BeforeEach
    void setUp() {

        String suffix = UUID.randomUUID().toString();

        librarianEmail =
                "saved-request-librarian-" + suffix + "@example.test";

        memberEmail =
                "saved-request-member-" + suffix + "@example.test";

        librarianId = createAccount(
                librarianEmail,
                "LIBRARIAN"
        );

        memberId = createAccount(
                memberEmail,
                "MEMBER"
        );
    }

    @AfterEach
    void cleanUp() {

        deleteAccountIfPresent(memberId);
        deleteAccountIfPresent(librarianId);
    }

    @Test
    void ordinaryLibrarianLoginRedirectsToCatalog()
            throws Exception {

        MvcResult result = login(
                new MockHttpSession(),
                librarianEmail
        );

        assertEquals(
                "/catalog",
                result.getResponse().getRedirectedUrl()
        );

        assertAuthenticated(result, librarianEmail);
    }

    @Test
    void ordinaryMemberLoginRedirectsToCatalog()
            throws Exception {

        MvcResult result = login(
                new MockHttpSession(),
                memberEmail
        );

        assertEquals(
                "/catalog",
                result.getResponse().getRedirectedUrl()
        );

        assertAuthenticated(result, memberEmail);
    }

    @Test
    void librarianLoginPreservesLegitimateSavedRequest()
            throws Exception {

        MockHttpSession session = new MockHttpSession();

        mockMvc.perform(
                        get(STAFF_PATH)
                                .session(session)
                )
                .andExpect(status().is3xxRedirection());

        assertNotNull(
                session.getAttribute(SAVED_REQUEST_ATTRIBUTE)
        );

        MvcResult result = login(session, librarianEmail);

        assertRedirectPath(result, STAFF_PATH);
        assertAuthenticated(result, librarianEmail);
    }

    @Test
    void memberLoginPreservesLegitimateSavedRequest()
            throws Exception {

        MockHttpSession session = new MockHttpSession();

        mockMvc.perform(
                        get(MEMBER_PATH)
                                .session(session)
                )
                .andExpect(status().is3xxRedirection());

        assertNotNull(
                session.getAttribute(SAVED_REQUEST_ATTRIBUTE)
        );

        MvcResult result = login(session, memberEmail);

        assertRedirectPath(result, MEMBER_PATH);
        assertAuthenticated(result, memberEmail);
    }

    @Test
    void anonymousDevToolsRequestIsNotRedirectedToLogin()
            throws Exception {

        MockHttpSession session = new MockHttpSession();

        mockMvc.perform(
                        get(DEVTOOLS_PATH)
                                .session(session)
                )
                .andExpect(status().isNotFound());

        assertNull(
                session.getAttribute(SAVED_REQUEST_ATTRIBUTE)
        );
    }

    @Test
    void devToolsRequestDoesNotBecomeLibrarianLoginDestination()
            throws Exception {

        MockHttpSession session = new MockHttpSession();

        mockMvc.perform(
                get(DEVTOOLS_PATH)
                        .session(session)
        );

        MvcResult result = login(session, librarianEmail);

        assertEquals(
                "/catalog",
                result.getResponse().getRedirectedUrl()
        );

        assertAuthenticated(result, librarianEmail);
    }

    @Test
    void devToolsRequestDoesNotBecomeMemberLoginDestination()
            throws Exception {

        MockHttpSession session = new MockHttpSession();

        mockMvc.perform(
                get(DEVTOOLS_PATH)
                        .session(session)
        );

        MvcResult result = login(session, memberEmail);

        assertEquals(
                "/catalog",
                result.getResponse().getRedirectedUrl()
        );

        assertAuthenticated(result, memberEmail);
    }

    @Test
    void devToolsRequestDoesNotOverwriteSavedStaffPage()
            throws Exception {

        MockHttpSession session = new MockHttpSession();

        mockMvc.perform(
                        get(STAFF_PATH)
                                .session(session)
                )
                .andExpect(status().is3xxRedirection());

        mockMvc.perform(
                get(DEVTOOLS_PATH)
                        .session(session)
        );

        MvcResult result = login(session, librarianEmail);

        assertRedirectPath(result, STAFF_PATH);
        assertAuthenticated(result, librarianEmail);
    }

    @Test
    void devToolsRequestDoesNotOverwriteSavedMemberPage()
            throws Exception {

        MockHttpSession session = new MockHttpSession();

        mockMvc.perform(
                        get(MEMBER_PATH)
                                .session(session)
                )
                .andExpect(status().is3xxRedirection());

        mockMvc.perform(
                get(DEVTOOLS_PATH)
                        .session(session)
        );

        MvcResult result = login(session, memberEmail);

        assertRedirectPath(result, MEMBER_PATH);
        assertAuthenticated(result, memberEmail);
    }

    @Test
    void switchingAccountsAfterLogoutAndDevToolsRequestWorks()
            throws Exception {

        MvcResult memberLogin = login(
                new MockHttpSession(),
                memberEmail
        );

        MockHttpSession memberSession =
                assertAuthenticated(memberLogin, memberEmail);

        mockMvc.perform(
                        post("/logout")
                                .session(memberSession)
                                .with(csrf())
                )
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?logout"));

        assertTrue(memberSession.isInvalid());

        MockHttpSession anonymousSession =
                new MockHttpSession();

        mockMvc.perform(
                get(DEVTOOLS_PATH)
                        .session(anonymousSession)
        );

        MvcResult librarianLogin = login(
                anonymousSession,
                librarianEmail
        );

        assertEquals(
                "/catalog",
                librarianLogin.getResponse().getRedirectedUrl()
        );

        assertAuthenticated(
                librarianLogin,
                librarianEmail
        );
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

    private void assertRedirectPath(
            MvcResult result,
            String expectedPath
    ) {

        String redirectUrl =
                result.getResponse().getRedirectedUrl();

        assertNotNull(redirectUrl);

        assertEquals(
                expectedPath,
                java.net.URI.create(redirectUrl).getPath()
        );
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
                "Saved Request",
                "Test"
        );

        account.addRole(role);

        return appUserRepository
                .saveAndFlush(account)
                .getId();
    }

    private void deleteAccountIfPresent(Long userId) {

        if (userId == null) {
            return;
        }

        appUserRepository.findById(userId)
                .ifPresent(appUserRepository::delete);
    }
}
