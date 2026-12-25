package hr.algebra.librarylendingsystem.repository;

import hr.algebra.librarylendingsystem.domain.AppUser;
import hr.algebra.librarylendingsystem.domain.BookCategory;
import hr.algebra.librarylendingsystem.domain.BookCopy;
import hr.algebra.librarylendingsystem.domain.BookTitle;
import hr.algebra.librarylendingsystem.domain.Category;
import hr.algebra.librarylendingsystem.domain.FineAccrual;
import hr.algebra.librarylendingsystem.domain.Loan;
import hr.algebra.librarylendingsystem.domain.Reservation;
import hr.algebra.librarylendingsystem.domain.ReservationStatus;
import hr.algebra.librarylendingsystem.support.PostgresTestcontainersConfiguration;
import jakarta.persistence.EntityManager;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.testcontainers.postgresql.PostgreSQLContainer;

import javax.sql.DataSource;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest(properties = {
        "spring.jpa.hibernate.ddl-auto=validate",
        "spring.jpa.show-sql=false",
        "spring.flyway.enabled=true",
        "spring.flyway.locations=classpath:db/migration",
        "spring.datasource.password=library_test"
})
@AutoConfigureTestDatabase(
        replace = AutoConfigureTestDatabase.Replace.NONE
)
@Import(PostgresTestcontainersConfiguration.class)
class PostgresRepositorySliceTests {

    @Autowired
    private PostgreSQLContainer postgresContainer;

    @Autowired
    private DataSource dataSource;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private Flyway flyway;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private AppUserRepository appUserRepository;

    @Autowired
    private BookTitleRepository bookTitleRepository;

    @Autowired
    private BookCopyRepository bookCopyRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private BookCategoryRepository bookCategoryRepository;

    @Autowired
    private ReservationRepository reservationRepository;

    @Autowired
    private LoanRepository loanRepository;

    @Autowired
    private FineAccrualRepository fineAccrualRepository;

    @BeforeEach
    void verifyContainerDatabase() throws SQLException {
        assertThat(postgresContainer.isRunning()).isTrue();

        try (Connection connection = dataSource.getConnection()) {
            assertThat(connection.getMetaData().getURL())
                    .isEqualTo(postgresContainer.getJdbcUrl());

            assertThat(connection.getCatalog())
                    .isEqualTo("library_lending_test");
        }
    }

    @Test
    void shouldUsePostgresContainerDatabase() throws SQLException {
        try (Connection connection = dataSource.getConnection()) {
            assertThat(connection.getMetaData().getDatabaseProductName())
                    .isEqualTo("PostgreSQL");

            assertThat(connection.getMetaData().getDatabaseMajorVersion())
                    .isEqualTo(17);

            assertThat(connection.getMetaData().getUserName())
                    .isEqualTo(postgresContainer.getUsername());
        }

        String databaseName = jdbcTemplate.queryForObject(
                "SELECT current_database()",
                String.class
        );

        assertThat(databaseName)
                .isEqualTo("library_lending_test");
    }

