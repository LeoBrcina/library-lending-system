package hr.algebra.librarylendingsystem;

import hr.algebra.librarylendingsystem.service.PaginationSupport;
import hr.algebra.librarylendingsystem.service.dto.PaginationCriteria;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PaginationSupportTests {

    private static final Set<String> ALLOWED_SORT_FIELDS =
            Set.of("id", "title", "authors");

    @Test
    void createsDefaultPaginationWithStableOrdering() {
        PageRequest result = PaginationSupport.sortable(
                new PaginationCriteria(0, 10, "title", true),
                ALLOWED_SORT_FIELDS,
                "title"
        );

        assertEquals(0, result.getPageNumber());
        assertEquals(10, result.getPageSize());

        assertEquals(
                Sort.by("title").ascending()
                        .and(Sort.by("id").ascending()),
                result.getSort()
        );
    }

    @Test
    void createsDescendingPrimarySortWithAscendingTieBreaker() {
        PageRequest result = PaginationSupport.sortable(
                new PaginationCriteria(2, 20, "authors", false),
                ALLOWED_SORT_FIELDS,
                "title"
        );

        assertEquals(2, result.getPageNumber());
        assertEquals(20, result.getPageSize());
        assertEquals(40L, result.getOffset());

        assertEquals(
                Sort.by("authors").descending()
                        .and(Sort.by("id").ascending()),
                result.getSort()
        );
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "   "})
    void missingSortFieldUsesDefault(String sortBy) {
        PageRequest result = PaginationSupport.sortable(
                new PaginationCriteria(0, 10, sortBy, true),
                ALLOWED_SORT_FIELDS,
                "title"
        );

        assertEquals(
                Sort.by("title").ascending()
                        .and(Sort.by("id").ascending()),
                result.getSort()
        );
    }

    @Test
    void explicitIdSortDoesNotAddDuplicateTieBreaker() {
        PageRequest result = PaginationSupport.sortable(
                new PaginationCriteria(0, 10, "id", false),
                ALLOWED_SORT_FIELDS,
                "title"
        );

        assertEquals(
                Sort.by("id").descending(),
                result.getSort()
        );
    }

    @Test
    void rejectsNullCriteria() {
        assertThrows(
                IllegalArgumentException.class,
                () -> PaginationSupport.sortable(
                        null,
                        ALLOWED_SORT_FIELDS,
                        "title"
                )
        );
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, -10, Integer.MIN_VALUE})
    void rejectsNegativePageNumbers(int page) {
        assertThrows(
                IllegalArgumentException.class,
                () -> PaginationSupport.sortable(
                        new PaginationCriteria(
                                page, 10, "title", true
                        ),
                        ALLOWED_SORT_FIELDS,
                        "title"
                )
        );
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, 0, 101, 1000})
    void rejectsInvalidPageSizes(int size) {
        assertThrows(
                IllegalArgumentException.class,
                () -> PaginationSupport.sortable(
                        new PaginationCriteria(
                                0, size, "title", true
                        ),
                        ALLOWED_SORT_FIELDS,
                        "title"
                )
        );
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 10, 100})
    void acceptsValidPageSizes(int size) {
        PageRequest result = PaginationSupport.sortable(
                new PaginationCriteria(0, size, "title", true),
                ALLOWED_SORT_FIELDS,
                "title"
        );

        assertEquals(size, result.getPageSize());
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "unknown",
            "passwordHash",
            "member.email",
            "TITLE",
            "title DESC"
    })
    void rejectsUnsupportedSortFields(String sortBy) {
        assertThrows(
                IllegalArgumentException.class,
                () -> PaginationSupport.sortable(
                        new PaginationCriteria(
                                0, 10, sortBy, true
                        ),
                        ALLOWED_SORT_FIELDS,
                        "title"
                )
        );
    }

    @Test
    void rejectsDefaultSortFieldOutsideWhitelist() {
        assertThrows(
                IllegalArgumentException.class,
                () -> PaginationSupport.sortable(
                        new PaginationCriteria(
                                0, 10, null, true
                        ),
                        ALLOWED_SORT_FIELDS,
                        "unknown"
                )
        );
    }

    @Test
    void rejectsOffsetBeyondSupportedRange() {
        assertThrows(
                IllegalArgumentException.class,
                () -> PaginationSupport.sortable(
                        new PaginationCriteria(
                                Integer.MAX_VALUE,
                                100,
                                "title",
                                true
                        ),
                        ALLOWED_SORT_FIELDS,
                        "title"
                )
        );
    }

    @Test
    void acceptsMaximumSupportedOffset() {
        PageRequest result = PaginationSupport.sortable(
                new PaginationCriteria(
                        Integer.MAX_VALUE,
                        1,
                        "title",
                        true
                ),
                ALLOWED_SORT_FIELDS,
                "title"
        );

        assertEquals(
                (long) Integer.MAX_VALUE,
                result.getOffset()
        );
    }

    @Test
    void fixedPaginationPreservesFifoOrdering() {
        Sort expected = Sort.by("submittedAt").ascending()
                .and(Sort.by("id").ascending());

        PageRequest result = PaginationSupport.fixed(
                0,
                10,
                expected
        );

        assertEquals(expected, result.getSort());
    }

    @Test
    void fixedPaginationPreservesDescendingHistoryOrdering() {
        Sort expected = Sort.by("createdAt").descending()
                .and(Sort.by("id").descending());

        PageRequest result = PaginationSupport.fixed(
                1,
                20,
                expected
        );

        assertEquals(1, result.getPageNumber());
        assertEquals(20, result.getPageSize());
        assertEquals(expected, result.getSort());
    }

    @Test
    void fixedPaginationAddsMissingIdTieBreaker() {
        PageRequest result = PaginationSupport.fixed(
                0,
                10,
                Sort.by("submittedAt").ascending()
        );

        assertEquals(
                Sort.by("submittedAt").ascending()
                        .and(Sort.by("id").ascending()),
                result.getSort()
        );
    }

    @Test
    void fixedPaginationRejectsUnsortedRequests() {
        assertThrows(
                IllegalArgumentException.class,
                () -> PaginationSupport.fixed(
                        0,
                        10,
                        Sort.unsorted()
                )
        );
    }

    @Test
    void fixedPaginationRejectsNegativePage() {
        assertThrows(
                IllegalArgumentException.class,
                () -> PaginationSupport.fixed(
                        -1,
                        10,
                        Sort.by("id")
                )
        );
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 101})
    void fixedPaginationRejectsInvalidPageSize(int size) {
        assertThrows(
                IllegalArgumentException.class,
                () -> PaginationSupport.fixed(
                        0,
                        size,
                        Sort.by("id")
                )
        );
    }

    @Test
    void fixedPaginationRejectsExcessiveOffset() {
        assertThrows(
                IllegalArgumentException.class,
                () -> PaginationSupport.fixed(
                        Integer.MAX_VALUE,
                        100,
                        Sort.by("id")
                )
        );
    }
}