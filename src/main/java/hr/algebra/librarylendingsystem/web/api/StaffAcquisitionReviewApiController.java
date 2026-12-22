package hr.algebra.librarylendingsystem.web.api;

import hr.algebra.librarylendingsystem.service.PurchaseSuggestionService;
import hr.algebra.librarylendingsystem.web.api.dto.AcquisitionDetailsResponse;
import hr.algebra.librarylendingsystem.web.api.dto.PurchaseSuggestionReviewRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(
        name = "Staff Acquisitions",
        description = "Staff purchase suggestion review and acquisition decision support"
)
@RestController
@RequestMapping("/api/v1/staff/acquisitions/{id}/review")
public class StaffAcquisitionReviewApiController {

    private final PurchaseSuggestionService purchaseSuggestionService;

    public StaffAcquisitionReviewApiController(
            PurchaseSuggestionService purchaseSuggestionService
    ) {
        this.purchaseSuggestionService =
                purchaseSuggestionService;
    }

    @Operation(
            operationId = "reviewAcquisition",
            summary = "Record the final human acquisition decision",
            description = """
                    Approves or rejects a pending purchase suggestion.

                    The reviewer identity and review timestamp are
                    determined by the application.

                    A completed AI analysis belonging to the suggestion
                    may be selected as advisory decision support.
                    Alternatively, staff can review independently.

                    Category and duplicate selections must be confirmed
                    explicitly. Empty confirmation arrays are permitted.

                    Categories may differ from AI recommendations.
                    When an AI analysis is selected, confirmed duplicate
                    titles must belong to that analysis.

                    A final decision cannot be overwritten.

                    Review does not execute AI, create a catalog title
                    or automatically purchase a book.

                    Requires an active LIBRARIAN or ADMIN account
                    and a valid CSRF token.
                    """,
            security = @SecurityRequirement(
                    name = "sessionCookie"
            ),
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
                    description = "Final acquisition review recorded",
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
                    description = "Invalid identifier, malformed JSON or request validation failure",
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
                    responseCode = "409",
                    description = "Purchase suggestion has already been reviewed",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(
                                    implementation = ProblemDetail.class
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "422",
                    description = "Structurally valid request containing unacceptable confirmation selections",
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
                    description = "Insufficient permissions or invalid/missing CSRF token",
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
    public AcquisitionDetailsResponse review(
            @Parameter(
                    description = "Purchase suggestion identifier",
                    example = "961"
            )
            @PathVariable Long id,

            @Valid @RequestBody
            PurchaseSuggestionReviewRequest request
    ) {
        return AcquisitionDetailsResponse.from(
                purchaseSuggestionService.review(
                        id,
                        request.toCommand()
                )
        );
    }
}