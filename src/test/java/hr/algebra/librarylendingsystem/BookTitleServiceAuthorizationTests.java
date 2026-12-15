package hr.algebra.librarylendingsystem;

import hr.algebra.librarylendingsystem.domain.BookTitle;
import hr.algebra.librarylendingsystem.domain.Category;
import hr.algebra.librarylendingsystem.repository.BookTitleRepository;
import hr.algebra.librarylendingsystem.repository.CategoryRepository;
import hr.algebra.librarylendingsystem.service.BookTitleService;
import hr.algebra.librarylendingsystem.service.dto.BookCatalogSearchCriteria;
import hr.algebra.librarylendingsystem.service.dto.BookTitleCommand;
import hr.algebra.librarylendingsystem.service.dto.BookTitleDetails;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class BookTitleServiceAuthorizationTests {

    @Autowired
    private BookTitleService bookTitleService;

    @Autowired
    private BookTitleRepository bookTitleRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void anonymousUserCannotCreateBookTitle() {
        assertThrows(
                AuthenticationCredentialsNotFoundException.class,
                () -> bookTitleService.create(null)
        );
    }

    @Test
    @WithMockUser(roles = "MEMBER")
    void memberCannotModifyBookTitles() {
        assertAll(
                () -> assertThrows(
                        AccessDeniedException.class,
                        () -> bookTitleService.create(null)
                ),
                () -> assertThrows(
                        AccessDeniedException.class,
                        () -> bookTitleService.update(1L, null)
                ),
                () -> assertThrows(
                        AccessDeniedException.class,
                        () -> bookTitleService.deactivate(1L)
                ),
                () -> assertThrows(
                        AccessDeniedException.class,
                        () -> bookTitleService.delete(1L)
                )
        );
    }

    @Test
    @WithMockUser(roles = "LIBRARIAN")
    void librarianCanManageBookTitles() {
        BookTitleDetails created = bookTitleService.create(
                command("Librarian")
        );

        BookTitleDetails updated = bookTitleService.update(
                created.id(),
                command("Updated Librarian")
        );

        assertNotNull(created.id());
        assertTrue(updated.title().startsWith("Updated Librarian"));

        bookTitleService.deactivate(created.id());

        assertFalse(
                bookTitleService.findById(created.id()).active()
        );

        entityManager.flush();
        entityManager.clear();

        bookTitleService.delete(created.id());

        assertFalse(
                bookTitleRepository.existsById(created.id())
        );
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void administratorCanManageBookTitles() {
        BookTitleDetails created = bookTitleService.create(
                command("Administrator")
        );

        assertNotNull(created.id());

        entityManager.flush();
        entityManager.clear();

        bookTitleService.delete(created.id());

        assertFalse(
                bookTitleRepository.existsById(created.id())
        );
    }

    @Test
    void anonymousUserCanReadBookDetailsAndSearch() {
        BookTitle title = bookTitleRepository.saveAndFlush(
                new BookTitle(
                        "Public Test " + UUID.randomUUID(),
                        "Test Author"
                )
        );

        assertEquals(
                title.getId(),
                bookTitleService.findById(title.getId()).id()
        );

        assertNotNull(bookTitleService.search(
                new BookCatalogSearchCriteria(
                        title.getTitle(),
                        null,
                        true,
                        0,
                        10,
                        "title",
                        true
                )
        ));
    }

    @Test
    @WithMockUser(roles = "MEMBER")
    void memberCanReadBookDetails() {
        BookTitle title = bookTitleRepository.saveAndFlush(
                new BookTitle(
                        "Member Read Test " + UUID.randomUUID(),
                        "Test Author"
                )
        );

        assertEquals(
                title.getId(),
                bookTitleService.findById(title.getId()).id()
        );
    }

    private BookTitleCommand command(String prefix) {
        Category category = categoryRepository
                .findByCode("FICTION")
                .orElseThrow();

        return new BookTitleCommand(
                prefix + " Test " + UUID.randomUUID(),
                "Test Author",
                null,
                null,
                2020,
                null,
                List.of(category.getId()),
                category.getId()
        );
    }
}
