package hr.algebra.librarylendingsystem;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class PaginationOpenApiIntegrationTests {

    private static final String BOOK_TITLE_PATH =
            "/api/v1/book-titles";

    private static final String BOOK_COPY_PATH =
            "/api/v1/book-titles/{bookTitleId}/copies";

    private static final String MEMBER_SUGGESTION_PATH =
            "/api/v1/member/purchase-suggestions";

    private static final String STAFF_ACQUISITION_PATH =
            "/api/v1/staff/acquisitions";

    private static final String ACQUISITION_CATEGORIES_PATH =
            STAFF_ACQUISITION_PATH + "/categories";

    private static final String ANALYSIS_HISTORY_PATH =
            STAFF_ACQUISITION_PATH + "/{id}/analyses";

    private static final Set<String> PAGE_PROPERTIES = Set.of(
            "content",
            "page",
            "size",
            "totalElements",
            "totalPages",
            "first",
            "last"
    );

    @Autowired
    private MockMvc mockMvc;

    private String specification;

    @BeforeEach
    void loadSpecification() throws Exception {
        specification = mockMvc.perform(
                        get("/v3/api-docs")
                )
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
    }

    @Test
    void bookTitleCollectionRetainsNamedPageSchema() {
        assertCollectionResponseSchema(
                BOOK_TITLE_PATH,
                "BookTitlePageResponse"
        );

        assertPageSchema(
                "BookTitlePageResponse",
                "BookTitleSummaryResponse"
        );
    }

    @Test
    void physicalCopyCollectionUsesNamedPageSchema() {
        assertCollectionResponseSchema(
                BOOK_COPY_PATH,
                "BookCopyPageResponse"
        );

        assertPageSchema(
                "BookCopyPageResponse",
                "BookCopyResponse"
        );
    }

    @Test
    void physicalCopyCollectionDocumentsPaginationParameters() {
        List<Map<String, Object>> parameters = JsonPath.read(
                specification,
                operationPath(BOOK_COPY_PATH) + ".parameters"
        );

        Map<String, Object> page = findParameter(
                parameters,
                "page"
        );

        Map<String, Object> size = findParameter(
                parameters,
                "size"
        );

        Map<String, Object> sortBy = findParameter(
                parameters,
                "sortBy"
        );

        Map<String, Object> ascending = findParameter(
                parameters,
                "ascending"
        );

        assertEquals("query", page.get("in"));
        assertEquals("query", size.get("in"));
        assertEquals("query", sortBy.get("in"));
        assertEquals("query", ascending.get("in"));

        assertEquals("integer", schemaOf(page).get("type"));
        assertEquals("integer", schemaOf(size).get("type"));
        assertEquals("string", schemaOf(sortBy).get("type"));
        assertEquals("boolean", schemaOf(ascending).get("type"));

        assertEquals(
                "0",
                String.valueOf(schemaOf(page).get("default"))
        );

        assertEquals(
                "10",
                String.valueOf(schemaOf(size).get("default"))
        );

        assertEquals(
                "inventoryCode",
                schemaOf(sortBy).get("default")
        );

        assertEquals(
                "true",
                String.valueOf(schemaOf(ascending).get("default"))
        );

        List<?> allowedSortFields =
                (List<?>) schemaOf(sortBy).get("enum");

        assertNotNull(allowedSortFields);

        assertEquals(
                Set.of(
                        "id",
                        "inventoryCode",
                        "copyCondition",
                        "status",
                        "acquiredAt"
                ),
                Set.copyOf(allowedSortFields)
        );
    }

    @Test
    void physicalCopyCollectionDocumentsValidationErrors() {
        assertProblemDetailSchema(
                BOOK_COPY_PATH,
                "400"
        );

        assertProblemDetailSchema(
                BOOK_COPY_PATH,
                "404"
        );
    }

    @Test
    void memberSuggestionCollectionUsesNamedPageSchema() {
        assertCollectionResponseSchema(
                MEMBER_SUGGESTION_PATH,
                "PurchaseSuggestionPageResponse"
        );

        assertPageSchema(
                "PurchaseSuggestionPageResponse",
                "PurchaseSuggestionResponse"
        );
    }

    @Test
    void memberSuggestionCollectionDocumentsOnlyFixedPaginationParameters() {
        assertFixedPaginationParameters(
                MEMBER_SUGGESTION_PATH
        );
    }

    @Test
    void memberSuggestionCollectionDocumentsPaginationValidationErrors() {
        assertProblemDetailSchema(
                MEMBER_SUGGESTION_PATH,
                "400"
        );
    }

    @Test
    void memberSuggestionCollectionPreservesSessionSecurity() {
        assertSessionSecurity(
                MEMBER_SUGGESTION_PATH
        );

        assertProblemDetailSchema(
                MEMBER_SUGGESTION_PATH,
                "403"
        );
    }

    @Test
    void staffAcquisitionQueueUsesNamedPageSchema() {
        assertCollectionResponseSchema(
                STAFF_ACQUISITION_PATH,
                "AcquisitionPageResponse"
        );

        assertPageSchema(
                "AcquisitionPageResponse",
                "AcquisitionDetailsResponse"
        );
    }

    @Test
    void staffAcquisitionQueueDocumentsOnlyFixedPaginationParameters() {
        assertFixedPaginationParameters(
                STAFF_ACQUISITION_PATH
        );
    }

    @Test
    void staffAcquisitionQueueDocumentsPaginationValidationErrors() {
        assertProblemDetailSchema(
                STAFF_ACQUISITION_PATH,
                "400"
        );
    }

    @Test
    void staffAcquisitionQueuePreservesSessionSecurity() {
        assertSessionSecurity(
                STAFF_ACQUISITION_PATH
        );

        assertProblemDetailSchema(
                STAFF_ACQUISITION_PATH,
                "403"
        );
    }

    @Test
    void acquisitionCategoriesRemainAnUnpaginatedArray() {
        String schemaPath =
                operationPath(ACQUISITION_CATEGORIES_PATH)
                        + ".responses['200']"
                        + ".content['application/json']"
                        + ".schema";

        assertEquals(
                "array",
                JsonPath.read(
                        specification,
                        schemaPath + ".type"
                )
        );

        assertEquals(
                "#/components/schemas/AcquisitionCategoryResponse",
                JsonPath.read(
                        specification,
                        schemaPath + ".items['$ref']"
                )
        );
    }

    @Test
    void analysisHistoryUsesNamedPageSchema() {
        assertCollectionResponseSchema(
                ANALYSIS_HISTORY_PATH,
                "AcquisitionAnalysisPageResponse"
        );

        assertPageSchema(
                "AcquisitionAnalysisPageResponse",
                "AcquisitionAnalysisResponse"
        );
    }

    @Test
    void analysisHistoryDocumentsOnlyFixedPaginationParameters() {
        assertFixedPaginationParameters(
                ANALYSIS_HISTORY_PATH
        );
    }

    @Test
    void analysisHistoryPreservesRequiredParentIdentifier() {
        List<Map<String, Object>> parameters = JsonPath.read(
                specification,
                operationPath(ANALYSIS_HISTORY_PATH)
                        + ".parameters"
        );

        Map<String, Object> id = findParameter(
                parameters,
                "id"
        );

        assertEquals("path", id.get("in"));
        assertEquals(true, id.get("required"));

        assertEquals(
                "integer",
                schemaOf(id).get("type")
        );

        assertEquals(
                "int64",
                schemaOf(id).get("format")
        );
    }

    @Test
    void analysisHistoryDocumentsValidationAndMissingParentErrors() {
        assertProblemDetailSchema(
                ANALYSIS_HISTORY_PATH,
                "400"
        );

        assertProblemDetailSchema(
                ANALYSIS_HISTORY_PATH,
                "404"
        );
    }

    @Test
    void analysisHistoryPreservesSessionSecurity() {
        assertSessionSecurity(
                ANALYSIS_HISTORY_PATH
        );

        assertProblemDetailSchema(
                ANALYSIS_HISTORY_PATH,
                "403"
        );
    }

    private void assertSessionSecurity(
            String path
    ) {
        List<Map<String, Object>> security = JsonPath.read(
                specification,
                operationPath(path) + ".security"
        );

        assertEquals(
                List.of(
                        Map.of(
                                "sessionCookie",
                                List.of()
                        )
                ),
                security
        );
    }

    private void assertFixedPaginationParameters(
            String path
    ) {
        List<Map<String, Object>> parameters = JsonPath.read(
                specification,
                operationPath(path) + ".parameters"
        );

        Set<String> queryParameterNames = parameters.stream()
                .filter(parameter ->
                        "query".equals(parameter.get("in"))
                )
                .map(parameter ->
                        (String) parameter.get("name")
                )
                .collect(Collectors.toSet());

        assertEquals(
                Set.of("page", "size"),
                queryParameterNames
        );

        Map<String, Object> page = findParameter(
                parameters,
                "page"
        );

        Map<String, Object> size = findParameter(
                parameters,
                "size"
        );

        assertEquals("query", page.get("in"));
        assertEquals("query", size.get("in"));

        assertEquals(
                "integer",
                schemaOf(page).get("type")
        );

        assertEquals(
                "integer",
                schemaOf(size).get("type")
        );

        assertEquals(
                "0",
                String.valueOf(schemaOf(page).get("default"))
        );

        assertEquals(
                "10",
                String.valueOf(schemaOf(size).get("default"))
        );
    }

    private void assertCollectionResponseSchema(
            String path,
            String schemaName
    ) {
        String reference = JsonPath.read(
                specification,
                operationPath(path)
                        + ".responses['200']"
                        + ".content['application/json']"
                        + ".schema['$ref']"
        );

        assertEquals(
                "#/components/schemas/" + schemaName,
                reference
        );
    }

    private void assertPageSchema(
            String schemaName,
            String itemSchemaName
    ) {
        String schemaPath = "$.components.schemas['"
                + schemaName
                + "'].properties";

        Map<String, Object> properties = JsonPath.read(
                specification,
                schemaPath
        );

        assertEquals(
                PAGE_PROPERTIES,
                properties.keySet()
        );

        String contentType = JsonPath.read(
                specification,
                schemaPath + ".content.type"
        );

        assertEquals("array", contentType);

        String itemReference = JsonPath.read(
                specification,
                schemaPath + ".content.items['$ref']"
        );

        assertEquals(
                "#/components/schemas/" + itemSchemaName,
                itemReference
        );

        assertEquals(
                "integer",
                JsonPath.read(
                        specification,
                        schemaPath + ".page.type"
                )
        );

        assertEquals(
                "integer",
                JsonPath.read(
                        specification,
                        schemaPath + ".size.type"
                )
        );

        assertEquals(
                "integer",
                JsonPath.read(
                        specification,
                        schemaPath + ".totalElements.type"
                )
        );

        assertEquals(
                "integer",
                JsonPath.read(
                        specification,
                        schemaPath + ".totalPages.type"
                )
        );

        assertEquals(
                "boolean",
                JsonPath.read(
                        specification,
                        schemaPath + ".first.type"
                )
        );

        assertEquals(
                "boolean",
                JsonPath.read(
                        specification,
                        schemaPath + ".last.type"
                )
        );
    }

    private void assertProblemDetailSchema(
            String path,
            String responseCode
    ) {
        String reference = JsonPath.read(
                specification,
                operationPath(path)
                        + ".responses['" + responseCode + "']"
                        + ".content['application/problem+json']"
                        + ".schema['$ref']"
        );

        assertEquals(
                "#/components/schemas/ProblemDetail",
                reference
        );
    }

    private Map<String, Object> findParameter(
            List<Map<String, Object>> parameters,
            String name
    ) {
        return parameters.stream()
                .filter(parameter ->
                        name.equals(parameter.get("name"))
                )
                .findFirst()
                .orElseThrow(() -> new AssertionError(
                        "Missing OpenAPI parameter: " + name
                ));
    }

    private Map<?, ?> schemaOf(
            Map<String, Object> parameter
    ) {
        Map<?, ?> schema =
                (Map<?, ?>) parameter.get("schema");

        assertNotNull(schema);

        return schema;
    }

    private String operationPath(String path) {
        return "$.paths['" + path + "'].get";
    }
}