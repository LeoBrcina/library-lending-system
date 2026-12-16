package hr.algebra.librarylendingsystem.web.api;

import hr.algebra.librarylendingsystem.service.BookTitleService;
import hr.algebra.librarylendingsystem.service.dto.BookCatalogSearchCriteria;
import hr.algebra.librarylendingsystem.web.api.dto.BookTitleDetailsResponse;
import hr.algebra.librarylendingsystem.web.api.dto.BookTitlePageResponse;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/book-titles")
public class BookTitleApiController {

    private final BookTitleService bookTitleService;

    public BookTitleApiController(
            BookTitleService bookTitleService
    ) {
        this.bookTitleService = bookTitleService;
    }

    @GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    public BookTitlePageResponse search(
            @RequestParam(defaultValue = "") String searchText,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) Boolean active,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "title") String sortBy,
            @RequestParam(defaultValue = "true") boolean ascending
    ) {
        BookCatalogSearchCriteria criteria =
                new BookCatalogSearchCriteria(
                        searchText,
                        categoryId,
                        active,
                        page,
                        size,
                        sortBy,
                        ascending
                );

        return BookTitlePageResponse.from(
                bookTitleService.search(criteria)
        );
    }

    @GetMapping(
            value = "/{id}",
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    public BookTitleDetailsResponse findById(
            @PathVariable Long id
    ) {
        return BookTitleDetailsResponse.from(
                bookTitleService.findById(id)
        );
    }
}
