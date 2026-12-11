package hr.algebra.librarylendingsystem;

import hr.algebra.librarylendingsystem.web.HeaderAccountAdvice;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class HeaderAccountAdviceTests {

    private HeaderAccountAdvice advice;

    @BeforeEach
    void setUp() {
        advice = new HeaderAccountAdvice();
    }

    @Test
    void anonymousVisitorCannotManageCatalog() {
        assertNull(advice.signedInEmail(null));
        assertFalse(advice.canManageCatalog(null));
    }

    @Test
    void memberCannotManageCatalog() {
        Authentication authentication = authenticatedUser(
                "member@library.test",
                "ROLE_MEMBER"
        );

        assertEquals(
                "member@library.test",
                advice.signedInEmail(authentication)
        );

        assertFalse(advice.canManageCatalog(authentication));
    }

    @Test
    void librarianCanManageCatalog() {
        Authentication authentication = authenticatedUser(
                "librarian@library.test",
                "ROLE_LIBRARIAN"
        );

        assertTrue(advice.canManageCatalog(authentication));
    }

    @Test
    void administratorCanManageCatalog() {
        Authentication authentication = authenticatedUser(
                "admin@library.test",
                "ROLE_ADMIN"
        );

        assertTrue(advice.canManageCatalog(authentication));
    }

    private Authentication authenticatedUser(
            String email,
            String role
    ) {
        return new UsernamePasswordAuthenticationToken(
                email,
                null,
                List.of(new SimpleGrantedAuthority(role))
        );
    }
}
