package hr.algebra.librarylendingsystem.demo;

import hr.algebra.librarylendingsystem.domain.AppUser;
import hr.algebra.librarylendingsystem.domain.BookCopy;
import hr.algebra.librarylendingsystem.domain.Loan;
import hr.algebra.librarylendingsystem.domain.Role;
import hr.algebra.librarylendingsystem.repository.AppUserRepository;
import hr.algebra.librarylendingsystem.repository.BookCopyRepository;
import hr.algebra.librarylendingsystem.repository.LoanRepository;
import hr.algebra.librarylendingsystem.repository.RoleRepository;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.LocalDate;

@Service
@Profile("demo")
public class DemoDataProvisioningService {

    private final AppUserRepository appUserRepository;
    private final RoleRepository roleRepository;
    private final BookCopyRepository bookCopyRepository;
    private final LoanRepository loanRepository;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;

    public DemoDataProvisioningService(
            AppUserRepository appUserRepository,
            RoleRepository roleRepository,
            BookCopyRepository bookCopyRepository,
            LoanRepository loanRepository,
            PasswordEncoder passwordEncoder,
            Clock clock
    ) {
        this.appUserRepository = appUserRepository;
        this.roleRepository = roleRepository;
        this.bookCopyRepository = bookCopyRepository;
        this.loanRepository = loanRepository;
        this.passwordEncoder = passwordEncoder;
        this.clock = clock;
    }

    @Transactional
    public void provision(
            String memberPassword,
            String librarianPassword
    ) {
        validatePassword(memberPassword, "Member");
        validatePassword(librarianPassword, "Librarian");

        Role memberRole = findRole("MEMBER");
        Role librarianRole = findRole("LIBRARIAN");

        AppUser firstMember = findOrCreateUser(
                "demo.member.one@library.test",
                memberPassword,
                "Anna",
                "Horvat",
                memberRole
        );

        AppUser secondMember = findOrCreateUser(
                "demo.member.two@library.test",
                memberPassword,
                "Marko",
                "Kovač",
                memberRole
        );

        AppUser librarian = findOrCreateUser(
                "demo.librarian@library.test",
                librarianPassword,
                "Petra",
                "Novak",
                librarianRole
        );

        LocalDate today = LocalDate.now(clock);

        createLoanIfMissing(
                "DEMO-002",
                firstMember,
                librarian,
                today.plusDays(7)
        );

        createLoanIfMissing(
                "DEMO-006",
                firstMember,
                librarian,
                today.minusDays(3)
        );

        createLoanIfMissing(
                "DEMO-011",
                secondMember,
                librarian,
                today.plusDays(14)
        );
    }

    private void validatePassword(
            String password,
            String accountType
    ) {
        if (password == null
                || password.length() < 12
                || password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new IllegalStateException(
                    accountType + " demo password must be between " +
                            "12 characters and 72 UTF-8 bytes."
            );
        }
    }

    private Role findRole(String name) {
        return roleRepository.findByName(name)
                .orElseThrow(() -> new IllegalStateException(
                        "Required demo role is missing: " + name
                ));
    }

    private AppUser findOrCreateUser(
            String email,
            String password,
            String firstName,
            String lastName,
            Role role
    ) {
        return appUserRepository.findByEmailIgnoreCase(email)
                .map(existing -> {
                    boolean hasRequiredRole = existing.getRoles()
                            .stream()
                            .anyMatch(existingRole ->
                                    role.getName().equals(
                                            existingRole.getName()
                                    )
                            );

                    if (!hasRequiredRole) {
                        throw new IllegalStateException(
                                "Existing demo account has an unexpected role: "
                                        + email
                        );
                    }

                    return existing;
                })
                .orElseGet(() -> {
                    AppUser user = new AppUser(
                            email,
                            passwordEncoder.encode(password),
                            firstName,
                            lastName
                    );

                    user.addRole(role);
                    return appUserRepository.saveAndFlush(user);
                });
    }

    private void createLoanIfMissing(
            String inventoryCode,
            AppUser member,
            AppUser librarian,
            LocalDate dueDate
    ) {
        BookCopy copy = bookCopyRepository
                .findByInventoryCode(inventoryCode)
                .orElseThrow(() -> new IllegalStateException(
                        "Demo physical copy is missing: " + inventoryCode
                ));

        if (bookCopyRepository.existsLoanHistory(copy.getId())) {
            return;
        }

        if (!"AVAILABLE".equals(copy.getStatus())) {
            throw new IllegalStateException(
                    "Demo copy must be available before loan creation: "
                            + inventoryCode
            );
        }

        if (bookCopyRepository.existsActiveAllocation(copy.getId())) {
            throw new IllegalStateException(
                    "Demo copy has an active reservation allocation: "
                            + inventoryCode
            );
        }

        Loan loan = new Loan(
                copy,
                member,
                librarian,
                dueDate
        );

        loanRepository.saveAndFlush(loan);

        copy.setStatus("ON_LOAN");
        bookCopyRepository.saveAndFlush(copy);
    }
}