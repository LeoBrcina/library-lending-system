package hr.algebra.librarylendingsystem;

import hr.algebra.librarylendingsystem.security.PasswordEncodingConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

import static org.junit.jupiter.api.Assertions.*;

@SpringJUnitConfig(PasswordEncodingConfig.class)
class PasswordEncodingConfigTests {

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void shouldEncodeAndVerifyPassword() {
        String rawPassword = "LibraryTestPassword123!";

        String encodedPassword = passwordEncoder.encode(rawPassword);

        assertNotEquals(rawPassword, encodedPassword);
        assertTrue(passwordEncoder.matches(rawPassword, encodedPassword));
    }

    @Test
    void shouldRejectIncorrectPassword() {
        String encodedPassword = passwordEncoder.encode(
                "CorrectPassword123!"
        );

        assertFalse(
                passwordEncoder.matches(
                        "IncorrectPassword123!",
                        encodedPassword
                )
        );
    }

    @Test
    void shouldGenerateDifferentHashesForSamePassword() {
        String rawPassword = "SamePassword123!";

        String firstHash = passwordEncoder.encode(rawPassword);
        String secondHash = passwordEncoder.encode(rawPassword);

        assertNotEquals(firstHash, secondHash);

        assertTrue(passwordEncoder.matches(rawPassword, firstHash));
        assertTrue(passwordEncoder.matches(rawPassword, secondHash));
    }
}
