package hr.algebra.librarylendingsystem;

import hr.algebra.librarylendingsystem.web.LoginController;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.Import;
import hr.algebra.librarylendingsystem.security.WebSecurityConfig;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@Import(WebSecurityConfig.class)
@WebMvcTest(LoginController.class)
class LoginControllerTests {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void shouldRenderLoginForm() throws Exception {
        mockMvc.perform(get("/login"))
                .andExpect(status().isOk())
                .andExpect(view().name("auth/login"))
                .andExpect(content().string(
                        containsString("Sign in")
                ))
                .andExpect(content().string(
                        containsString("name=\"username\"")
                ))
                .andExpect(content().string(
                        containsString("name=\"password\"")
                ));
    }

    @Test
    void shouldDisplayAuthenticationError() throws Exception {
        mockMvc.perform(get("/login")
                        .param("error", ""))
                .andExpect(status().isOk())
                .andExpect(content().string(
                        containsString("Invalid email or password")
                ));
    }

    @Test
    void shouldDisplayLogoutConfirmation() throws Exception {
        mockMvc.perform(get("/login")
                        .param("logout", ""))
                .andExpect(status().isOk())
                .andExpect(content().string(
                        containsString("You have signed out successfully.")
                ))
                .andExpect(content().string(
                        not(containsString("Invalid email or password"))
                ));
    }
}
