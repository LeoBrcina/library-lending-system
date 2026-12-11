package hr.algebra.librarylendingsystem.security;

import hr.algebra.librarylendingsystem.domain.AppUser;
import hr.algebra.librarylendingsystem.domain.Role;
import hr.algebra.librarylendingsystem.repository.AppUserRepository;
import hr.algebra.librarylendingsystem.repository.RoleRepository;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Profile("dev")
public class DevelopmentAccountProvisioningService {

    private final AppUserRepository appUserRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;

    public DevelopmentAccountProvisioningService(
            AppUserRepository appUserRepository,
            RoleRepository roleRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.appUserRepository = appUserRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public void provisionAccounts(
            String memberPassword,
            String librarianPassword,
            String adminPassword
    ) {
        validatePassword(memberPassword, "Member");
        validatePassword(librarianPassword, "Librarian");
        validatePassword(adminPassword, "Administrator");

        Role memberRole = findRole("MEMBER");
        Role librarianRole = findRole("LIBRARIAN");
        Role adminRole = findRole("ADMIN");

        createIfMissing(
                "member@library.test",
                memberPassword,
                "Development",
                "Member",
                memberRole
        );

        createIfMissing(
                "librarian@library.test",
                librarianPassword,
                "Development",
                "Librarian",
                librarianRole
        );

        createIfMissing(
                "admin@library.test",
                adminPassword,
                "Development",
                "Administrator",
                adminRole
        );
    }

    private void validatePassword(
            String password,
            String accountType
    ) {
        if (password == null || password.length() < 12) {
            throw new IllegalStateException(
                    accountType + " development password must contain at least 12 characters."
            );
        }
    }

    private Role findRole(String roleName) {
        return roleRepository.findByName(roleName)
                .orElseThrow(() -> new IllegalStateException(
                        "Required development role is missing: " + roleName
                ));
    }

    private void createIfMissing(
            String email,
            String password,
            String firstName,
            String lastName,
            Role role
    ) {
        if (appUserRepository.existsByEmailIgnoreCase(email)) {
            return;
        }

        AppUser user = new AppUser(
                email,
                passwordEncoder.encode(password),
                firstName,
                lastName
        );

        user.addRole(role);
        appUserRepository.save(user);
    }
}
