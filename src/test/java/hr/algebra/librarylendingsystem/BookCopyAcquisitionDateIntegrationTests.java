package hr.algebra.librarylendingsystem;

import hr.algebra.librarylendingsystem.config.TimeConfig;
import hr.algebra.librarylendingsystem.domain.BookTitle;
import hr.algebra.librarylendingsystem.repository.BookTitleRepository;
import hr.algebra.librarylendingsystem.service.BookCopyService;
import hr.algebra.librarylendingsystem.service.dto.BookCopyCommand;
import hr.algebra.librarylendingsystem.service.dto.BookCopyDetails;
import hr.algebra.librarylendingsystem.service.exception.InvalidBookCopyException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.convention.TestBean;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
@WithMockUser(roles = "LIBRARIAN")
class BookCopyAcquisitionDateIntegrationTests {

    private static final LocalDate LIBRARY_TODAY =
            LocalDate.of(2027, 6, 16);

    @TestBean(
            name = "libraryClock",
            methodName = "fixedLibraryClock",
            enforceOverride = true
    )
    private Clock clock;

    @Autowired
    private BookCopyService bookCopyService;

    @Autowired
    private BookTitleRepository bookTitleRepository;

    static Clock fixedLibraryClock() {
        return Clock.fixed(
                Instant.parse("2027-06-15T22:30:00Z"),
                TimeConfig.LIBRARY_ZONE
        );
    }

    @Test
    void shouldRejectFutureAcquisitionDateOnCreation() {
        BookTitle title = createTitle();

        LocalDate futureDate = LIBRARY_TODAY.plusDays(1);

        assertThrows(
                InvalidBookCopyException.class,
                () -> bookCopyService.create(
                        title.getId(),
                        new BookCopyCommand(
                                "DATE-" + UUID.randomUUID(),
                                "GOOD",
                                futureDate
                        )
                )
        );

        assertTrue(
                bookCopyService.findByBookTitleId(
                        title.getId()
                ).isEmpty()
        );
    }

    @Test
    void shouldRejectFutureAcquisitionDateOnUpdate() {
        BookTitle title = createTitle();

        BookCopyDetails original = bookCopyService.create(
                title.getId(),
                new BookCopyCommand(
                        "DATE-" + UUID.randomUUID(),
                        "GOOD",
                        null
                )
        );

        LocalDate futureDate = LIBRARY_TODAY.plusDays(1);

        assertThrows(
                InvalidBookCopyException.class,
                () -> bookCopyService.update(
                        title.getId(),
                        original.id(),
                        new BookCopyCommand(
                                original.inventoryCode(),
                                "FAIR",
                                futureDate
                        )
                )
        );

        BookCopyDetails unchanged =
                bookCopyService.findByBookTitleId(
                        title.getId()
                ).getFirst();

        assertEquals("GOOD", unchanged.copyCondition());
        assertNull(unchanged.acquiredAt());
        assertEquals("AVAILABLE", unchanged.status());
    }

    @Test
    void shouldAcceptCurrentLibraryDateOnCreation() {
        BookTitle title = createTitle();

        BookCopyDetails created = bookCopyService.create(
                title.getId(),
                new BookCopyCommand(
                        "DATE-" + UUID.randomUUID(),
                        "GOOD",
                        LIBRARY_TODAY
                )
        );

        assertEquals(
                LIBRARY_TODAY,
                created.acquiredAt()
        );

        BookCopyDetails persisted = bookCopyService.findById(
                title.getId(),
                created.id()
        );

        assertEquals(
                LIBRARY_TODAY,
                persisted.acquiredAt()
        );
    }

    @Test
    void shouldAcceptCurrentLibraryDateOnUpdate() {
        BookTitle title = createTitle();

        BookCopyDetails original = bookCopyService.create(
                title.getId(),
                new BookCopyCommand(
                        "DATE-" + UUID.randomUUID(),
                        "GOOD",
                        null
                )
        );

        BookCopyDetails updated = bookCopyService.update(
                title.getId(),
                original.id(),
                new BookCopyCommand(
                        original.inventoryCode(),
                        "FAIR",
                        LIBRARY_TODAY
                )
        );

        assertEquals(
                LIBRARY_TODAY,
                updated.acquiredAt()
        );

        assertEquals("FAIR", updated.copyCondition());

        BookCopyDetails persisted = bookCopyService.findById(
                title.getId(),
                original.id()
        );

        assertEquals(
                LIBRARY_TODAY,
                persisted.acquiredAt()
        );

        assertEquals("FAIR", persisted.copyCondition());
    }

    @Test
    void shouldAcceptPastAcquisitionDate() {
        BookTitle title = createTitle();

        LocalDate pastDate = LIBRARY_TODAY.minusDays(1);

        BookCopyDetails created = bookCopyService.create(
                title.getId(),
                new BookCopyCommand(
                        "DATE-" + UUID.randomUUID(),
                        "GOOD",
                        pastDate
                )
        );

        assertEquals(
                pastDate,
                created.acquiredAt()
        );
    }

    @Test
    void shouldAcceptMissingOptionalAcquisitionDate() {
        BookTitle title = createTitle();

        BookCopyDetails created = bookCopyService.create(
                title.getId(),
                new BookCopyCommand(
                        "DATE-" + UUID.randomUUID(),
                        "GOOD",
                        null
                )
        );

        assertNull(created.acquiredAt());
    }

    private BookTitle createTitle() {
        return bookTitleRepository.saveAndFlush(
                new BookTitle(
                        "Acquisition Date Test " + UUID.randomUUID(),
                        "Integration Test Author"
                )
        );
    }
}