package hr.algebra.librarylendingsystem.web.api;

import hr.algebra.librarylendingsystem.service.BookTitleService;
import hr.algebra.librarylendingsystem.service.dto.BookCatalogSearchCriteria;
import hr.algebra.librarylendingsystem.service.dto.BookTitleDetails;
import hr.algebra.librarylendingsystem.service.exception.InvalidBookTitleException;
import hr.algebra.librarylendingsystem.web.api.dto.BookTitleCreateRequest;
import hr.algebra.librarylendingsystem.web.api.dto.BookTitleDetailsResponse;
import hr.algebra.librarylendingsystem.web.api.dto.BookTitlePageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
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

@Tag(
        name = "Book Titles",
        description = "Public catalog search and staff-managed Book Title lifecycle"
)
@RestController
@RequestMapping("/api/v1/book-titles")
public class BookTitleApiController {

    private final BookTitleService bookTitleService;

    public BookTitleApiController(
            BookTitleService bookTitleService
    ) {
        this.bookTitleService = bookTitleService;
    }

    @Operation(
            operationId = "searchBookTitles",
            summary = "Search Book Titles",
            description = """
                    Public paginated catalog search with optional text,
                    category and active-status filters.

                    Allowed sortBy fields: id, title, authors, isbn
                    and publicationYear.

                    Page indices begin at zero. Page size must be
                    between 1 and 100.
                    """
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Paginated search results",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(
                                    implementation = BookTitlePageResponse.class
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Invalid paging, sorting or filter parameters",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(
                                    implementation = ProblemDetail.class
                            )
                    )
            )
    })
    @GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    public BookTitlePageResponse search(
            @Parameter(
                    description = "Optional text to search for",
                    example = "Java"
            )
            @RequestParam(defaultValue = "") String searchText,

            @Parameter(
                    description = "Optional positive category identifier",
                    example = "5"
            )
            @RequestParam(required = false) Long categoryId,

            @Parameter(
                    description = "Filter by active or inactive Book Titles"
            )
            @RequestParam(required = false) Boolean active,

            @Parameter(
                    description = "Zero-based page number",
                    example = "0"
            )
            @RequestParam(defaultValue = "0") int page,

            @Parameter(
                    description = "Page size, from 1 through 100",
                    example = "10"
            )
            @RequestParam(defaultValue = "10") int size,

            @Parameter(
                    description = "Allowed field used to sort results",
                    schema = @Schema(
                            allowableValues = {
                                    "id",
                                    "title",
                                    "authors",
                                    "isbn",
                                    "publicationYear"
                            }
                    )
            )
            @RequestParam(defaultValue = "title") String sortBy,

            @Parameter(
                    description = "True for ascending, false for descending"
            )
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

    @Operation(
            operationId = "getBookTitle",
            summary = "Get Book Title details",
            description = """
                    Public retrieval of Book Title metadata and categories.
                    Inactive Book Titles remain readable.
                    """
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Book Title details",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(
                                    implementation = BookTitleDetailsResponse.class
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Malformed Book Title identifier",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Book Title not found",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)
                    )
            )
    })
    @GetMapping(
            value = "/{id}",
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    public BookTitleDetailsResponse findById(
            @Parameter(description = "Book Title identifier", example = "42")
            @PathVariable Long id
    ) {
        return BookTitleDetailsResponse.from(
                bookTitleService.findById(id)
        );
    }

    @Operation(
            operationId = "createBookTitle",
            summary = "Create a Book Title",
            description = """
                    Creates a Book Title with its selected categories.

                    Requires LIBRARIAN or ADMIN role, an authenticated
                    browser session and a valid CSRF header.
                    """,
            security = @SecurityRequirement(name = "sessionCookie"),
            parameters = @Parameter(
                    name = "X-CSRF-TOKEN",
                    in = ParameterIn.HEADER,
                    required = true,
                    description = "CSRF token from the authenticated session"
            )
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "201",
                    description = "Book Title created",
                    headers = @Header(
                            name = "Location",
                            description = "URI of the newly created Book Title"
                    ),
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(
                                    implementation = BookTitleDetailsResponse.class
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Invalid Book Title metadata or categories",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "302",
                    description = "Unauthenticated request redirected to login"
            ),
            @ApiResponse(
                    responseCode = "403",
                    description = "Insufficient role or invalid/missing CSRF token",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(
                                    implementation = ProblemDetail.class
                            )
                    )
            )
    })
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

    @Operation(
            operationId = "updateBookTitle",
            summary = "Update a Book Title",
            description = """
                    Replaces editable Book Title metadata and synchronizes
                    its categories using the submitted request.

                    Requires LIBRARIAN or ADMIN and a valid CSRF token.
                    """,
            security = @SecurityRequirement(name = "sessionCookie"),
            parameters = @Parameter(
                    name = "X-CSRF-TOKEN",
                    in = ParameterIn.HEADER,
                    required = true,
                    description = "CSRF token from the authenticated session"
            )
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Updated Book Title details",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(
                                    implementation = BookTitleDetailsResponse.class
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Invalid identifier or request data",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Book Title not found",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "302",
                    description = "Unauthenticated request redirected to login"
            ),
            @ApiResponse(
                    responseCode = "403",
                    description = "Insufficient role or invalid/missing CSRF token",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(
                                    implementation = ProblemDetail.class
                            )
                    )
            )
    })
    @PutMapping(
            value = "/{id}",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    public BookTitleDetailsResponse update(
            @Parameter(description = "Book Title identifier", example = "42")
            @PathVariable Long id,
            @Valid @RequestBody BookTitleCreateRequest request
    ) {
        BookTitleDetails updated = bookTitleService.update(
                id,
                request.toCommand()
        );

        return BookTitleDetailsResponse.from(updated);
    }

    @Operation(
            operationId = "deactivateBookTitle",
            summary = "Deactivate a Book Title",
            description = """
                    Marks a Book Title inactive without removing history.

                    Deactivation is rejected if the title has active
                    loans, active reservations or copies in circulation.

                    Requires LIBRARIAN or ADMIN and a valid CSRF token.
                    """,
            security = @SecurityRequirement(name = "sessionCookie"),
            parameters = @Parameter(
                    name = "X-CSRF-TOKEN",
                    in = ParameterIn.HEADER,
                    required = true,
                    description = "CSRF token from the authenticated session"
            )
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "204",
                    description = "Book Title deactivated",
                    content = @Content
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Malformed Book Title identifier",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Book Title not found",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "409",
                    description = "Already inactive or active circulation prevents deactivation",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "302",
                    description = "Unauthenticated request redirected to login"
            ),
            @ApiResponse(
                    responseCode = "403",
                    description = "Insufficient role or invalid/missing CSRF token",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(
                                    implementation = ProblemDetail.class
                            )
                    )
            )
    })
    @PostMapping("/{id}/deactivate")
    public ResponseEntity<Void> deactivate(
            @Parameter(description = "Book Title identifier", example = "42")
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

    @Operation(
            operationId = "deleteBookTitle",
            summary = "Permanently delete a Book Title",
            description = """
                    Permanently deletes a Book Title only when it has
                    no Physical Copies and no reservation history.

                    Deactivate the Book Title instead when permanent
                    deletion is prohibited.

                    Requires LIBRARIAN or ADMIN and a valid CSRF token.
                    """,
            security = @SecurityRequirement(name = "sessionCookie"),
            parameters = @Parameter(
                    name = "X-CSRF-TOKEN",
                    in = ParameterIn.HEADER,
                    required = true,
                    description = "CSRF token from the authenticated session"
            )
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "204",
                    description = "Book Title permanently deleted",
                    content = @Content
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Malformed Book Title identifier",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Book Title not found",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "409",
                    description = "Copies or reservation history prevent deletion",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "302",
                    description = "Unauthenticated request redirected to login"
            ),
            @ApiResponse(
                    responseCode = "403",
                    description = "Insufficient role or invalid/missing CSRF token",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(
                                    implementation = ProblemDetail.class
                            )
                    )
            )
    })
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(
            @Parameter(description = "Book Title identifier", example = "42")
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
