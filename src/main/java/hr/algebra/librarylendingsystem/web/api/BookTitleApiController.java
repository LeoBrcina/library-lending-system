package hr.algebra.librarylendingsystem.web.api;

import hr.algebra.librarylendingsystem.service.BookTitleService;
import hr.algebra.librarylendingsystem.service.dto.BookCatalogSearchCriteria;
import hr.algebra.librarylendingsystem.service.dto.BookTitleDetails;
import hr.algebra.librarylendingsystem.service.exception.InvalidBookTitleException;
import hr.algebra.librarylendingsystem.web.api.dto.BookTitleCreateRequest;
import hr.algebra.librarylendingsystem.web.api.dto.BookTitleDetailsResponse;
import hr.algebra.librarylendingsystem.web.api.dto.BookTitlePageResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.net.URI;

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

    @PostMapping(
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    public ResponseEntity<BookTitleDetailsResponse> create(
            @Valid @RequestBody BookTitleCreateRequest request
    ) {
        BookTitleDetails created = bookTitleService.create(
                request.toCommand()
        );

        URI location = URI.create(
                "/api/v1/book-titles/" + created.id()
        );

        return ResponseEntity
                .created(location)
                .body(BookTitleDetailsResponse.from(created));
    }

    @PutMapping(
            value = "/{id}",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    public BookTitleDetailsResponse update(
            @PathVariable Long id,
            @Valid @RequestBody BookTitleCreateRequest request
    ) {
        BookTitleDetails updated = bookTitleService.update(
                id,
                request.toCommand()
        );

        return BookTitleDetailsResponse.from(updated);
    }

    @PostMapping("/{id}/deactivate")
    public ResponseEntity<Void> deactivate(
            @PathVariable Long id
    ) {
        try {
            bookTitleService.deactivate(id);
        } catch (InvalidBookTitleException exception) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    exception.getMessage(),
                    exception
            );
        }

        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(
            @PathVariable Long id
    ) {
        try {
            bookTitleService.delete(id);
        } catch (InvalidBookTitleException exception) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    exception.getMessage(),
                    exception
            );
        }

        return ResponseEntity.noContent().build();
    }
}
