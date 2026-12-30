package hr.algebra.librarylendingsystem.web.api;

import hr.algebra.librarylendingsystem.service.AcquisitionCategoryQueryService;
import hr.algebra.librarylendingsystem.service.PurchaseSuggestionService;
import hr.algebra.librarylendingsystem.web.api.dto.AcquisitionCategoryResponse;
import hr.algebra.librarylendingsystem.web.api.dto.AcquisitionDetailsResponse;
import hr.algebra.librarylendingsystem.web.api.dto.AcquisitionPageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(
        name = "Staff Acquisitions",
        description = "Staff purchase suggestion review and acquisition decision support"
)
@RestController
@RequestMapping("/api/v1/staff/acquisitions")
public class StaffAcquisitionApiController {

    private final PurchaseSuggestionService purchaseSuggestionService;
    private final AcquisitionCategoryQueryService categoryQueryService;

    public StaffAcquisitionApiController(
            PurchaseSuggestionService purchaseSuggestionService,
            AcquisitionCategoryQueryService categoryQueryService
    ) {
        this.purchaseSuggestionService =
                purchaseSuggestionService;

        this.categoryQueryService =
                categoryQueryService;
    }

    @Operation(
            operationId = "getPendingAcquisitions",
            summary = "Retrieve the pending acquisition queue",
            description = """
                    Returns a paginated queue of pending purchase suggestions
                    ordered by submission timestamp ascending and ID ascending
                    as a tie-breaker.

                    Ordering is fixed and cannot be overridden.

                    Page indices begin at zero. Page size must be
                    between 1 and 100.

                    Only pending suggestions contribute to the returned
                    content and pagination totals.

                    Approved and rejected suggestions are excluded
                    from the queue.

                    An empty queue returns an empty page.

                    Requires an active LIBRARIAN or ADMIN account.
                    """,
            security = @SecurityRequirement(
                    name = "sessionCookie"
            )
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Paginated pending acquisition queue",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(
                                    implementation =
                                            AcquisitionPageResponse.class
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Invalid pagination parameters",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(
                                    implementation = ProblemDetail.class
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "302",
                    description = "Unauthenticated request redirected to login"
            ),
            @ApiResponse(
                    responseCode = "403",
                    description = "An active LIBRARIAN or ADMIN account is required",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(
                                    implementation = ProblemDetail.class
                            )
                    )
            )
    })
    @GetMapping(
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    public AcquisitionPageResponse findPendingAcquisitions(
            @Parameter(
                    description = "Zero-based page number",
                    example = "0"
            )
            @RequestParam(defaultValue = "0") int page,

            @Parameter(
                    description = "Page size, from 1 through 100",
                    example = "10"
            )
            @RequestParam(defaultValue = "10") int size
    ) {
        return AcquisitionPageResponse.from(
                purchaseSuggestionService.findPendingForReview(
                        page,
                        size
                )
        );
    }

    @Operation(
            operationId = "getAcquisitionDetails",
            summary = "Retrieve purchase suggestion review details",
            description = """
                    Returns the member submission, current status,
                    reviewer information and recorded human confirmation.

                    Pending, approved and rejected suggestions remain
                    individually accessible to authorized staff.

                    AI analysis history is retrieved separately.

                    Requires an active LIBRARIAN or ADMIN account.
                    """,
            security = @SecurityRequirement(
                    name = "sessionCookie"
            )
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Purchase suggestion review details",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(
                                    implementation =
                                            AcquisitionDetailsResponse.class
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Invalid purchase suggestion identifier",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(
                                    implementation = ProblemDetail.class
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Purchase suggestion not found",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(
                                    implementation = ProblemDetail.class
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "302",
                    description = "Unauthenticated request redirected to login"
            ),
            @ApiResponse(
                    responseCode = "403",
                    description = "An active LIBRARIAN or ADMIN account is required",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(
                                    implementation = ProblemDetail.class
                            )
                    )
            )
    })
    @GetMapping(
            value = "/{id}",
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    public AcquisitionDetailsResponse findAcquisitionDetails(
            @Parameter(
                    description = "Purchase suggestion identifier",
                    example = "961"
            )
            @PathVariable Long id
    ) {
        return AcquisitionDetailsResponse.from(
                purchaseSuggestionService.findReviewDetails(id)
        );
    }

    @Operation(
            operationId = "getAcquisitionCategories",
            summary = "Retrieve available acquisition categories",
            description = """
                    Returns existing library category codes and names,
                    ordered by name and then by code.

                    Category codes can be used when explicitly confirming
                    or overriding AI category recommendations.

                    Requires LIBRARIAN or ADMIN authority.
                    """,
            security = @SecurityRequirement(
                    name = "sessionCookie"
            )
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Available category options",
                    content = @Content(
                            mediaType = "application/json",
                            array = @ArraySchema(
                                    schema = @Schema(
                                            implementation =
                                                    AcquisitionCategoryResponse.class
                                    )
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "302",
                    description = "Unauthenticated request redirected to login"
            ),
            @ApiResponse(
                    responseCode = "403",
                    description = "LIBRARIAN or ADMIN authority is required",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(
                                    implementation = ProblemDetail.class
                            )
                    )
            )
    })
    @GetMapping(
            value = "/categories",
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    public List<AcquisitionCategoryResponse> findCategories() {
        return categoryQueryService
                .findAll()
                .stream()
                .map(AcquisitionCategoryResponse::from)
                .toList();
    }
}