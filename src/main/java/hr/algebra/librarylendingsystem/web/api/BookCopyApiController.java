package hr.algebra.librarylendingsystem.web.api;

import hr.algebra.librarylendingsystem.service.BookCopyService;
import hr.algebra.librarylendingsystem.service.dto.BookCopyDetails;
import hr.algebra.librarylendingsystem.service.exception.InvalidBookCopyException;
import hr.algebra.librarylendingsystem.web.api.dto.BookCopyCreateRequest;
import hr.algebra.librarylendingsystem.web.api.dto.BookCopyResponse;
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
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/v1/book-titles/{bookTitleId}/copies")
public class BookCopyApiController {

    private final BookCopyService bookCopyService;

    public BookCopyApiController(
            BookCopyService bookCopyService
    ) {
        this.bookCopyService = bookCopyService;
    }

    @GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    public List<BookCopyResponse> findAll(
            @PathVariable Long bookTitleId
    ) {
        return bookCopyService.findByBookTitleId(bookTitleId)
                .stream()
                .map(BookCopyResponse::from)
                .toList();
    }

    @GetMapping(
            value = "/{copyId}",
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    public BookCopyResponse findById(
            @PathVariable Long bookTitleId,
            @PathVariable Long copyId
    ) {
        return BookCopyResponse.from(
                bookCopyService.findById(bookTitleId, copyId)
        );
    }

    @PostMapping(
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    public ResponseEntity<BookCopyResponse> create(
            @PathVariable Long bookTitleId,
            @Valid @RequestBody BookCopyCreateRequest request
    ) {
        BookCopyDetails created = bookCopyService.create(
                bookTitleId,
                request.toCommand()
        );

        URI location = URI.create(
                "/api/v1/book-titles/"
                        + created.bookTitleId()
                        + "/copies/"
                        + created.id()
        );

        return ResponseEntity
                .created(location)
                .body(BookCopyResponse.from(created));
    }

    @PutMapping(
            value = "/{copyId}",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    public BookCopyResponse update(
            @PathVariable Long bookTitleId,
            @PathVariable Long copyId,
            @Valid @RequestBody BookCopyCreateRequest request
    ) {
        BookCopyDetails updated = bookCopyService.update(
                bookTitleId,
                copyId,
                request.toCommand()
        );

        return BookCopyResponse.from(updated);
    }

    @PostMapping(
            value = "/{copyId}/release",
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    public BookCopyResponse releaseFromMaintenance(
            @PathVariable Long bookTitleId,
            @PathVariable Long copyId
    ) {
        try {
            return BookCopyResponse.from(
                    bookCopyService.releaseFromMaintenance(
                            bookTitleId,
                            copyId
                    )
            );
        } catch (InvalidBookCopyException exception) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    exception.getMessage(),
                    exception
            );
        }
    }

    @PostMapping(
            value = "/{copyId}/withdraw",
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    public BookCopyResponse withdraw(
            @PathVariable Long bookTitleId,
            @PathVariable Long copyId
    ) {
        try {
            return BookCopyResponse.from(
                    bookCopyService.withdraw(
                            bookTitleId,
                            copyId
                    )
            );
        } catch (InvalidBookCopyException exception) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    exception.getMessage(),
                    exception
            );
        }
    }

    @DeleteMapping("/{copyId}")
    public ResponseEntity<Void> delete(
            @PathVariable Long bookTitleId,
            @PathVariable Long copyId
    ) {
        try {
            bookCopyService.delete(bookTitleId, copyId);
        } catch (InvalidBookCopyException exception) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    exception.getMessage(),
                    exception
            );
        }

        return ResponseEntity.noContent().build();
    }
}
