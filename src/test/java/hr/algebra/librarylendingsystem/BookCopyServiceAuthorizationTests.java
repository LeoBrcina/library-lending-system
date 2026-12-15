package hr.algebra.librarylendingsystem;

import hr.algebra.librarylendingsystem.domain.BookCopy;
import hr.algebra.librarylendingsystem.domain.BookTitle;
import hr.algebra.librarylendingsystem.repository.BookCopyRepository;
import hr.algebra.librarylendingsystem.repository.BookTitleRepository;
import hr.algebra.librarylendingsystem.service.BookCopyService;
import hr.algebra.librarylendingsystem.service.dto.BookCopyCommand;
import hr.algebra.librarylendingsystem.service.dto.BookCopyDetails;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class BookCopyServiceAuthorizationTests {

    @Autowired
    private BookCopyService bookCopyService;

    @Autowired
    private BookCopyRepository bookCopyRepository;

    @Autowired
    private BookTitleRepository bookTitleRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void anonymousUserCannotWithdrawOrDeleteCopies() {
        assertAll(
                () -> assertThrows(
                        AuthenticationCredentialsNotFoundException.class,
                        () -> bookCopyService.withdraw(1L, 1L)
                ),
                () -> assertThrows(
                        AuthenticationCredentialsNotFoundException.class,
                        () -> bookCopyService.delete(1L, 1L)
                )
        );
    }

    @Test
    @WithMockUser(roles = "MEMBER")
    void memberCannotWithdrawOrDeleteCopies() {
        assertAll(
                () -> assertThrows(
                        AccessDeniedException.class,
                        () -> bookCopyService.withdraw(1L, 1L)
                ),
                () -> assertThrows(
                        AccessDeniedException.class,
                        () -> bookCopyService.delete(1L, 1L)
                )
        );
    }

    @Test
    @WithMockUser(roles = "LIBRARIAN")
    void librarianCanWithdrawAndDeleteCopies() {
        assertAuthorizedInventoryChanges();
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void administratorCanWithdrawAndDeleteCopies() {
        assertAuthorizedInventoryChanges();
    }

    @Test
    void anonymousUserCannotReleaseCopyFromMaintenance() {
        assertThrows(
                AuthenticationCredentialsNotFoundException.class,
                () -> bookCopyService.releaseFromMaintenance(1L, 1L)
        );
    }

    @Test
    @WithMockUser(roles = "MEMBER")
    void memberCannotReleaseCopyFromMaintenance() {
        assertThrows(
                AccessDeniedException.class,
                () -> bookCopyService.releaseFromMaintenance(1L, 1L)
        );
    }

    @Test
    @WithMockUser(roles = "LIBRARIAN")
    void librarianCanReleaseCopyFromMaintenance() {
        assertAuthorizedMaintenanceRelease();
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void administratorCanReleaseCopyFromMaintenance() {
        assertAuthorizedMaintenanceRelease();
    }

    @Test
    void anonymousUserCannotCreateOrUpdateCopies() {
        assertAll(
                () -> assertThrows(
                        AuthenticationCredentialsNotFoundException.class,
                        () -> bookCopyService.create(1L, null)
                ),
                () -> assertThrows(
                        AuthenticationCredentialsNotFoundException.class,
                        () -> bookCopyService.update(1L, 1L, null)
                )
        );
    }

    @Test
    @WithMockUser(roles = "MEMBER")
    void memberCannotCreateOrUpdateCopies() {
        assertAll(
                () -> assertThrows(
                        AccessDeniedException.class,
                        () -> bookCopyService.create(1L, null)
                ),
                () -> assertThrows(
                        AccessDeniedException.class,
                        () -> bookCopyService.update(1L, 1L, null)
                )
        );
    }

    @Test
    @WithMockUser(roles = "LIBRARIAN")
    void librarianCanCreateAndUpdateCopies() {
        assertAuthorizedCreationAndUpdate();
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void administratorCanCreateAndUpdateCopies() {
        assertAuthorizedCreationAndUpdate();
    }

    @Test
    void anonymousUserCanReadCopyDetailsAndInventory() {
        assertPublicCopyReads();
    }

    @Test
    @WithMockUser(roles = "MEMBER")
    void memberCanReadCopyDetailsAndInventory() {
        assertPublicCopyReads();
    }

    private void assertAuthorizedInventoryChanges() {
        BookTitle title = bookTitleRepository.saveAndFlush(
                new BookTitle(
                        "Copy Authorization Test " + UUID.randomUUID(),
                        "Test Author"
                )
        );

        BookCopy copyToWithdraw = createCopy(title);
        BookCopy copyToDelete = createCopy(title);

        assertEquals(
                "WITHDRAWN",
                bookCopyService.withdraw(
                        title.getId(),
                        copyToWithdraw.getId()
                ).status()
        );

        bookCopyService.delete(
                title.getId(),
                copyToDelete.getId()
        );

        entityManager.flush();
        entityManager.clear();

        assertEquals(
                "WITHDRAWN",
                bookCopyRepository.findById(
                        copyToWithdraw.getId()
                ).orElseThrow().getStatus()
        );

        assertFalse(
                bookCopyRepository.existsById(
                        copyToDelete.getId()
                )
        );
    }

    private void assertAuthorizedMaintenanceRelease() {
        BookTitle title = bookTitleRepository.saveAndFlush(
                new BookTitle(
                        "Maintenance Authorization Test " + UUID.randomUUID(),
                        "Test Author"
                )
        );

        BookCopy copy = new BookCopy(
                "SECURITY-MAINT-" + UUID.randomUUID(),
                "FAIR",
                "MAINTENANCE"
        );

        title.addCopy(copy);
        bookCopyRepository.saveAndFlush(copy);

        assertEquals(
                "AVAILABLE",
                bookCopyService.releaseFromMaintenance(
                        title.getId(),
                        copy.getId()
                ).status()
        );

        entityManager.flush();
        entityManager.clear();

        assertEquals(
                "AVAILABLE",
                bookCopyRepository.findById(copy.getId())
                        .orElseThrow()
                        .getStatus()
        );
    }

    private void assertAuthorizedCreationAndUpdate() {
        BookTitle title = bookTitleRepository.saveAndFlush(
                new BookTitle(
                        "Creation Authorization Test " + UUID.randomUUID(),
                        "Test Author"
                )
        );

        BookCopyDetails created = bookCopyService.create(
                title.getId(),
                new BookCopyCommand(
                        "SECURITY-CREATE-" + UUID.randomUUID(),
                        "GOOD",
                        null
                )
        );

        assertNotNull(created.id());
        assertEquals("AVAILABLE", created.status());
        assertEquals("GOOD", created.copyCondition());

        BookCopyDetails updated = bookCopyService.update(
                title.getId(),
                created.id(),
                new BookCopyCommand(
                        created.inventoryCode(),
                        "FAIR",
                        null
                )
        );

        assertEquals(created.id(), updated.id());
        assertEquals("FAIR", updated.copyCondition());
        assertEquals("AVAILABLE", updated.status());

        entityManager.flush();
        entityManager.clear();

        BookCopy persisted = bookCopyRepository
                .findById(created.id())
                .orElseThrow();

        assertEquals(created.inventoryCode(), persisted.getInventoryCode());
        assertEquals("FAIR", persisted.getCopyCondition());
        assertEquals("AVAILABLE", persisted.getStatus());
    }

    private void assertPublicCopyReads() {
        BookTitle title = bookTitleRepository.saveAndFlush(
                new BookTitle(
                        "Public Copy Test " + UUID.randomUUID(),
                        "Test Author"
                )
        );

        BookCopy copy = createCopy(title);

        BookCopyDetails details = bookCopyService.findById(
                title.getId(),
                copy.getId()
        );

        assertEquals(copy.getId(), details.id());
        assertEquals(title.getId(), details.bookTitleId());

        assertTrue(
                bookCopyService.findByBookTitleId(title.getId())
                        .stream()
                        .anyMatch(item -> item.id().equals(copy.getId()))
        );
    }

    private BookCopy createCopy(BookTitle title) {
        BookCopy copy = new BookCopy(
                "SECURITY-" + UUID.randomUUID(),
                "GOOD",
                "AVAILABLE"
        );

        title.addCopy(copy);

        return bookCopyRepository.saveAndFlush(copy);
    }
}
