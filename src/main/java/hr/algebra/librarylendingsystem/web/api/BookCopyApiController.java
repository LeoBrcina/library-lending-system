package hr.algebra.librarylendingsystem.web.api;

import hr.algebra.librarylendingsystem.service.BookCopyService;
import hr.algebra.librarylendingsystem.web.api.dto.BookCopyResponse;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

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
}
