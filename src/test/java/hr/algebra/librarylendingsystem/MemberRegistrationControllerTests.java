package hr.algebra.librarylendingsystem;

import hr.algebra.librarylendingsystem.security.WebSecurityConfig;
import hr.algebra.librarylendingsystem.service.MemberRegistrationService;
import hr.algebra.librarylendingsystem.service.dto.MemberRegistrationCommand;
import hr.algebra.librarylendingsystem.service.exception.DuplicateEmailException;
import hr.algebra.librarylendingsystem.web.MemberRegistrationController;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@WebMvcTest(MemberRegistrationController.class)
@Import(WebSecurityConfig.class)
class MemberRegistrationControllerTests {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private MemberRegistrationService registrationService;

    @Test
    void anonymousVisitorCanOpenRegistrationPage() throws Exception {
        mockMvc.perform(get("/register"))
                .andExpect(status().isOk())
                .andExpect(view().name("auth/register"))
                .andExpect(content().string(
                        containsString("Create an account")
                ));
    }

    @Test
    void validRegistrationRedirectsToLogin() throws Exception {
        mockMvc.perform(validRegistration().with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?registered"));

        verify(registrationService).register(
                new MemberRegistrationCommand(
                        "New",
                        "Member",
                        "newmember@example.com",
                        "SecurePassword123!",
                        "SecurePassword123!"
                )
        );
    }

    @Test
    void missingRequiredFieldsShowValidationErrors()
            throws Exception {

        mockMvc.perform(
                        post("/register")
                                .with(csrf())
                                .param("firstName", "")
                                .param("lastName", "")
                                .param("email", "")
                                .param("password", "")
                                .param("confirmPassword", "")
                )
                .andExpect(status().isOk())
                .andExpect(view().name("auth/register"))
                .andExpect(content().string(
                        containsString("First name is required.")
                ));

        verifyNoInteractions(registrationService);
    }

    @Test
    void invalidEmailIsRejected() throws Exception {
        mockMvc.perform(
                        validRegistration()
                                .with(csrf())
                                .param("email", "not-an-email")
                )
                .andExpect(status().isOk())
                .andExpect(content().string(
                        containsString("Enter a valid email address.")
                ));

        verifyNoInteractions(registrationService);
    }

    @Test
    void mismatchedPasswordsAreRejected() throws Exception {
        mockMvc.perform(
                        validRegistration()
                                .with(csrf())
                                .param("confirmPassword", "DifferentPassword123!")
                )
                .andExpect(status().isOk())
                .andExpect(content().string(
                        containsString("Passwords do not match.")
                ));

        verifyNoInteractions(registrationService);
    }

    @Test
    void duplicateEmailIsDisplayedOnForm() throws Exception {
        doThrow(new DuplicateEmailException())
                .when(registrationService)
                .register(any(MemberRegistrationCommand.class));

        mockMvc.perform(validRegistration().with(csrf()))
                .andExpect(status().isOk())
                .andExpect(view().name("auth/register"))
                .andExpect(content().string(
                        containsString(
                                "An account with this email address already exists."
                        )
                ));
    }

    @Test
    void invalidServiceInputReturnsRegistrationForm()
            throws Exception {

        doThrow(new IllegalArgumentException(
                "Password must not exceed 72 UTF-8 bytes."
        )).when(registrationService)
                .register(any(MemberRegistrationCommand.class));

        mockMvc.perform(validRegistration().with(csrf()))
                .andExpect(status().isOk())
                .andExpect(content().string(
                        containsString(
                                "Password must not exceed 72 UTF-8 bytes."
                        )
                ));
    }

    @Test
    void registrationWithoutCsrfIsForbidden() throws Exception {
        mockMvc.perform(validRegistration())
                .andExpect(status().isForbidden());

        verifyNoInteractions(registrationService);
    }

    private org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder
    validRegistration() {
        return post("/register")
                .param("firstName", "New")
                .param("lastName", "Member")
                .param("email", "newmember@example.com")
                .param("password", "SecurePassword123!")
                .param("confirmPassword", "SecurePassword123!");
    }
}
