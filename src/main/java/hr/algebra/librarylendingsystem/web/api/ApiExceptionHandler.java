package hr.algebra.librarylendingsystem.web.api;

import hr.algebra.librarylendingsystem.service.exception.BookCopyNotFoundException;
import hr.algebra.librarylendingsystem.service.exception.BookTitleNotFoundException;
import hr.algebra.librarylendingsystem.service.exception.DuplicateInventoryCodeException;
import hr.algebra.librarylendingsystem.service.exception.InvalidBookCopyException;
import hr.algebra.librarylendingsystem.service.exception.InvalidBookTitleException;
import hr.algebra.librarylendingsystem.web.api.dto.BookCopyCreateRequest;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.net.URI;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

@RestControllerAdvice(
        basePackageClasses = BookTitleApiController.class
)
public class ApiExceptionHandler
        extends ResponseEntityExceptionHandler {

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException exception,
            HttpHeaders headers,
            HttpStatusCode status,
            WebRequest request
    ) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.BAD_REQUEST,
                "Request validation failed."
        );

        boolean copyRequest = exception.getParameter()
                .getParameterType()
                .equals(BookCopyCreateRequest.class);

        problem.setTitle(
                copyRequest
                        ? "Invalid book copy data"
                        : "Invalid book title data"
        );

        List<Map<String, String>> errors = exception
                .getBindingResult()
                .getFieldErrors()
                .stream()
                .map(error -> Map.of(
                        "field",
                        error.getField(),
                        "message",
                        error.getDefaultMessage() == null
                                ? "Invalid value."
                                : error.getDefaultMessage()
                ))
                .sorted(
                        Comparator.comparing(
                                error -> error.get("field")
                        )
                )
                .toList();

        problem.setProperty("errors", errors);

        if (request instanceof ServletWebRequest servletRequest) {
            problem.setInstance(
                    URI.create(
                            servletRequest.getRequest().getRequestURI()
                    )
            );
        }

        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .body((Object) problem);
    }

    @ExceptionHandler(InvalidBookTitleException.class)
    public ResponseEntity<ProblemDetail> handleInvalidBookTitle(
            InvalidBookTitleException exception,
            HttpServletRequest request
    ) {
        return problem(
                HttpStatus.BAD_REQUEST,
                "Invalid book title data",
                exception.getMessage(),
                request
        );
    }

    @ExceptionHandler(DuplicateInventoryCodeException.class)
    public ResponseEntity<ProblemDetail> handleDuplicateInventoryCode(
            DuplicateInventoryCodeException exception,
            HttpServletRequest request
    ) {
        return problem(
                HttpStatus.CONFLICT,
                "Inventory code conflict",
                exception.getMessage(),
                request
        );
    }

    @ExceptionHandler(InvalidBookCopyException.class)
    public ResponseEntity<ProblemDetail> handleInvalidBookCopy(
            InvalidBookCopyException exception,
            HttpServletRequest request
    ) {
        return problem(
                HttpStatus.BAD_REQUEST,
                "Invalid book copy data",
                exception.getMessage(),
                request
        );
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ProblemDetail> handleInvalidSearch(
            IllegalArgumentException exception,
            HttpServletRequest request
    ) {
        return problem(
                HttpStatus.BAD_REQUEST,
                "Invalid API request",
                exception.getMessage(),
                request
        );
    }

    @ExceptionHandler(BookTitleNotFoundException.class)
    public ResponseEntity<ProblemDetail> handleBookTitleNotFound(
            BookTitleNotFoundException exception,
            HttpServletRequest request
    ) {
        return problem(
                HttpStatus.NOT_FOUND,
                "Book title not found",
                exception.getMessage(),
                request
        );
    }

    @ExceptionHandler(BookCopyNotFoundException.class)
    public ResponseEntity<ProblemDetail> handleBookCopyNotFound(
            BookCopyNotFoundException exception,
            HttpServletRequest request
    ) {
        return problem(
                HttpStatus.NOT_FOUND,
                "Book copy not found",
                exception.getMessage(),
                request
        );
    }

    private ResponseEntity<ProblemDetail> problem(
            HttpStatus status,
            String title,
            String detail,
            HttpServletRequest request
    ) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                status,
                detail
        );

        problem.setTitle(title);
        problem.setInstance(
                URI.create(request.getRequestURI())
        );

        return ResponseEntity
                .status(status)
                .contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .body(problem);
    }
}