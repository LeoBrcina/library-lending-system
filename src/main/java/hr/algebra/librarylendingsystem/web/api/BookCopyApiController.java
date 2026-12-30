package hr.algebra.librarylendingsystem.web.api;

import hr.algebra.librarylendingsystem.service.BookCopyService;
import hr.algebra.librarylendingsystem.service.dto.BookCopyDetails;
import hr.algebra.librarylendingsystem.service.dto.PaginationCriteria;
import hr.algebra.librarylendingsystem.service.exception.InvalidBookCopyException;
import hr.algebra.librarylendingsystem.web.api.dto.BookCopyCreateRequest;
import hr.algebra.librarylendingsystem.web.api.dto.BookCopyPageResponse;
import hr.algebra.librarylendingsystem.web.api.dto.BookCopyResponse;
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
        name = "Physical Copies",
        description = "Public inventory reads and staff-managed copy lifecycle"
)
@RestController
@RequestMapping("/api/v1/book-titles/{bookTitleId}/copies")
public class BookCopyApiController {

    private final BookCopyService bookCopyService;

    public BookCopyApiController(
            BookCopyService bookCopyService
    ) {
        this.bookCopyService = bookCopyService;
    }

    @Operation(
            operationId = "listBookCopies",
            summary = "List Physical Copies",
            description = """
                    Public paginated list of Physical Copies belonging
                    to the specified Book Title.

                    Page indices begin at zero. Page size must be
                    between 1 and 100.

                    Allowed sortBy fields: id, inventoryCode,
                    copyCondition, status and acquiredAt.

                    Defaults to inventoryCode ascending.
                    Equal primary sort values are ordered by ID ascending.

                    Acquisition dates use database-native null ordering:
                    nulls last when ascending and first when descending.

                    An existing title without copies returns an empty page.
                    """
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Paginated Physical Copies belonging to the Book Title",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(
                                    implementation = BookCopyPageResponse.class
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Invalid identifier, pagination or sorting parameters",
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
    @GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    public BookCopyPageResponse findAll(
            @Parameter(
                    description = "Parent Book Title identifier",
                    example = "10"
            )
            @PathVariable Long bookTitleId,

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
                            type = "string",
                            defaultValue = "inventoryCode",
                            allowableValues = {
                                    "id",
                                    "inventoryCode",
                                    "copyCondition",
                                    "status",
                                    "acquiredAt"
                            }
                    )
            )
            @RequestParam(defaultValue = "inventoryCode") String sortBy,

