package hr.algebra.librarylendingsystem.web.api;

import hr.algebra.librarylendingsystem.service.exception.BookCopyNotFoundException;
import hr.algebra.librarylendingsystem.service.exception.BookTitleNotFoundException;
import hr.algebra.librarylendingsystem.service.exception.DuplicateInventoryCodeException;
import hr.algebra.librarylendingsystem.service.exception.InvalidBookCopyException;
import hr.algebra.librarylendingsystem.service.exception.InvalidBookTitleException;
import hr.algebra.librarylendingsystem.service.exception.InvalidPurchaseSuggestionConfirmationException;
import hr.algebra.librarylendingsystem.service.exception.InvalidPurchaseSuggestionException;
import hr.algebra.librarylendingsystem.service.exception.PurchaseSuggestionAnalysisConflictException;
import hr.algebra.librarylendingsystem.service.exception.PurchaseSuggestionAnalysisNotFoundException;
import hr.algebra.librarylendingsystem.service.exception.PurchaseSuggestionNotFoundException;
import hr.algebra.librarylendingsystem.service.exception.PurchaseSuggestionReviewConflictException;
import hr.algebra.librarylendingsystem.web.api.dto.BookCopyCreateRequest;
import hr.algebra.librarylendingsystem.web.api.dto.PurchaseSuggestionCreateRequest;
import hr.algebra.librarylendingsystem.web.api.dto.PurchaseSuggestionReviewRequest;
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

        Class<?> requestType = exception.getParameter()
                .getParameterType();

        problem.setTitle(
                validationTitle(requestType)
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

    private String validationTitle(Class<?> requestType) {
        if (requestType.equals(BookCopyCreateRequest.class)) {
            return "Invalid book copy data";
        }

        if (requestType.equals(
                PurchaseSuggestionCreateRequest.class
        )) {
            return "Invalid purchase suggestion data";
        }

        if (requestType.equals(
                PurchaseSuggestionReviewRequest.class
        )) {
            return "Invalid purchase suggestion review data";
        }

        return "Invalid book title data";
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

    @ExceptionHandler(InvalidPurchaseSuggestionException.class)
    public ResponseEntity<ProblemDetail> handleInvalidPurchaseSuggestion(
            InvalidPurchaseSuggestionException exception,
            HttpServletRequest request
    ) {
        return problem(
                HttpStatus.BAD_REQUEST,
                "Invalid purchase suggestion data",
                exception.getMessage(),
                request
        );
    }

    @ExceptionHandler(PurchaseSuggestionNotFoundException.class)
    public ResponseEntity<ProblemDetail> handlePurchaseSuggestionNotFound(
            PurchaseSuggestionNotFoundException exception,
            HttpServletRequest request
    ) {
        return problem(
                HttpStatus.NOT_FOUND,
                "Purchase suggestion not found",
                exception.getMessage(),
                request
        );
    }

    @ExceptionHandler(
            PurchaseSuggestionAnalysisNotFoundException.class
    )
    public ResponseEntity<ProblemDetail> handleAnalysisNotFound(
            PurchaseSuggestionAnalysisNotFoundException exception,
            HttpServletRequest request
    ) {
        return problem(
                HttpStatus.NOT_FOUND,
                "AI analysis not found",
                exception.getMessage(),
                request
        );
    }

    @ExceptionHandler(
            PurchaseSuggestionAnalysisConflictException.class
    )
    public ResponseEntity<ProblemDetail> handleAnalysisConflict(
            PurchaseSuggestionAnalysisConflictException exception,
            HttpServletRequest request
    ) {
        return problem(
                HttpStatus.CONFLICT,
                "AI analysis conflict",
                exception.getMessage(),
                request
        );
    }

    @ExceptionHandler(
            PurchaseSuggestionReviewConflictException.class
    )
    public ResponseEntity<ProblemDetail> handleReviewConflict(
            PurchaseSuggestionReviewConflictException exception,
            HttpServletRequest request
    ) {
        return problem(
                HttpStatus.CONFLICT,
                "Purchase suggestion review conflict",
                exception.getMessage(),
                request
        );
    }

    @ExceptionHandler(
            InvalidPurchaseSuggestionConfirmationException.class
    )
    public ResponseEntity<ProblemDetail> handleInvalidConfirmation(
            InvalidPurchaseSuggestionConfirmationException exception,
            HttpServletRequest request
    ) {
        return problem(
                HttpStatus.UNPROCESSABLE_CONTENT,
                "Invalid purchase suggestion confirmation",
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