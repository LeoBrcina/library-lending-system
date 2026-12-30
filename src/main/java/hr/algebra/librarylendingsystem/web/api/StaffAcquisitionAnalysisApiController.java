package hr.algebra.librarylendingsystem.web.api;

import hr.algebra.librarylendingsystem.service.ai.PurchaseSuggestionAnalysisHistoryService;
import hr.algebra.librarylendingsystem.service.ai.PurchaseSuggestionAnalysisService;
import hr.algebra.librarylendingsystem.service.dto.PurchaseSuggestionAnalysisResult;
import hr.algebra.librarylendingsystem.web.api.dto.AcquisitionAnalysisPageResponse;
import hr.algebra.librarylendingsystem.web.api.dto.AcquisitionAnalysisResponse;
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
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;

@Tag(
        name = "Staff Acquisition Analyses",
        description = "Staff execution and retrieval of advisory AI acquisition analyses"
)
@RestController
@RequestMapping("/api/v1/staff/acquisitions/{id}/analyses")
public class StaffAcquisitionAnalysisApiController {

    private final PurchaseSuggestionAnalysisService analysisService;
    private final PurchaseSuggestionAnalysisHistoryService historyService;

    public StaffAcquisitionAnalysisApiController(
            PurchaseSuggestionAnalysisService analysisService,
            PurchaseSuggestionAnalysisHistoryService historyService
    ) {
        this.analysisService = analysisService;
        this.historyService = historyService;
    }

    @Operation(
            operationId = "createAcquisitionAnalysis",
            summary = "Execute an AI acquisition analysis",
            description = """
                    Explicitly executes AI analysis for a pending
                    purchase suggestion.

                    Each accepted execution creates a separate
                    persisted analysis attempt.

                    HTTP 201 indicates that an analysis attempt
                    was created. Its processing status communicates
                    whether processing completed successfully or failed.

                    Existing analysis attempts are retained.

                    Execution does not approve or reject the suggestion,
                    create a catalog title or confirm recommendations.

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
                    responseCode = "201",
                    description = "Analysis attempt created; inspect processingStatus for the outcome",
                    headers = @Header(
                            name = "Location",
                            description = "URI of the newly created analysis attempt"
                    ),
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(
                                    implementation =
                                            AcquisitionAnalysisResponse.class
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
                    responseCode = "409",
                    description = "Analysis already in progress or suggestion no longer pending",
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
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    public ResponseEntity<AcquisitionAnalysisResponse> createAnalysis(
            @Parameter(
                    description = "Purchase suggestion identifier",
                    example = "961"
            )
            @PathVariable Long id
    ) {
        PurchaseSuggestionAnalysisResult result =
                analysisService.analyze(id);

        AcquisitionAnalysisResponse response =
                AcquisitionAnalysisResponse.from(
                        historyService.findAnalysis(
                                id,
                                result.id()
                        )
                );

        URI location = URI.create(
                "/api/v1/staff/acquisitions/"
                        + id
                        + "/analyses/"
                        + result.id()
        );

        return ResponseEntity
                .created(location)
                .body(response);
    }

    @Operation(
            operationId = "getAcquisitionAnalysisHistory",
            summary = "Retrieve AI analysis history",
            description = """
                    Returns a paginated history of persisted analysis
                    attempts for the specified purchase suggestion.

                    Attempts are ordered by creation timestamp
                    descending and ID descending as a tie-breaker.

                    Ordering is fixed and cannot be overridden.

                    Page indices begin at zero. Page size must be
                    between 1 and 100.

                    Pending and failed attempts contain empty
                    recommendation arrays.

                    Historical attempts remain accessible after
                    final human review.

                    Pagination totals include only analysis attempts
                    belonging to the specified purchase suggestion.

                    An existing suggestion without analysis attempts
                    returns an empty page.

                    This operation does not execute AI.

                    Requires an active LIBRARIAN or ADMIN account.
                    """,
            security = @SecurityRequirement(
                    name = "sessionCookie"
            )
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Paginated persisted analysis history",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(
                                    implementation =
                                            AcquisitionAnalysisPageResponse.class
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Invalid purchase suggestion identifier or pagination parameters",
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
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    public AcquisitionAnalysisPageResponse findHistory(
            @Parameter(
                    description = "Purchase suggestion identifier",
                    example = "961"
            )
            @PathVariable Long id,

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
        return AcquisitionAnalysisPageResponse.from(
                historyService.findHistory(
                        id,
                        page,
                        size
                )
        );
    }

    @Operation(
            operationId = "getAcquisitionAnalysis",
            summary = "Retrieve an individual AI analysis attempt",
            description = """
                    Retrieves one persisted analysis attempt belonging
                    to the specified purchase suggestion.

                    An unknown analysis identifier or an analysis
                    belonging to another suggestion returns HTTP 404.

                    This operation does not execute AI.

                    Requires an active LIBRARIAN or ADMIN account.
                    """,
            security = @SecurityRequirement(
                    name = "sessionCookie"
            )
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Persisted analysis attempt",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(
                                    implementation =
                                            AcquisitionAnalysisResponse.class
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Invalid suggestion or analysis identifier",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(
                                    implementation = ProblemDetail.class
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Suggestion or associated analysis not found",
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
            value = "/{analysisId}",
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    public AcquisitionAnalysisResponse findAnalysis(
            @Parameter(
                    description = "Purchase suggestion identifier",
                    example = "961"
            )
            @PathVariable Long id,

            @Parameter(
                    description = "Analysis attempt identifier",
                    example = "629"
            )
            @PathVariable Long analysisId
    ) {
        return AcquisitionAnalysisResponse.from(
                historyService.findAnalysis(
                        id,
                        analysisId
                )
        );
    }
}