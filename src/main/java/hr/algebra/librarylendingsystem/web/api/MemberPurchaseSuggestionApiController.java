package hr.algebra.librarylendingsystem.web.api;

import hr.algebra.librarylendingsystem.service.PurchaseSuggestionService;
import hr.algebra.librarylendingsystem.service.dto.PurchaseSuggestionSubmission;
import hr.algebra.librarylendingsystem.web.api.dto.PurchaseSuggestionCreateRequest;
import hr.algebra.librarylendingsystem.web.api.dto.PurchaseSuggestionResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;

@Tag(
        name = "Member Purchase Suggestions",
        description = "Member submission and retrieval of personal purchase suggestions"
)
@RestController
@RequestMapping("/api/v1/member/purchase-suggestions")
public class MemberPurchaseSuggestionApiController {

    private static final String BASE_PATH =
            "/api/v1/member/purchase-suggestions";

    private final PurchaseSuggestionService purchaseSuggestionService;

    public MemberPurchaseSuggestionApiController(
            PurchaseSuggestionService purchaseSuggestionService
    ) {
        this.purchaseSuggestionService =
                purchaseSuggestionService;
    }

    @Operation(
            operationId = "submitPurchaseSuggestion",
            summary = "Submit a purchase suggestion",
            description = """
                    Creates a pending purchase suggestion for the
                    authenticated member.

                    The member identity and submission timestamp
                    are determined by the application.

                    Submission does not automatically invoke AI
                    or create a catalog record.

                    Requires MEMBER authority and a valid CSRF token.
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
                    responseCode = "201",
                    description = "Purchase suggestion created",
                    headers = @Header(
                            name = "Location",
                            description = "URI of the member's newly created suggestion"
                    ),
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(
                                    implementation =
                                            PurchaseSuggestionResponse.class
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Invalid purchase suggestion data",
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
    public ResponseEntity<PurchaseSuggestionResponse> submit(
            @Valid @RequestBody
            PurchaseSuggestionCreateRequest request
    ) {
        PurchaseSuggestionSubmission submission =
                purchaseSuggestionService.submit(
                        request.toCommand()
                );

        URI location = URI.create(
                BASE_PATH + "/" + submission.id()
        );

        return ResponseEntity
                .created(location)
                .body(
                        PurchaseSuggestionResponse.from(
                                submission
                        )
                );
    }

    @Operation(
            operationId = "getMyPurchaseSuggestions",
            summary = "Retrieve personal purchase suggestion history",
            description = """
                    Returns only suggestions belonging to the
                    authenticated member.

                    Includes pending, approved and rejected suggestions,
                    ordered by submission timestamp descending and ID
                    descending as a tie-breaker.

                    Results are currently unpaginated.
                    """,
            security = @SecurityRequirement(
                    name = "sessionCookie"
            )
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Personal purchase suggestion history",
                    content = @Content(
                            mediaType = "application/json",
                            array = @ArraySchema(
                                    schema = @Schema(
                                            implementation =
                                                    PurchaseSuggestionResponse.class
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
                    description = "An active MEMBER account is required",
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
    public List<PurchaseSuggestionResponse> findMySuggestions() {
        return purchaseSuggestionService
                .findMySuggestions()
                .stream()
                .map(PurchaseSuggestionResponse::from)
                .toList();
    }

    @Operation(
            operationId = "getMyPurchaseSuggestion",
            summary = "Retrieve an individual personal purchase suggestion",
            description = """
                    Returns a suggestion belonging to the authenticated
                    member, including the final status and member-visible
                    review notes when available.

                    A missing suggestion and a suggestion belonging
                    to another member both return HTTP 404.
                    """,
            security = @SecurityRequirement(
                    name = "sessionCookie"
            )
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Purchase suggestion details",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(
                                    implementation =
                                            PurchaseSuggestionResponse.class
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
                    description = "Purchase suggestion not found for the authenticated member",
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
                    description = "An active MEMBER account is required",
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
    public PurchaseSuggestionResponse findMySuggestion(
            @Parameter(
                    description = "Purchase suggestion identifier",
                    example = "961"
            )
            @PathVariable Long id
    ) {
        return PurchaseSuggestionResponse.from(
                purchaseSuggestionService.findMySuggestion(id)
        );
    }
}