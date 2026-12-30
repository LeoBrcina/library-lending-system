package hr.algebra.librarylendingsystem;

import hr.algebra.librarylendingsystem.domain.BookCopy;
import hr.algebra.librarylendingsystem.domain.BookTitle;
import hr.algebra.librarylendingsystem.repository.BookCopyRepository;
import hr.algebra.librarylendingsystem.repository.BookTitleRepository;
import hr.algebra.librarylendingsystem.service.BookCopyService;
import hr.algebra.librarylendingsystem.service.dto.BookCopyDetails;
import hr.algebra.librarylendingsystem.service.dto.PaginationCriteria;
import hr.algebra.librarylendingsystem.service.exception.BookTitleNotFoundException;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@Transactional
class BookCopyPaginationIntegrationTests {

    @Autowired
    private BookCopyService bookCopyService;

    @Autowired
    private BookCopyRepository bookCopyRepository;

    @Autowired
    private BookTitleRepository bookTitleRepository;

    @Autowired
    private EntityManager entityManager;

    private Long titleId;
    private Long otherTitleId;

    private Long copyAId;
    private Long copyBId;
    private Long copyCId;

    @BeforeEach
    void setUp() {
        String marker = "COPY-PAGE-" + UUID.randomUUID();

        BookTitle title = createTitle(marker);
        BookTitle otherTitle = createTitle(marker + "-OTHER");

        titleId = title.getId();
        otherTitleId = otherTitle.getId();

        BookCopy copyC = createCopy(
                title,
                marker + "-C",
                "FAIR",
                "AVAILABLE",
                LocalDate.of(2026, 1, 10)
        );

        BookCopy copyA = createCopy(
                title,
                marker + "-A",
                "GOOD",
                "AVAILABLE",
                LocalDate.of(2026, 2, 10)
        );

        BookCopy copyB = createCopy(
                title,
                marker + "-B",
                "POOR",
                "MAINTENANCE",
                null
        );

        copyAId = copyA.getId();
        copyBId = copyB.getId();
        copyCId = copyC.getId();

        createCopy(
                otherTitle,
                marker + "-OTHER-A",
                "GOOD",
                "AVAILABLE",
                null
        );

        entityManager.flush();
        entityManager.clear();
    }

    @Test
    void anonymousUserCanReadPaginatedCopies() {
        Page<BookCopyDetails> result = search(
                0, 10, "inventoryCode", true
        );

        assertEquals(
                List.of(copyAId, copyBId, copyCId),
                ids(result)
        );

        assertEquals(3L, result.getTotalElements());
        assertEquals(1, result.getTotalPages());
        assertTrue(result.isFirst());
        assertTrue(result.isLast());
    }

    @Test
    @WithMockUser(roles = "MEMBER")
    void memberCanReadPaginatedCopies() {
        Page<BookCopyDetails> result = search(
                0, 2, "inventoryCode", true
        );

        assertEquals(
                List.of(copyAId, copyBId),
                ids(result)
        );

        assertEquals(3L, result.getTotalElements());
    }

    @Test
    void firstPageContainsOnlyRequestedNumberOfCopies() {
        Page<BookCopyDetails> result = search(
                0, 2, "inventoryCode", true
        );

        assertEquals(
                List.of(copyAId, copyBId),
                ids(result)
        );

        assertEquals(0, result.getNumber());
        assertEquals(2, result.getSize());
        assertEquals(2, result.getNumberOfElements());
        assertEquals(3L, result.getTotalElements());
        assertEquals(2, result.getTotalPages());
        assertTrue(result.isFirst());
        assertFalse(result.isLast());
    }

    @Test
    void secondPageContainsRemainingCopies() {
        Page<BookCopyDetails> result = search(
                1, 2, "inventoryCode", true
        );

        assertEquals(
                List.of(copyCId),
                ids(result)
        );

        assertEquals(1, result.getNumber());
        assertEquals(2, result.getSize());
        assertEquals(1, result.getNumberOfElements());
        assertEquals(3L, result.getTotalElements());
        assertEquals(2, result.getTotalPages());
        assertFalse(result.isFirst());
        assertTrue(result.isLast());
    }

    @Test
    void pageBeyondAvailableCopiesPreservesParentTotal() {
        Page<BookCopyDetails> result = search(
                20, 2, "inventoryCode", true
        );

        assertTrue(result.isEmpty());
        assertEquals(20, result.getNumber());
        assertEquals(3L, result.getTotalElements());
        assertEquals(2, result.getTotalPages());
        assertTrue(result.isLast());
    }

    @Test
    void copiesAndTotalsAreScopedToRequestedTitle() {
        Page<BookCopyDetails> firstTitle = search(
                0, 10, "inventoryCode", true
        );

        Page<BookCopyDetails> otherTitle =
                bookCopyService.findByBookTitleId(
                        otherTitleId,
                        new PaginationCriteria(
                                0, 10, "inventoryCode", true
                        )
                );

        assertEquals(3L, firstTitle.getTotalElements());
        assertEquals(1L, otherTitle.getTotalElements());

        assertTrue(
                firstTitle.getContent().stream()
                        .allMatch(copy ->
                                titleId.equals(copy.bookTitleId())
                        )
        );

        assertTrue(
                otherTitle.getContent().stream()
                        .allMatch(copy ->
                                otherTitleId.equals(copy.bookTitleId())
                        )
        );
    }

