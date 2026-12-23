package hr.algebra.librarylendingsystem;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class OpenApiIntegrationTests {

    private static final Set<String> HTTP_METHODS = Set.of(
            "get",
            "post",
            "put",
            "patch",
            "delete",
            "head",
            "options",
            "trace"
    );

    private static final String MEMBER_SUGGESTIONS_PATH =
            "/api/v1/member/purchase-suggestions";

    private static final String MEMBER_SUGGESTION_DETAILS_PATH =
            MEMBER_SUGGESTIONS_PATH + "/{id}";

    private static final String STAFF_ACQUISITIONS_PATH =
            "/api/v1/staff/acquisitions";

    private static final String STAFF_ACQUISITION_DETAILS_PATH =
            STAFF_ACQUISITIONS_PATH + "/{id}";

    private static final String STAFF_ACQUISITION_CATEGORIES_PATH =
            STAFF_ACQUISITIONS_PATH + "/categories";

    private static final String STAFF_ANALYSES_PATH =
            STAFF_ACQUISITION_DETAILS_PATH + "/analyses";

    private static final String STAFF_ANALYSIS_DETAILS_PATH =
            STAFF_ANALYSES_PATH + "/{analysisId}";

    private static final String STAFF_REVIEW_PATH =
            STAFF_ACQUISITION_DETAILS_PATH + "/review";

    private static final Set<String> EXPECTED_PATHS = Set.of(
            "/api/v1/book-titles",
            "/api/v1/book-titles/{id}",
            "/api/v1/book-titles/{id}/deactivate",
            "/api/v1/book-titles/{bookTitleId}/copies",
            "/api/v1/book-titles/{bookTitleId}/copies/{copyId}",
            "/api/v1/book-titles/{bookTitleId}/copies/{copyId}/release",
            "/api/v1/book-titles/{bookTitleId}/copies/{copyId}/withdraw",
            MEMBER_SUGGESTIONS_PATH,
            MEMBER_SUGGESTION_DETAILS_PATH,
            STAFF_ACQUISITIONS_PATH,
            STAFF_ACQUISITION_DETAILS_PATH,
            STAFF_ACQUISITION_CATEGORIES_PATH,
            STAFF_ANALYSES_PATH,
            STAFF_ANALYSIS_DETAILS_PATH,
            STAFF_REVIEW_PATH
    );

    @Autowired
    private MockMvc mockMvc;

    @Test
    void generatedSpecificationContainsOnlyOurRestEndpoints()
            throws Exception {

        Map<String, Map<String, Object>> paths =
                pathsOf(specification());

        assertEquals(EXPECTED_PATHS, paths.keySet());

        long operationCount = paths.values()
                .stream()
                .mapToLong(path -> path.keySet()
                        .stream()
                        .filter(HTTP_METHODS::contains)
                        .count()
                )
                .sum();

        assertEquals(23, operationCount);
    }

    @Test
    void swaggerUiIsAvailableWithoutAuthentication()
            throws Exception {

        mockMvc.perform(get("/swagger-ui/index.html"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.TEXT_HTML
                ));
    }

    @Test
    void swaggerConfigurationIsAvailableWithoutAuthentication()
            throws Exception {

        mockMvc.perform(get("/v3/api-docs/swagger-config"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON
                ));
    }

    @Test
    void publicDocumentationDoesNotPermitAnonymousWrites()
            throws Exception {

        mockMvc.perform(
                        post("/api/v1/book-titles")
                                .with(csrf())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{}")
                )
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));

        mockMvc.perform(
                        post(MEMBER_SUGGESTIONS_PATH)
                                .with(csrf())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{}")
                )
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));

        mockMvc.perform(
                        post(STAFF_ACQUISITIONS_PATH + "/10/analyses")
                                .with(csrf())
                )
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));

        mockMvc.perform(
                        post(STAFF_ACQUISITIONS_PATH + "/10/review")
                                .with(csrf())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{}")
                )
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
    }

    @Test
    void specificationContainsProjectMetadataAndTags()
            throws Exception {

        String json = specification();

        assertEquals(
                "Library Lending System API",
                JsonPath.read(json, "$.info.title")
        );

        assertEquals(
                "1.0.0",
                JsonPath.read(json, "$.info.version")
        );

        List<String> tags = JsonPath.read(
                json,
                "$.tags[*].name"
        );

        assertTrue(tags.contains("Book Titles"));
        assertTrue(tags.contains("Physical Copies"));
        assertTrue(tags.contains("Member Purchase Suggestions"));
        assertTrue(tags.contains("Staff Acquisitions"));
        assertTrue(tags.contains("Staff Acquisition Analyses"));
    }

    @Test
    void documentedSuccessCodesMatchActualRestContracts()
            throws Exception {

        String json = specification();

        assertResponse(json, "/api/v1/book-titles",
                "get", "200");

        assertResponse(json, "/api/v1/book-titles",
                "post", "201");

        assertResponse(json, "/api/v1/book-titles/{id}",
                "get", "200");

        assertResponse(json, "/api/v1/book-titles/{id}",
                "put", "200");

        assertResponse(json, "/api/v1/book-titles/{id}",
                "delete", "204");

        assertResponse(json,
                "/api/v1/book-titles/{id}/deactivate",
                "post", "204");

        String copies =
                "/api/v1/book-titles/{bookTitleId}/copies";

        String copy =
                copies + "/{copyId}";

        assertResponse(json, copies, "get", "200");
        assertResponse(json, copies, "post", "201");

        assertResponse(json, copy, "get", "200");
        assertResponse(json, copy, "put", "200");
        assertResponse(json, copy, "delete", "204");

        assertResponse(json, copy + "/release",
                "post", "200");

        assertResponse(json, copy + "/withdraw",
                "post", "200");

        assertResponse(
                json,
                MEMBER_SUGGESTIONS_PATH,
                "post",
                "201"
        );

        assertResponse(
                json,
                MEMBER_SUGGESTIONS_PATH,
                "get",
                "200"
        );

        assertResponse(
                json,
                MEMBER_SUGGESTION_DETAILS_PATH,
                "get",
                "200"
        );

        for (String path : List.of(
                STAFF_ACQUISITIONS_PATH,
                STAFF_ACQUISITION_DETAILS_PATH,
                STAFF_ACQUISITION_CATEGORIES_PATH,
                STAFF_ANALYSES_PATH,
                STAFF_ANALYSIS_DETAILS_PATH
        )) {
            assertResponse(
                    json,
                    path,
                    "get",
                    "200"
            );
        }

        assertResponse(
                json,
                STAFF_ANALYSES_PATH,
                "post",
                "201"
        );

        assertResponse(
                json,
                STAFF_REVIEW_PATH,
                "post",
                "200"
        );

        assertNoResponse(json,
                "/api/v1/book-titles",
                "post", "200");

        assertNoResponse(json,
                "/api/v1/book-titles/{id}",
                "delete", "200");

        assertNoResponse(json, copy, "delete", "200");

        assertNoResponse(
                json,
                MEMBER_SUGGESTIONS_PATH,
                "post",
                "200"
        );

        assertNoResponse(
                json,
                STAFF_ANALYSES_PATH,
                "post",
                "200"
        );

        assertNoResponse(
                json,
                STAFF_REVIEW_PATH,
                "post",
                "201"
        );

        assertLocationHeader(
                json,
                MEMBER_SUGGESTIONS_PATH
        );

        assertLocationHeader(
                json,
                STAFF_ANALYSES_PATH
        );

        Map<String, Object> analysisCreation =
                operation(
                        json,
                        STAFF_ANALYSES_PATH,
                        "post"
                );

        assertFalse(
                analysisCreation.containsKey("requestBody"),
                "AI analysis must not accept caller-controlled input"
        );

        assertResponseSchema(
                json,
                STAFF_ANALYSES_PATH,
                "post",
                "201",
                "AcquisitionAnalysisResponse"
        );

        assertResponseSchema(
                json,
                STAFF_ANALYSIS_DETAILS_PATH,
                "get",
                "200",
                "AcquisitionAnalysisResponse"
        );

        Map<String, Object> historySchema =
                responseSchema(
                        json,
                        STAFF_ANALYSES_PATH,
                        "get",
                        "200"
                );

        assertEquals(
                "array",
                historySchema.get("type")
        );

        Map<String, Object> historyItemSchema =
                castMap(historySchema.get("items"));

        assertEquals(
                "#/components/schemas/AcquisitionAnalysisResponse",
                historyItemSchema.get("$ref")
        );

        assertResponseSchema(
                json,
                STAFF_REVIEW_PATH,
                "post",
                "200",
                "AcquisitionDetailsResponse"
        );

        assertResponseSchema(
                json,
                STAFF_ACQUISITION_DETAILS_PATH,
                "get",
                "200",
                "AcquisitionDetailsResponse"
        );

        Map<String, Object> reviewResponse =
                response(
                        json,
                        STAFF_REVIEW_PATH,
                        "post",
                        "200"
                );

        Map<String, Object> reviewHeaders =
                castMap(reviewResponse.get("headers"));

        assertTrue(
                reviewHeaders == null
                        || !reviewHeaders.containsKey("Location")
        );

        assertFalse(
                pathsOf(json)
                        .get(STAFF_REVIEW_PATH)
                        .containsKey("get")
        );

        assertRequiredJsonRequest(
                json,
                STAFF_REVIEW_PATH,
                "post",
                "PurchaseSuggestionReviewRequest"
        );
    }

    @Test
    void writeOperationsDeclareSessionCookieAndCsrfHeader()
            throws Exception {

        String json = specification();

        assertEquals(
                "apiKey",
                JsonPath.read(
                        json,
                        "$.components.securitySchemes.sessionCookie.type"
                )
        );

        assertEquals(
                "cookie",
                JsonPath.read(
                        json,
                        "$.components.securitySchemes.sessionCookie.in"
                )
        );

        assertEquals(
                "JSESSIONID",
                JsonPath.read(
                        json,
                        "$.components.securitySchemes.sessionCookie.name"
                )
        );

        Map<String, Map<String, Object>> paths =
                pathsOf(json);

        int writeCount = 0;
        int protectedReadCount = 0;
        int publicReadCount = 0;

        for (Map.Entry<String, Map<String, Object>> pathEntry
                : paths.entrySet()) {

            String path = pathEntry.getKey();

            for (Map.Entry<String, Object> entry
                    : pathEntry.getValue().entrySet()) {

                String method = entry.getKey();

                if (!HTTP_METHODS.contains(method)) {
                    continue;
                }

                Map<String, Object> operation =
                        castMap(entry.getValue());

                if ("get".equals(method)) {
                    if (path.startsWith("/api/v1/member/")
                            || path.startsWith("/api/v1/staff/")) {

                        assertSessionCookie(operation);
                        assertNoRequiredCsrfHeader(operation);
                        protectedReadCount++;

                    } else {
                        assertFalse(
                                operation.containsKey("security")
                        );

                        publicReadCount++;
                    }

                    continue;
                }

                writeCount++;

                assertSessionCookie(operation);
                assertRequiredCsrfHeader(operation);
            }
        }

        assertEquals(12, writeCount);
        assertEquals(7, protectedReadCount);
        assertEquals(4, publicReadCount);
    }

    @Test
    void errorsAndValidationAreDocumented()
            throws Exception {

        String json = specification();

        assertResponse(json,
                "/api/v1/book-titles",
                "get", "400");

        assertResponse(json,
                "/api/v1/book-titles/{id}",
                "get", "404");

        assertResponse(json,
                "/api/v1/book-titles/{id}/deactivate",
                "post", "409");

        assertResponse(json,
                "/api/v1/book-titles",
                "post", "302");

        assertResponse(json,
                "/api/v1/book-titles",
                "post", "403");

        assertResponse(json,
                "/api/v1/book-titles/{bookTitleId}/copies",
                "post", "409");

        assertResponse(json,
                "/api/v1/book-titles/{bookTitleId}/copies/{copyId}/release",
                "post", "409");

        assertResponses(
                json,
                MEMBER_SUGGESTIONS_PATH,
                "post",
                "400", "302", "403"
        );

        assertResponses(
                json,
                MEMBER_SUGGESTIONS_PATH,
                "get",
                "302", "403"
        );

        assertResponses(
                json,
                MEMBER_SUGGESTION_DETAILS_PATH,
                "get",
                "400", "404", "403"
        );

        for (String staffPath : List.of(
                STAFF_ACQUISITIONS_PATH,
                STAFF_ACQUISITION_DETAILS_PATH,
                STAFF_ACQUISITION_CATEGORIES_PATH,
                STAFF_ANALYSES_PATH,
                STAFF_ANALYSIS_DETAILS_PATH
        )) {
            assertResponses(
                    json,
                    staffPath,
                    "get",
                    "302", "403"
            );
        }

        assertResponses(
                json,
                STAFF_ACQUISITION_DETAILS_PATH,
                "get",
                "400", "404"
        );

        assertResponses(
                json,
                STAFF_ANALYSES_PATH,
                "get",
                "400", "404"
        );

        assertResponses(
                json,
                STAFF_ANALYSIS_DETAILS_PATH,
                "get",
                "400", "404"
        );

        assertResponses(
                json,
                STAFF_ANALYSES_PATH,
                "post",
                "400", "404", "409", "302", "403"
        );

        assertResponses(
                json,
                STAFF_REVIEW_PATH,
                "post",
                "400", "404", "409", "422", "302", "403"
        );

        assertProblemDetailResponse(
                json,
                STAFF_ANALYSES_PATH,
                "post",
                "409"
        );

        assertProblemDetailResponse(
                json,
                STAFF_ANALYSIS_DETAILS_PATH,
                "get",
                "404"
        );

        for (String responseCode : List.of(
                "400",
                "404",
                "409",
                "422"
        )) {
            assertProblemDetailResponse(
                    json,
                    STAFF_REVIEW_PATH,
                    "post",
                    responseCode
            );
        }

        List<String> conditions = JsonPath.read(
                json,
                "$.components.schemas.BookCopyCreateRequest" +
                        ".properties.copyCondition.enum"
        );

        assertTrue(conditions.containsAll(
                List.of("NEW", "GOOD", "FAIR", "POOR", "DAMAGED")
        ));

        List<String> statuses = JsonPath.read(
                json,
                "$.components.schemas.BookCopyResponse" +
                        ".properties.status.enum"
        );

        assertTrue(statuses.containsAll(
                List.of(
                        "AVAILABLE",
                        "ON_LOAN",
                        "ON_HOLD",
                        "MAINTENANCE",
                        "WITHDRAWN"
                )
        ));

        String copyCodeDescription = JsonPath.read(
                json,
                "$.components.schemas.BookCopyCreateRequest" +
                        ".properties.inventoryCode.description"
        );

        assertTrue(copyCodeDescription.contains("unique"));

        List<String> suggestionStatuses = JsonPath.read(
                json,
                "$.components.schemas.PurchaseSuggestionResponse" +
                        ".properties.status.enum"
        );

        assertTrue(suggestionStatuses.containsAll(
                List.of("PENDING", "APPROVED", "REJECTED")
        ));

        List<String> requiredSubmissionFields = JsonPath.read(
                json,
                "$.components.schemas.PurchaseSuggestionCreateRequest.required"
        );

        assertTrue(requiredSubmissionFields.containsAll(
                List.of("suggestedTitle", "description")
        ));

        assertSchemaProperties(
                json,
                "PurchaseSuggestionResponse",
                Set.of(
                        "id",
                        "suggestedTitle",
                        "description",
                        "status",
                        "submittedAt",
                        "reviewedAt",
                        "reviewNotes"
                )
        );

        assertSchemaProperties(
                json,
                "AcquisitionDetailsResponse",
                Set.of(
                        "id",
                        "memberId",
                        "memberEmail",
                        "suggestedTitle",
                        "description",
                        "status",
                        "submittedAt",
                        "reviewedById",
                        "reviewedByEmail",
                        "reviewedAt",
                        "reviewNotes",
                        "confirmation"
                )
        );

        assertSchemaProperties(
                json,
                "AcquisitionCategoryResponse",
                Set.of("code", "name")
        );

        Map<String, Object> staffProperties =
                schemaProperties(
                        json,
                        "AcquisitionDetailsResponse"
                );

        Map<String, Object> confirmationProperty =
                castMap(
                        staffProperties.get("confirmation")
                );

        assertSchemaProperties(
                json,
                referencedSchemaName(confirmationProperty),
                Set.of(
                        "reviewedAiResultId",
                        "confirmedCategories",
                        "confirmedDuplicates"
                )
        );

        assertSchemaProperties(
                json,
                "AcquisitionAnalysisResponse",
                Set.of(
                        "id",
                        "purchaseSuggestionId",
                        "processingStatus",
                        "createdAt",
                        "suggestedCategories",
                        "duplicateCandidates",
                        "provider",
                        "requestedModel",
                        "reportedModel",
                        "promptVersion"
                )
        );

        List<String> processingStatuses = JsonPath.read(
                json,
                "$.components.schemas.AcquisitionAnalysisResponse" +
                        ".properties.processingStatus.enum"
        );

        assertEquals(
                Set.of(
                        "PENDING",
                        "COMPLETED",
                        "FAILED"
                ),
                Set.copyOf(processingStatuses)
        );

        Map<String, Object> analysisProperties =
                schemaProperties(
                        json,
                        "AcquisitionAnalysisResponse"
                );

        String categorySchemaName = arrayItemSchemaName(
                analysisProperties.get("suggestedCategories")
        );

        String duplicateSchemaName = arrayItemSchemaName(
                analysisProperties.get("duplicateCandidates")
        );

        assertSchemaProperties(
                json,
                categorySchemaName,
                Set.of(
                        "code",
                        "name",
                        "confidence"
                )
        );

        assertSchemaProperties(
                json,
                duplicateSchemaName,
                Set.of(
                        "titleId",
                        "title",
                        "similarity",
                        "reason"
                )
        );

        assertSchemaProperties(
                json,
                "PurchaseSuggestionReviewRequest",
                Set.of(
                        "decision",
                        "reviewNotes",
                        "reviewedAiResultId",
                        "confirmedCategoryCodes",
                        "confirmedDuplicateTitleIds"
                )
        );

        List<String> requiredReviewFields = JsonPath.read(
                json,
                "$.components.schemas.PurchaseSuggestionReviewRequest.required"
        );

        assertEquals(
                Set.of(
                        "decision",
                        "confirmedCategoryCodes",
                        "confirmedDuplicateTitleIds"
                ),
                Set.copyOf(requiredReviewFields)
        );

        List<String> allowedDecisions = JsonPath.read(
                json,
                "$.components.schemas.PurchaseSuggestionReviewRequest" +
                        ".properties.decision.enum"
        );

        assertEquals(
                Set.of("APPROVED", "REJECTED"),
                Set.copyOf(allowedDecisions)
        );

        Map<String, Object> reviewProperties =
                schemaProperties(
                        json,
                        "PurchaseSuggestionReviewRequest"
                );

        Map<String, Object> categorySelection =
                castMap(
                        reviewProperties.get(
                                "confirmedCategoryCodes"
                        )
                );

        Map<String, Object> duplicateSelection =
                castMap(
                        reviewProperties.get(
                                "confirmedDuplicateTitleIds"
                        )
                );

        assertEquals(
                "array",
                categorySelection.get("type")
        );

        assertEquals(
                "array",
                duplicateSelection.get("type")
        );

        assertEquals(
                "string",
                castMap(categorySelection.get("items"))
                        .get("type")
        );

        assertEquals(
                "integer",
                castMap(duplicateSelection.get("items"))
                        .get("type")
        );
    }

    @Test
    void protectedOperationsDocumentForbiddenProblemDetail()
            throws Exception {

        String json = specification();
        int protectedCount = 0;
        int publicCount = 0;

        for (var pathEntry : pathsOf(json).entrySet()) {
            String path = pathEntry.getKey();

            for (String method : pathEntry.getValue().keySet()) {
                if (!HTTP_METHODS.contains(method)) {
                    continue;
                }

                boolean publicRead = "get".equals(method)
                        && path.startsWith("/api/v1/book-titles");

                if (publicRead) {
                    assertNoResponse(json, path, method, "403");
                    publicCount++;
                } else {
                    assertProblemDetailResponse(json, path, method, "403");
                    assertResponse(json, path, method, "302");
                    protectedCount++;
                }
            }
        }

        assertEquals(19, protectedCount);
        assertEquals(4, publicCount);
    }

    @Test
    void allOperationsHaveUniqueMeaningfulIdentifiers()
            throws Exception {

        Map<String, Map<String, Object>> paths =
                pathsOf(specification());

        Set<String> operationIds = new HashSet<>();

        for (Map<String, Object> path : paths.values()) {
            for (Map.Entry<String, Object> entry
                    : path.entrySet()) {

                if (!HTTP_METHODS.contains(entry.getKey())) {
                    continue;
                }

                Map<String, Object> operation =
                        castMap(entry.getValue());

                String operationId =
                        (String) operation.get("operationId");

                assertNotNull(operationId);
                assertFalse(operationId.isBlank());

                assertTrue(
                        operationIds.add(operationId),
                        "Duplicate operationId: " + operationId
                );
            }
        }

        assertEquals(23, operationIds.size());

        assertTrue(operationIds.contains("createBookTitle"));
        assertTrue(operationIds.contains("releaseBookCopy"));
        assertTrue(operationIds.contains("deleteBookCopy"));

        assertTrue(operationIds.contains("submitPurchaseSuggestion"));
        assertTrue(operationIds.contains("getMyPurchaseSuggestions"));
        assertTrue(operationIds.contains("getMyPurchaseSuggestion"));

        assertTrue(operationIds.contains("getPendingAcquisitions"));
        assertTrue(operationIds.contains("getAcquisitionDetails"));
        assertTrue(operationIds.contains("getAcquisitionCategories"));

        assertTrue(operationIds.contains("createAcquisitionAnalysis"));
        assertTrue(operationIds.contains("getAcquisitionAnalysisHistory"));
        assertTrue(operationIds.contains("getAcquisitionAnalysis"));

        assertTrue(operationIds.contains("reviewAcquisition"));
    }

    private void assertRequiredJsonRequest(
            String json,
            String path,
            String method,
            String schemaName
    ) {
        Map<String, Object> operation =
                operation(json, path, method);

        Map<String, Object> requestBody =
                castMap(operation.get("requestBody"));

        assertNotNull(requestBody);

        assertEquals(
                Boolean.TRUE,
                requestBody.get("required")
        );

        Map<String, Object> content =
                castMap(requestBody.get("content"));

        assertNotNull(content);

        Map<String, Object> jsonContent =
                castMap(content.get("application/json"));

        assertNotNull(jsonContent);

        Map<String, Object> schema =
                castMap(jsonContent.get("schema"));

        assertNotNull(schema);

        assertEquals(
                "#/components/schemas/" + schemaName,
                schema.get("$ref")
        );
    }

    private void assertLocationHeader(
            String json,
            String path
    ) {
        Map<String, Object> createdResponse =
                response(
                        json,
                        path,
                        "post",
                        "201"
                );

        Map<String, Object> headers =
                castMap(createdResponse.get("headers"));

        assertNotNull(headers);
        assertTrue(headers.containsKey("Location"));
    }

    private void assertResponseSchema(
            String json,
            String path,
            String method,
            String responseCode,
            String schemaName
    ) {
        Map<String, Object> schema = responseSchema(
                json,
                path,
                method,
                responseCode
        );

        assertEquals(
                "#/components/schemas/" + schemaName,
                schema.get("$ref")
        );
    }

    private Map<String, Object> responseSchema(
            String json,
            String path,
            String method,
            String responseCode
    ) {
        Map<String, Object> response =
                response(
                        json,
                        path,
                        method,
                        responseCode
                );

        Map<String, Object> content =
                castMap(response.get("content"));

        assertNotNull(content);

        Map<String, Object> jsonContent =
                castMap(content.get("application/json"));

        assertNotNull(jsonContent);

        Map<String, Object> schema =
                castMap(jsonContent.get("schema"));

        assertNotNull(schema);

        return schema;
    }

    private void assertProblemDetailResponse(
            String json,
            String path,
            String method,
            String responseCode
    ) {
        Map<String, Object> response =
                response(
                        json,
                        path,
                        method,
                        responseCode
                );

        Map<String, Object> content =
                castMap(response.get("content"));

        assertNotNull(content);

        Map<String, Object> problemContent =
                castMap(
                        content.get("application/problem+json")
                );

        assertNotNull(problemContent);

        Map<String, Object> schema =
                castMap(problemContent.get("schema"));

        assertNotNull(schema);

        assertEquals(
                "#/components/schemas/ProblemDetail",
                schema.get("$ref")
        );
    }

    private Map<String, Object> response(
            String json,
            String path,
            String method,
            String responseCode
    ) {
        Map<String, Object> operation =
                operation(
                        json,
                        path,
                        method
                );

        Map<String, Object> responses =
                castMap(operation.get("responses"));

        assertNotNull(responses);

        Map<String, Object> result =
                castMap(responses.get(responseCode));

        assertNotNull(
                result,
                "Missing HTTP " + responseCode
                        + " for "
                        + method.toUpperCase()
                        + " " + path
        );

        return result;
    }

    private void assertSchemaProperties(
            String json,
            String schemaName,
            Set<String> expectedProperties
    ) {
        assertEquals(
                expectedProperties,
                schemaProperties(json, schemaName).keySet(),
                "Unexpected properties in " + schemaName
        );
    }

    private Map<String, Object> schemaProperties(
            String json,
            String schemaName
    ) {
        return JsonPath.read(
                json,
                "$.components.schemas['"
                        + schemaName
                        + "'].properties"
        );
    }

    private String arrayItemSchemaName(
            Object arrayDefinition
    ) {
        Map<String, Object> arraySchema =
                castMap(arrayDefinition);

        assertNotNull(arraySchema);

        assertEquals(
                "array",
                arraySchema.get("type")
        );

        Map<String, Object> itemSchema =
                castMap(arraySchema.get("items"));

        return referencedSchemaName(itemSchema);
    }

    private String referencedSchemaName(
            Map<String, Object> property
    ) {
        assertNotNull(property);

        String reference =
                (String) property.get("$ref");

        assertNotNull(reference);

        assertTrue(
                reference.startsWith(
                        "#/components/schemas/"
                )
        );

        return reference.substring(
                reference.lastIndexOf('/') + 1
        );
    }

    private void assertSessionCookie(
            Map<String, Object> operation
    ) {
        List<Map<String, Object>> security =
                castList(operation.get("security"));

        assertNotNull(security);

        assertTrue(
                security.stream().anyMatch(
                        item -> item.containsKey("sessionCookie")
                )
        );
    }

    private void assertRequiredCsrfHeader(
            Map<String, Object> operation
    ) {
        List<Map<String, Object>> parameters =
                castList(operation.get("parameters"));

        assertNotNull(parameters);

        assertTrue(
                parameters.stream()
                        .anyMatch(this::isRequiredCsrfHeader)
        );
    }

    private void assertNoRequiredCsrfHeader(
            Map<String, Object> operation
    ) {
        List<Map<String, Object>> parameters =
                castList(operation.get("parameters"));

        if (parameters != null) {
            assertFalse(
                    parameters.stream()
                            .anyMatch(this::isRequiredCsrfHeader)
            );
        }
    }

    private boolean isRequiredCsrfHeader(
            Map<String, Object> parameter
    ) {
        return "X-CSRF-TOKEN".equals(parameter.get("name"))
                && "header".equals(parameter.get("in"))
                && Boolean.TRUE.equals(parameter.get("required"));
    }

    private String specification() throws Exception {
        MvcResult result = mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON
                ))
                .andReturn();

        return result.getResponse().getContentAsString();
    }

    private Map<String, Map<String, Object>> pathsOf(
            String json
    ) {
        return JsonPath.parse(json).read("$.paths");
    }

    private void assertResponses(
            String json,
            String path,
            String method,
            String... responseCodes
    ) {
        for (String responseCode : responseCodes) {
            assertResponse(
                    json,
                    path,
                    method,
                    responseCode
            );
        }
    }

    private void assertResponse(
            String json,
            String path,
            String method,
            String responseCode
    ) {
        Map<String, Object> operation =
                operation(json, path, method);

        Map<String, Object> responses =
                castMap(operation.get("responses"));

        assertTrue(
                responses.containsKey(responseCode),
                method.toUpperCase() + " " + path
                        + " must document HTTP " + responseCode
        );
    }

    private void assertNoResponse(
            String json,
            String path,
            String method,
            String responseCode
    ) {
        Map<String, Object> operation =
                operation(json, path, method);

        Map<String, Object> responses =
                castMap(operation.get("responses"));

        assertFalse(
                responses.containsKey(responseCode),
                method.toUpperCase() + " " + path
                        + " must not document HTTP " + responseCode
        );
    }

    private Map<String, Object> operation(
            String json,
            String path,
            String method
    ) {
        Map<String, Map<String, Object>> paths =
                pathsOf(json);

        Map<String, Object> pathDefinition =
                paths.get(path);

        assertNotNull(
                pathDefinition,
                "Missing path: " + path
        );

        Object operation = pathDefinition.get(method);

        assertNotNull(
                operation,
                "Missing operation: " + method + " " + path
        );

        return castMap(operation);
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> castMap(Object value) {
        return (Map<String, Object>) value;
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> castList(Object value) {
        return (List<Map<String, Object>>) value;
    }
}