    @Test
    void shouldApplyFlywayMigrationsAndSeedCategories() {
        assertThat(flyway.info().pending()).isEmpty();

        assertThat(flyway.info().applied())
                .isNotEmpty();

        Integer failedMigrations = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM flyway_schema_history
                WHERE success = false
                """,
                Integer.class
        );

        assertThat(failedMigrations).isZero();

        assertThat(categoryRepository.findAll())
                .extracting(Category::getCode)
                .contains(
                        "BIOGRAPHY_MEMOIR",
                        "BUSINESS_ECONOMICS",
                        "CHILDRENS_LITERATURE",
                        "FICTION",
                        "HISTORY",
                        "MYSTERY_THRILLER",
                        "PHILOSOPHY",
                        "SCIENCE",
                        "SCI_FI_FANTASY",
                        "TECHNOLOGY_COMPUTING"
                );
    }

    @Test
    void shouldPersistTitleWithMultiplePhysicalCopies() {
        BookTitle title = createTitle();

        BookCopy firstCopy = createCopy(title);
        BookCopy secondCopy = createCopy(title);

        Long titleId = title.getId();

        entityManager.clear();

        BookTitle savedTitle = bookTitleRepository
                .findById(titleId)
                .orElseThrow();

        assertThat(savedTitle.getCopies())
                .extracting(BookCopy::getId)
                .containsExactlyInAnyOrder(
                        firstCopy.getId(),
                        secondCopy.getId()
                );

        List<BookCopy> savedCopies = bookCopyRepository
                .findByBookTitle_Id(titleId);

        assertThat(savedCopies).hasSize(2);

        assertThat(savedCopies)
                .allSatisfy(copy -> {
                    assertThat(copy.getBookTitle().getId())
                            .isEqualTo(titleId);

                    assertThat(copy.getStatus())
                            .isEqualTo("AVAILABLE");
                });
    }

    @Test
    void shouldPersistCategoryAssociationsWithPrimaryAttribute() {
        BookTitle title = createTitle();

        Category fiction = categoryRepository
                .findByCode("FICTION")
                .orElseThrow();

        Category history = categoryRepository
                .findByCode("HISTORY")
                .orElseThrow();

        bookCategoryRepository.saveAndFlush(
                new BookCategory(title, fiction, true)
        );

        bookCategoryRepository.saveAndFlush(
                new BookCategory(title, history, false)
        );

        Long titleId = title.getId();

        entityManager.clear();

        List<BookCategory> associations = bookCategoryRepository
                .findByBookTitle_Id(titleId);

        assertThat(associations).hasSize(2);

        assertThat(associations)
                .filteredOn(BookCategory::isPrimary)
                .singleElement()
                .satisfies(association ->
                        assertThat(association.getCategory().getCode())
                                .isEqualTo("FICTION")
                );

        assertThat(associations)
                .filteredOn(association -> !association.isPrimary())
                .singleElement()
                .satisfies(association ->
                        assertThat(association.getCategory().getCode())
                                .isEqualTo("HISTORY")
                );
    }

    @Test
    void shouldPersistWaitingReservationWithoutAllocatedCopy() {
        BookTitle title = createTitle();
        AppUser member = createUser();

        Reservation reservation = reservationRepository.saveAndFlush(
                new Reservation(title, member)
        );

        Long reservationId = reservation.getId();

        entityManager.clear();

        Reservation savedReservation = reservationRepository
                .findById(reservationId)
                .orElseThrow();

        assertThat(savedReservation.getStatus())
                .isEqualTo(ReservationStatus.WAITING);

        assertThat(savedReservation.getBookTitle().getId())
                .isEqualTo(title.getId());

        assertThat(savedReservation.getMember().getId())
                .isEqualTo(member.getId());

        assertThat(savedReservation.getRequestedAt())
                .isNotNull();

        assertThat(savedReservation.getAllocatedCopy()).isNull();
        assertThat(savedReservation.getReadyAt()).isNull();
        assertThat(savedReservation.getPickupDeadline()).isNull();
        assertThat(savedReservation.getFulfilledAt()).isNull();
    }

    @Test
    void shouldRejectDuplicateActiveReservation() {
        BookTitle title = createTitle();
        AppUser member = createUser();

        reservationRepository.saveAndFlush(
                new Reservation(title, member)
        );

        Reservation duplicate = new Reservation(title, member);

        assertThatThrownBy(() ->
                reservationRepository.saveAndFlush(duplicate)
        ).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void shouldRejectSecondActiveLoanForSameCopy() {
        BookCopy copy = createCopy(createTitle());
        AppUser librarian = createUser();

        loanRepository.saveAndFlush(
                new Loan(
                        copy,
                        createUser(),
                        librarian,
                        LocalDate.now().plusDays(21)
                )
        );

        Loan duplicate = new Loan(
                copy,
                createUser(),
                librarian,
                LocalDate.now().plusDays(21)
        );

        assertThatThrownBy(() ->
                loanRepository.saveAndFlush(duplicate)
        ).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void shouldRejectDuplicateFineForSameLoanAndDate() {
        BookCopy copy = createCopy(createTitle());

        LocalDate dueDate = LocalDate.now().minusDays(2);
        LocalDate accrualDate = dueDate.plusDays(1);

        Loan loan = loanRepository.saveAndFlush(
                new Loan(
                        copy,
                        createUser(),
                        createUser(),
                        dueDate
                )
        );

        fineAccrualRepository.saveAndFlush(
                new FineAccrual(
                        loan,
                        accrualDate,
                        new BigDecimal("0.20")
                )
        );

        assertThat(
                fineAccrualRepository
                        .existsByLoan_IdAndAccrualDate(
                                loan.getId(),
                                accrualDate
                        )
        ).isTrue();

        FineAccrual duplicate = new FineAccrual(
                loan,
                accrualDate,
                new BigDecimal("0.20")
        );

        assertThatThrownBy(() ->
                fineAccrualRepository.saveAndFlush(duplicate)
        ).isInstanceOf(DataIntegrityViolationException.class);
    }

    private BookTitle createTitle() {
        return bookTitleRepository.saveAndFlush(
                new BookTitle(
                        "Repository Slice Test " + UUID.randomUUID(),
                        "Test Author"
                )
        );
    }

    private BookCopy createCopy(BookTitle title) {
        BookCopy copy = new BookCopy(
                "SLICE-" + UUID.randomUUID(),
                "GOOD",
                "AVAILABLE"
        );

        title.addCopy(copy);

        return bookCopyRepository.saveAndFlush(copy);
    }

    private AppUser createUser() {
        return appUserRepository.saveAndFlush(
                new AppUser(
                        "slice-" + UUID.randomUUID() + "@example.com",
                        "test-password-hash",
                        "Test",
                        "User"
                )
        );
    }
}