    @Test
    void existingTitleWithoutCopiesReturnsEmptyPage() {
        BookTitle emptyTitle = createTitle(
                "EMPTY-" + UUID.randomUUID()
        );

        Page<BookCopyDetails> result =
                bookCopyService.findByBookTitleId(
                        emptyTitle.getId(),
                        new PaginationCriteria(
                                0, 10, "inventoryCode", true
                        )
                );

        assertTrue(result.isEmpty());
        assertEquals(0L, result.getTotalElements());
        assertEquals(0, result.getTotalPages());
        assertTrue(result.isFirst());
        assertTrue(result.isLast());
    }

    @Test
    void missingTitleIsRejected() {
        assertThrows(
                BookTitleNotFoundException.class,
                () -> bookCopyService.findByBookTitleId(
                        Long.MAX_VALUE,
                        new PaginationCriteria(
                                0, 10, "inventoryCode", true
                        )
                )
        );
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" "})
    void missingSortFieldDefaultsToInventoryCode(String sortBy) {
        Page<BookCopyDetails> result = search(
                0, 10, sortBy, true
        );

        assertEquals(
                List.of(copyAId, copyBId, copyCId),
                ids(result)
        );
    }

    @Test
    void inventoryCodeCanBeSortedDescending() {
        Page<BookCopyDetails> result = search(
                0, 10, "inventoryCode", false
        );

        assertEquals(
                List.of(copyCId, copyBId, copyAId),
                ids(result)
        );
    }

    @Test
    void explicitIdSortingCanBeDescending() {
        Page<BookCopyDetails> result = search(
                0, 10, "id", false
        );

        assertEquals(
                List.of(copyBId, copyAId, copyCId),
                ids(result)
        );
    }

    @Test
    void conditionCanBeSortedAlphabetically() {
        Page<BookCopyDetails> result = search(
                0, 10, "copyCondition", true
        );

        assertEquals(
                List.of(copyCId, copyAId, copyBId),
                ids(result)
        );
    }

    @Test
    void statusSortingUsesIdForEqualValues() {
        Page<BookCopyDetails> result = search(
                0, 10, "status", true
        );

        assertEquals(
                List.of(copyCId, copyAId, copyBId),
                ids(result)
        );
    }

    @Test
    void descendingStatusRetainsAscendingIdTieBreaker() {
        Page<BookCopyDetails> result = search(
                0, 10, "status", false
        );

        assertEquals(
                List.of(copyBId, copyCId, copyAId),
                ids(result)
        );
    }

    @Test
    void ascendingAcquisitionDatePlacesNullLast() {
        Page<BookCopyDetails> result = search(
                0, 10, "acquiredAt", true
        );

        assertEquals(
                List.of(copyCId, copyAId, copyBId),
                ids(result)
        );
    }

    @Test
    void descendingAcquisitionDatePlacesNullFirst() {
        Page<BookCopyDetails> result = search(
                0, 10, "acquiredAt", false
        );

        assertEquals(
                List.of(copyBId, copyAId, copyCId),
                ids(result)
        );
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "unknown",
            "bookTitle.title",
            "bookTitle",
            "acquisitionDate",
            "inventoryCode DESC"
    })
    void unsupportedSortFieldsAreRejected(String sortBy) {
        assertThrows(
                IllegalArgumentException.class,
                () -> search(0, 10, sortBy, true)
        );
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, 0, 101})
    void invalidPageSizesAreRejected(int size) {
        assertThrows(
                IllegalArgumentException.class,
                () -> search(
                        0, size, "inventoryCode", true
                )
        );
    }

    @Test
    void negativePageIsRejected() {
        assertThrows(
                IllegalArgumentException.class,
                () -> search(
                        -1, 10, "inventoryCode", true
                )
        );
    }

    @Test
    void excessiveOffsetIsRejected() {
        assertThrows(
                IllegalArgumentException.class,
                () -> search(
                        Integer.MAX_VALUE,
                        100,
                        "inventoryCode",
                        true
                )
        );
    }

    @Test
    void nullPaginationCriteriaIsRejected() {
        assertThrows(
                IllegalArgumentException.class,
                () -> bookCopyService.findByBookTitleId(
                        titleId,
                        null
                )
        );
    }

    @Test
    void existingUnpaginatedMethodRemainsAvailable() {
        List<BookCopyDetails> result =
                bookCopyService.findByBookTitleId(titleId);

        assertEquals(
                List.of(copyAId, copyBId, copyCId),
                result.stream()
                        .map(BookCopyDetails::id)
                        .toList()
        );
    }

    private Page<BookCopyDetails> search(
            int page,
            int size,
            String sortBy,
            boolean ascending
    ) {
        return bookCopyService.findByBookTitleId(
                titleId,
                new PaginationCriteria(
                        page,
                        size,
                        sortBy,
                        ascending
                )
        );
    }

    private List<Long> ids(Page<BookCopyDetails> result) {
        return result.getContent()
                .stream()
                .map(BookCopyDetails::id)
                .toList();
    }

    private BookTitle createTitle(String marker) {
        return bookTitleRepository.saveAndFlush(
                new BookTitle(
                        marker,
                        "Pagination Test Author"
                )
        );
    }

    private BookCopy createCopy(
            BookTitle title,
            String inventoryCode,
            String condition,
            String status,
            LocalDate acquiredAt
    ) {
        BookCopy copy = new BookCopy(
                inventoryCode,
                condition,
                status
        );

        copy.setAcquiredAt(acquiredAt);
        title.addCopy(copy);

        return bookCopyRepository.saveAndFlush(copy);
    }
}