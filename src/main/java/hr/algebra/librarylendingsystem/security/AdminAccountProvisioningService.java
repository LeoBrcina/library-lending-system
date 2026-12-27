package hr.algebra.librarylendingsystem.security;

import hr.algebra.librarylendingsystem.domain.AppUser;
import hr.algebra.librarylendingsystem.domain.Role;
import hr.algebra.librarylendingsystem.repository.AppUserRepository;
import hr.algebra.librarylendingsystem.repository.RoleRepository;
import jakarta.validation.Validator;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

@Service
public class AdminAccountProvisioningService {

    private static final String ADMIN_ROLE = "ADMIN";
    private static final int MIN_PASSWORD_LENGTH = 12;
    private static final int MAX_PASSWORD_BYTES = 72;

    private final AppUserRepository appUserRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final Validator validator;

    public AdminAccountProvisioningService(
            AppUserRepository appUserRepository,
            RoleRepository roleRepository,
            PasswordEncoder passwordEncoder,
            Validator validator
    ) {
        this.appUserRepository = appUserRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.validator = validator;
    }

    @Transactional
    public boolean provision(
            String email,
            String password,
            String firstName,
            String lastName
    ) {
        AccountDetails details = new AccountDetails(
                normalizeEmail(email),
                normalizeName(firstName),
                normalizeName(lastName)
        );

        validateDetails(details);
        validatePassword(password);

        AppUser existing = appUserRepository
                .findWithRolesByEmailIgnoreCase(details.email())
                .orElse(null);

        if (existing != null) {
            validateExistingAccount(existing);
            return false;
        }

        Role adminRole = roleRepository.findByName(ADMIN_ROLE)
                .orElseThrow(() -> new IllegalStateException(
                        "The ADMIN role is not configured."
                ));

        AppUser administrator = new AppUser(
                details.email(),
                passwordEncoder.encode(password),
                details.firstName(),
                details.lastName()
        );

        administrator.addRole(adminRole);

        appUserRepository.saveAndFlush(administrator);

        return true;
    }

    private void validateExistingAccount(AppUser existing) {
        boolean administrator = existing.getRoles()
                .stream()
                .anyMatch(role ->
                        ADMIN_ROLE.equals(role.getName())
                );

        if (!administrator) {
            throw new IllegalStateException(
                    "Administrator bootstrap cannot elevate an existing account."
            );
        }

        if (!existing.isEnabled()) {
            throw new IllegalStateException(
                    "Administrator bootstrap cannot reactivate a disabled account."
            );
        }
    }

    private void validateDetails(AccountDetails details) {
        if (!validator.validate(details).isEmpty()) {
            throw new IllegalArgumentException(
                    "Administrator bootstrap account details are invalid."
            );
        }
    }

    private void validatePassword(String password) {
        if (password == null
                || password.isBlank()
                || password.length() < MIN_PASSWORD_LENGTH) {
            throw new IllegalArgumentException(
                    "Administrator password must contain at least 12 characters."
            );
        }

        if (password.getBytes(StandardCharsets.UTF_8).length
                > MAX_PASSWORD_BYTES) {
            throw new IllegalArgumentException(
                    "Administrator password must not exceed 72 UTF-8 bytes."
            );
        }
    }

    private String normalizeEmail(String email) {
        return email == null
                ? null
                : email.trim().toLowerCase(Locale.ROOT);
    }

    private String normalizeName(String name) {
        return name == null
                ? null
                : name.trim();
    }

    private record AccountDetails(
            @NotBlank
            @Email
            @Size(max = 255)
            String email,

            @NotBlank
            @Size(max = 100)
            String firstName,

            @NotBlank
            @Size(max = 100)
            String lastName
    ) {
    }
}