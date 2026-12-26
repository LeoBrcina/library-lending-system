package hr.algebra.librarylendingsystem;

import hr.algebra.librarylendingsystem.config.TimeConfig;
import hr.algebra.librarylendingsystem.demo.DemoDataProvisioningService;
import hr.algebra.librarylendingsystem.domain.AppUser;
import hr.algebra.librarylendingsystem.domain.BookCopy;
import hr.algebra.librarylendingsystem.domain.Loan;
import hr.algebra.librarylendingsystem.domain.Role;
import hr.algebra.librarylendingsystem.repository.AppUserRepository;
import hr.algebra.librarylendingsystem.repository.BookCopyRepository;
import hr.algebra.librarylendingsystem.repository.LoanRepository;
import hr.algebra.librarylendingsystem.repository.RoleRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class DemoDataProvisioningServiceTests {

    private static final Clock FIXED_CLOCK = Clock.fixed(
            Instant.parse("2027-06-15T22:30:00Z"),
            TimeConfig.LIBRARY_ZONE
    );

    private AppUserRepository appUserRepository;
    private RoleRepository roleRepository;
    private BookCopyRepository bookCopyRepository;
    private LoanRepository loanRepository;
    private DemoDataProvisioningService service;

    @BeforeEach
    void setUp() {
        appUserRepository = mock(AppUserRepository.class);
        roleRepository = mock(RoleRepository.class);
        bookCopyRepository = mock(BookCopyRepository.class);
        loanRepository = mock(LoanRepository.class);

        service = new DemoDataProvisioningService(
                appUserRepository,
                roleRepository,
                bookCopyRepository,
                loanRepository,
                new BCryptPasswordEncoder(),
                FIXED_CLOCK
        );

        when(roleRepository.findByName("MEMBER"))
                .thenReturn(Optional.of(new Role("MEMBER")));

        when(roleRepository.findByName("LIBRARIAN"))
                .thenReturn(Optional.of(new Role("LIBRARIAN")));

        when(appUserRepository.saveAndFlush(any(AppUser.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        prepareCopy("DEMO-002", 2L);
        prepareCopy("DEMO-006", 6L);
        prepareCopy("DEMO-011", 11L);
    }

    @Test
    void shouldCreateAccountsAndThreeLoans() {
        service.provision(
                "MemberPassword123!",
                "LibrarianPassword123!"
        );

        verify(appUserRepository, times(3))
                .saveAndFlush(any(AppUser.class));

        verify(loanRepository, times(3))
                .saveAndFlush(any(Loan.class));

        verify(bookCopyRepository, times(3))
                .saveAndFlush(any(BookCopy.class));

        verify(bookCopyRepository.findByInventoryCode("DEMO-002")
                .orElseThrow()).setStatus("ON_LOAN");

        verify(bookCopyRepository.findByInventoryCode("DEMO-006")
                .orElseThrow()).setStatus("ON_LOAN");

        verify(bookCopyRepository.findByInventoryCode("DEMO-011")
                .orElseThrow()).setStatus("ON_LOAN");
    }

    @Test
    void shouldCalculateDemoDueDatesUsingLibraryCalendar() {
        service.provision(
                "MemberPassword123!",
                "LibrarianPassword123!"
        );

        ArgumentCaptor<Loan> loanCaptor =
                ArgumentCaptor.forClass(Loan.class);

        verify(loanRepository, times(3))
                .saveAndFlush(loanCaptor.capture());

        List<Loan> loans = loanCaptor.getAllValues();

        assertEquals(
                2L,
                loans.get(0).getBookCopy().getId()
        );

        assertEquals(
                LocalDate.of(2027, 6, 23),
                loans.get(0).getDueDate()
        );

        assertEquals(
                6L,
                loans.get(1).getBookCopy().getId()
        );

        assertEquals(
                LocalDate.of(2027, 6, 13),
                loans.get(1).getDueDate()
        );

        assertEquals(
                11L,
                loans.get(2).getBookCopy().getId()
        );

        assertEquals(
                LocalDate.of(2027, 6, 30),
                loans.get(2).getDueDate()
        );
    }

    @Test
    void shouldSkipLoansWhenHistoryAlreadyExists() {
        when(appUserRepository.findByEmailIgnoreCase(
                "demo.member.one@library.test"
        )).thenReturn(Optional.of(existingUser("MEMBER")));

        when(appUserRepository.findByEmailIgnoreCase(
                "demo.member.two@library.test"
        )).thenReturn(Optional.of(existingUser("MEMBER")));

        when(appUserRepository.findByEmailIgnoreCase(
                "demo.librarian@library.test"
        )).thenReturn(Optional.of(existingUser("LIBRARIAN")));

        when(bookCopyRepository.existsLoanHistory(anyLong()))
                .thenReturn(true);

        service.provision(
                "MemberPassword123!",
                "LibrarianPassword123!"
        );

        verify(appUserRepository, never())
                .saveAndFlush(any(AppUser.class));

        verify(loanRepository, never())
                .saveAndFlush(any(Loan.class));

        verify(bookCopyRepository, never())
                .saveAndFlush(any(BookCopy.class));
    }

    @Test
    void shouldRejectMissingDemoPassword() {
        assertThrows(
                IllegalStateException.class,
                () -> service.provision(
                        "",
                        "LibrarianPassword123!"
                )
        );

        verify(loanRepository, never())
                .saveAndFlush(any(Loan.class));
    }

    private void prepareCopy(String inventoryCode, Long id) {
        BookCopy copy = mock(BookCopy.class);

        when(copy.getId()).thenReturn(id);
        when(copy.getStatus()).thenReturn("AVAILABLE");

        when(bookCopyRepository.findByInventoryCode(inventoryCode))
                .thenReturn(Optional.of(copy));
    }

    private AppUser existingUser(String roleName) {
        AppUser user = new AppUser(
                "existing@example.com",
                "stored-hash",
                "Existing",
                "User"
        );

        user.addRole(new Role(roleName));
        return user;
    }
}