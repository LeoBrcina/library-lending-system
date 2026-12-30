package hr.algebra.librarylendingsystem;

import hr.algebra.librarylendingsystem.domain.BookTitle;
import hr.algebra.librarylendingsystem.repository.BookCategoryRepository;
import hr.algebra.librarylendingsystem.repository.BookCopyRepository;
import hr.algebra.librarylendingsystem.repository.BookTitleRepository;
import hr.algebra.librarylendingsystem.service.BookCatalogQueryService;
import hr.algebra.librarylendingsystem.service.dto.BookCatalogItem;
import hr.algebra.librarylendingsystem.service.dto.BookCatalogSearchCriteria;
import hr.algebra.librarylendingsystem.web.api.dto.BookTitlePageResponse;
import hr.algebra.librarylendingsystem.web.api.dto.BookTitleSummaryResponse;
import hr.algebra.librarylendingsystem.web.api.dto.PageResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class BookCatalogPaginationTests {

    private BookTitleRepository bookTitleRepository;
    private BookCategoryRepository bookCategoryRepository;
    private BookCopyRepository bookCopyRepository;

    private BookCatalogQueryService service;

    @BeforeEach
    void setUp() {
        bookTitleRepository = mock(BookTitleRepository.class);
        bookCategoryRepository = mock(BookCategoryRepository.class);
        bookCopyRepository = mock(BookCopyRepository.class);

        service = new BookCatalogQueryService(
                bookTitleRepository,
                bookCategoryRepository,
                bookCopyRepository
        );
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" "})
    void missingSortFieldUsesTitleAndIdOrdering(String sortBy) {
        returnEmptyRepositoryPage();

        service.search(
                criteria(0, 10, sortBy, true)
        );

        verify(bookTitleRepository).findAll(
                anySpecification(),
                argThat((Pageable pageable) ->
                        pageable.getPageNumber() == 0
                                && pageable.getPageSize() == 10
                                && pageable.getSort().equals(
                                Sort.by("title").ascending()
                                        .and(Sort.by("id").ascending())
                        )
                )
        );
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "title",
            "authors",
            "isbn",
            "publicationYear"
    })
    void allowedDescendingSortRetainsAscendingIdTieBreaker(
            String sortBy
    ) {
        returnEmptyRepositoryPage();

        service.search(
                criteria(2, 20, sortBy, false)
        );

        verify(bookTitleRepository).findAll(
                anySpecification(),
                argThat((Pageable pageable) ->
                        pageable.getPageNumber() == 2
                                && pageable.getPageSize() == 20
                                && pageable.getSort().equals(
                                Sort.by(sortBy).descending()
                                        .and(Sort.by("id").ascending())
                        )
                )
        );
    }

    @Test
    void explicitIdSortIsNotDuplicated() {
        returnEmptyRepositoryPage();

        service.search(
                criteria(0, 10, "id", false)
        );

        verify(bookTitleRepository).findAll(
                anySpecification(),
                argThat((Pageable pageable) ->
                        pageable.getSort().equals(
                                Sort.by("id").descending()
                        )
                )
        );
    }

    @Test
    void excessivePageOffsetIsRejectedBeforeRepositoryAccess() {
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> service.search(
                        criteria(
                                Integer.MAX_VALUE,
                                100,
                                "title",
                                true
                        )
                )
        );

        assertEquals(
                "Page offset exceeds the supported range.",
                exception.getMessage()
        );

        verifyNoInteractions(
                bookTitleRepository,
                bookCategoryRepository,
                bookCopyRepository
        );
    }

    @Test
    void unsupportedSortIsRejectedBeforeRepositoryAccess() {
        assertThrows(
                IllegalArgumentException.class,
                () -> service.search(
                        criteria(
                                0,
                                10,
                                "unknown",
                                true
                        )
                )
        );

        verifyNoInteractions(
                bookTitleRepository,
                bookCategoryRepository,
                bookCopyRepository
        );
    }

    @Test
    void invalidCategoryIsRejectedBeforeRepositoryAccess() {
        assertThrows(
                IllegalArgumentException.class,
                () -> service.search(
                        new BookCatalogSearchCriteria(
                                "",
                                0L,
                                true,
                                0,
                                10,
                                "title",
                                true
                        )
                )
        );

        verifyNoInteractions(
                bookTitleRepository,
                bookCategoryRepository,
                bookCopyRepository
        );
    }

    @Test
    void pageBeyondAvailableResultsPreservesTotalCount() {
        PageRequest request = PageRequest.of(
                5,
                10,
                Sort.by("title").ascending()
                        .and(Sort.by("id").ascending())
        );

        when(bookTitleRepository.findAll(
                anySpecification(),
                any(Pageable.class)
        )).thenReturn(
                new PageImpl<BookTitle>(
                        List.of(),
                        request,
                        23
                )
        );

        Page<BookCatalogItem> result = service.search(
                criteria(5, 10, "title", true)
        );

        assertTrue(result.isEmpty());
        assertEquals(5, result.getNumber());
        assertEquals(10, result.getSize());
        assertEquals(23L, result.getTotalElements());
        assertEquals(3, result.getTotalPages());
        assertFalse(result.isFirst());
        assertTrue(result.isLast());

        verifyNoInteractions(
                bookCategoryRepository,
                bookCopyRepository
        );
    }

    @Test
    void bookTitleResponsePreservesGenericPageContract() {
        BookCatalogItem item = new BookCatalogItem(
                42L,
                "Clean Code",
                "Robert C. Martin",
                "9780132350884",
                true,
                List.of(),
                4L,
                3L
        );

        Page<BookCatalogItem> source = new PageImpl<>(
                List.of(item),
                PageRequest.of(1, 1),
                5
        );

        PageResponse<BookTitleSummaryResponse> expected =
                PageResponse.from(
                        source,
                        BookTitleSummaryResponse::from
                );

        BookTitlePageResponse actual =
                BookTitlePageResponse.from(source);

        assertEquals(expected.content(), actual.content());
        assertEquals(expected.page(), actual.page());
        assertEquals(expected.size(), actual.size());
        assertEquals(
                expected.totalElements(),
                actual.totalElements()
        );
        assertEquals(
                expected.totalPages(),
                actual.totalPages()
        );
        assertEquals(expected.first(), actual.first());
        assertEquals(expected.last(), actual.last());
    }

    @Test
    void bookTitleResponsePreservesEmptyPageMetadata() {
        BookTitlePageResponse response =
                BookTitlePageResponse.from(
                        Page.empty(PageRequest.of(0, 10))
                );

        assertTrue(response.content().isEmpty());
        assertEquals(0, response.page());
        assertEquals(10, response.size());
        assertEquals(0L, response.totalElements());
        assertEquals(0, response.totalPages());
        assertTrue(response.first());
        assertTrue(response.last());
    }

    private void returnEmptyRepositoryPage() {
        when(bookTitleRepository.findAll(
                anySpecification(),
                any(Pageable.class)
        )).thenAnswer(invocation -> {
            Pageable pageable = invocation.getArgument(1);
            return Page.<BookTitle>empty(pageable);
        });
    }

    private Specification<BookTitle> anySpecification() {
        return any();
    }

    private BookCatalogSearchCriteria criteria(
            int page,
            int size,
            String sortBy,
            boolean ascending
    ) {
        return new BookCatalogSearchCriteria(
                "",
                null,
                true,
                page,
                size,
                sortBy,
                ascending
        );
    }
}