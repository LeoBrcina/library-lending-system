package hr.algebra.librarylendingsystem;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.test.context.support.WithMockUser;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class MethodSecurityConfigurationTests {

    @Autowired
    private ProtectedTestService protectedTestService;

    @Test
    @WithMockUser(roles = "MEMBER")
    void memberCannotInvokeProtectedMethod() {
        assertThrows(
                AccessDeniedException.class,
                () -> protectedTestService.performOperation()
        );
    }

    @Test
    @WithMockUser(roles = "LIBRARIAN")
    void librarianCanInvokeProtectedMethod() {
        assertEquals(
                "allowed",
                protectedTestService.performOperation()
        );
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void administratorCanInvokeProtectedMethod() {
        assertEquals(
                "allowed",
                protectedTestService.performOperation()
        );
    }

    @TestConfiguration
    static class TestServiceConfiguration {

        @Bean
        ProtectedTestService protectedTestService() {
            return new ProtectedTestService();
        }
    }

    static class ProtectedTestService {

        @PreAuthorize("hasAnyRole('LIBRARIAN', 'ADMIN')")
        public String performOperation() {
            return "allowed";
        }
    }
}
