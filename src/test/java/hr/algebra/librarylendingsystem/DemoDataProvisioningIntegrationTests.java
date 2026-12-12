package hr.algebra.librarylendingsystem;

import hr.algebra.librarylendingsystem.demo.DemoDataProvisioningService;
import hr.algebra.librarylendingsystem.domain.AppUser;
import hr.algebra.librarylendingsystem.domain.BookCopy;
import hr.algebra.librarylendingsystem.domain.BookTitle;
import hr.algebra.librarylendingsystem.domain.Loan;
import hr.algebra.librarylendingsystem.repository.AppUserRepository;
import hr.algebra.librarylendingsystem.repository.BookCopyRepository;
import hr.algebra.librarylendingsystem.repository.BookTitleRepository;
import hr.algebra.librarylendingsystem.repository.LoanRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("demo")
@TestPropertySource(properties = {
        "spring.datasource.url=${DB_URL:jdbc:postgresql://localhost:5433/library_lending}",
        "spring.flyway.locations=classpath:db/migration",
        "library.demo-data.enabled=false"
})
@Transactional
class DemoDataProvisioningIntegrationTests {

    private static final String MEMBER_PASSWORD =
            "MemberPassword123!";

    private static final String LIBRARIAN_PASSWORD =
            "LibrarianPassword123!";

    @Autowired
    private DemoDataProvisioningService provisioningService;

    @Autowired
    private AppUserRepository appUserRepository;

    @Autowired
    private BookTitleRepository bookTitleRepository;

    @Autowired
    private BookCopyRepository bookCopyRepository;

    @Autowired
    private LoanRepository loanRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private EntityManager entityManager;

    @Test
    void shouldPersistDemoAccountsAndLoansWithoutDuplicates() {
        createTestCopies();

        provisioningService.provision(
                MEMBER_PASSWORD,
                LIBRARIAN_PASSWORD
        );

        entityManager.flush();
        entityManager.clear();

        AppUser firstMember = findUser(
                "demo.member.one@library.test"
        );

        AppUser secondMember = findUser(
                "demo.member.two@library.test"
        );

        AppUser librarian = findUser(
                "demo.librarian@library.test"
        );

        assertAccount(firstMember, "MEMBER", MEMBER_PASSWORD);
        assertAccount(secondMember, "MEMBER", MEMBER_PASSWORD);
        assertAccount(librarian, "LIBRARIAN", LIBRARIAN_PASSWORD);

        assertLoan("DEMO-002", firstMember, librarian);
        assertLoan("DEMO-006", firstMember, librarian);
        assertLoan("DEMO-011", secondMember, librarian);

        List<Long> loanIds = List.of(
                findActiveLoan("DEMO-002").getId(),
                findActiveLoan("DEMO-006").getId(),
                findActiveLoan("DEMO-011").getId()
        );

        provisioningService.provision(
                MEMBER_PASSWORD,
                LIBRARIAN_PASSWORD
        );

        entityManager.flush();
        entityManager.clear();

        assertEquals(
                loanIds.get(0),
                findActiveLoan("DEMO-002").getId()
        );

        assertEquals(
                loanIds.get(1),
                findActiveLoan("DEMO-006").getId()
        );

        assertEquals(
                loanIds.get(2),
                findActiveLoan("DEMO-011").getId()
        );
    }

    private void createTestCopies() {
        BookTitle title = bookTitleRepository.saveAndFlush(
                new BookTitle(
                        "Demo Provisioning Integration Test",
                        "Test Author"
                )
        );

        for (String code : List.of(
                "DEMO-002",
                "DEMO-006",
                "DEMO-011"
        )) {
            BookCopy copy = new BookCopy(
                    code,
                    "GOOD",
                    "AVAILABLE"
            );

            title.addCopy(copy);
            bookCopyRepository.saveAndFlush(copy);
        }
    }

    private AppUser findUser(String email) {
        return appUserRepository
                .findWithRolesByEmailIgnoreCase(email)
                .orElseThrow();
    }

    private void assertAccount(
            AppUser user,
            String expectedRole,
            String password
    ) {
        assertTrue(user.isEnabled());
        assertTrue(passwordEncoder.matches(
                password,
                user.getPasswordHash()
        ));

        assertEquals(1, user.getRoles().size());
        assertEquals(
                expectedRole,
                user.getRoles().iterator().next().getName()
        );
    }

    private void assertLoan(
            String inventoryCode,
            AppUser expectedMember,
            AppUser expectedLibrarian
    ) {
        BookCopy copy = bookCopyRepository
                .findByInventoryCode(inventoryCode)
                .orElseThrow();

        assertEquals("ON_LOAN", copy.getStatus());

        Loan loan = loanRepository
                .findByBookCopy_IdAndReturnedAtIsNull(copy.getId())
                .orElseThrow();

        assertEquals(
                expectedMember.getId(),
                loan.getMember().getId()
        );

        assertEquals(
                expectedLibrarian.getId(),
                loan.getIssuedBy().getId()
        );

        assertNull(loan.getReturnedAt());
        assertEquals(0, loan.getRenewalCount());
    }

    private Loan findActiveLoan(String inventoryCode) {
        BookCopy copy = bookCopyRepository
                .findByInventoryCode(inventoryCode)
                .orElseThrow();

        return loanRepository
                .findByBookCopy_IdAndReturnedAtIsNull(copy.getId())
                .orElseThrow();
    }
}