            @Parameter(
                    description = "True for ascending, false for descending"
            )
            @RequestParam(defaultValue = "true") boolean ascending
    ) {
        PaginationCriteria criteria = new PaginationCriteria(
                page,
                size,
                sortBy,
                ascending
        );

        return BookCopyPageResponse.from(
                bookCopyService.findByBookTitleId(
                        bookTitleId,
                        criteria
                )
        );
    }

    @Operation(
            operationId = "getBookCopy",
            summary = "Get Physical Copy details",
            description = """
                    Public retrieval of a Physical Copy.

                    The copy must belong to the requested parent
                    Book Title. A different parent produces HTTP 404.
                    """
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Physical Copy details",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(
                                    implementation = BookCopyResponse.class
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Malformed identifier",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Book Title or Physical Copy not found",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)
                    )
            )
    })
    @GetMapping(
            value = "/{copyId}",
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    public BookCopyResponse findById(
            @Parameter(description = "Parent Book Title identifier", example = "10")
            @PathVariable Long bookTitleId,

            @Parameter(description = "Physical Copy identifier", example = "21")
            @PathVariable Long copyId
    ) {
        return BookCopyResponse.from(
                bookCopyService.findById(bookTitleId, copyId)
        );
    }

    @Operation(
            operationId = "createBookCopy",
            summary = "Create a Physical Copy",
            description = """
                    Adds a new Physical Copy to an active Book Title.

                    Inventory codes must be unique.

                    NEW, GOOD and FAIR copies initially become AVAILABLE.
                    POOR and DAMAGED copies initially enter MAINTENANCE.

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
                    responseCode = "201",
                    description = "Physical Copy created",
                    headers = @Header(
                            name = "Location",
                            description = "URI of the newly created Physical Copy"
                    ),
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(
                                    implementation = BookCopyResponse.class
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Invalid copy data or inactive parent Book Title",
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
                    description = "Inventory code already exists",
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
    public ResponseEntity<BookCopyResponse> create(
            @Parameter(description = "Parent Book Title identifier", example = "10")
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

    @Operation(
            operationId = "updateBookCopy",
            summary = "Update Physical Copy metadata",
            description = """
                    Updates an AVAILABLE or MAINTENANCE Physical Copy.

                    Copies on loan, on hold or withdrawn cannot be edited.
                    Active loans and reservation allocations also block updates.

                    Changing condition to POOR or DAMAGED moves the copy
                    into MAINTENANCE. Changing the condition back to
                    GOOD does not automatically release it.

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
                    description = "Updated Physical Copy details",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(
                                    implementation = BookCopyResponse.class
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Invalid data or copy state prevents editing",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Parent Book Title or Physical Copy not found",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "409",
                    description = "Inventory code already exists",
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
            value = "/{copyId}",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    public BookCopyResponse update(
            @Parameter(description = "Parent Book Title identifier", example = "10")
            @PathVariable Long bookTitleId,

            @Parameter(description = "Physical Copy identifier", example = "21")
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

    @Operation(
            operationId = "releaseBookCopy",
            summary = "Release a copy from maintenance",
            description = """
                    Returns a repaired MAINTENANCE copy to AVAILABLE.

                    The copy must be in NEW, GOOD or FAIR condition.
                    Release is blocked for inactive parent titles,
                    active loans, allocations or waiting reservations.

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
                    description = "Copy released and now available",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(
                                    implementation = BookCopyResponse.class
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Malformed identifier",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Parent Book Title or Physical Copy not found",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "409",
                    description = "Maintenance release is not permitted",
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
            value = "/{copyId}/release",
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    public BookCopyResponse releaseFromMaintenance(
            @Parameter(description = "Parent Book Title identifier", example = "10")
            @PathVariable Long bookTitleId,

            @Parameter(description = "Physical Copy identifier", example = "21")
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

    @Operation(
            operationId = "withdrawBookCopy",
            summary = "Withdraw a Physical Copy",
            description = """
                    Marks a copy WITHDRAWN and removes it from circulation.

                    Withdrawal is blocked if active loans, active
                    reservation allocations or protected circulation
                    statuses are present.

                    An already withdrawn copy remains WITHDRAWN.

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
                    description = "Withdrawn Physical Copy details",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(
                                    implementation = BookCopyResponse.class
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Malformed identifier",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Parent Book Title or Physical Copy not found",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "409",
                    description = "Active circulation prevents withdrawal",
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
            value = "/{copyId}/withdraw",
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    public BookCopyResponse withdraw(
            @Parameter(description = "Parent Book Title identifier", example = "10")
            @PathVariable Long bookTitleId,

            @Parameter(description = "Physical Copy identifier", example = "21")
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

    @Operation(
            operationId = "deleteBookCopy",
            summary = "Permanently delete a Physical Copy",
            description = """
                    Permanently deletes an eligible Physical Copy.

                    A copy cannot be deleted while on loan or on hold,
                    or when it has loan or reservation history.

                    Withdraw the copy instead when history must remain.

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
                    description = "Physical Copy permanently deleted",
                    content = @Content
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Malformed identifier",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Parent Book Title or Physical Copy not found",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "409",
                    description = "Circulation status or historical records prevent deletion",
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
    @DeleteMapping("/{copyId}")
    public ResponseEntity<Void> delete(
            @Parameter(description = "Parent Book Title identifier", example = "10")
            @PathVariable Long bookTitleId,

            @Parameter(description = "Physical Copy identifier", example = "21")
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