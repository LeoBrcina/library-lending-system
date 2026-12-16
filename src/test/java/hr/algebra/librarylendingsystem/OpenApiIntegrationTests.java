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

    private static final Set<String> EXPECTED_PATHS = Set.of(
            "/api/v1/book-titles",
            "/api/v1/book-titles/{id}",
            "/api/v1/book-titles/{id}/deactivate",
            "/api/v1/book-titles/{bookTitleId}/copies",
            "/api/v1/book-titles/{bookTitleId}/copies/{copyId}",
            "/api/v1/book-titles/{bookTitleId}/copies/{copyId}/release",
            "/api/v1/book-titles/{bookTitleId}/copies/{copyId}/withdraw"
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

        assertEquals(13, operationCount);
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

        assertNoResponse(json,
                "/api/v1/book-titles",
                "post", "200");

        assertNoResponse(json,
                "/api/v1/book-titles/{id}",
                "delete", "200");

        assertNoResponse(json, copy, "delete", "200");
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

        Map<String, Map<String, Object>> paths = pathsOf(json);

        int writeCount = 0;

        for (Map<String, Object> path : paths.values()) {
            for (Map.Entry<String, Object> entry : path.entrySet()) {
                String method = entry.getKey();

                if (!HTTP_METHODS.contains(method)) {
                    continue;
                }

                Map<String, Object> operation =
                        castMap(entry.getValue());

                if ("get".equals(method)) {
                    assertFalse(operation.containsKey("security"));
                    continue;
                }

                writeCount++;

                List<Map<String, Object>> security =
                        castList(operation.get("security"));

                assertNotNull(security);
                assertTrue(
                        security.stream().anyMatch(
                                item -> item.containsKey("sessionCookie")
                        )
                );

                List<Map<String, Object>> parameters =
                        castList(operation.get("parameters"));

                assertNotNull(parameters);

                assertTrue(
                        parameters.stream().anyMatch(
                                parameter ->
                                        "X-CSRF-TOKEN".equals(
                                                parameter.get("name")
                                        )
                                                && "header".equals(
                                                parameter.get("in")
                                        )
                                                && Boolean.TRUE.equals(
                                                parameter.get("required")
                                        )
                        )
                );
            }
        }

        assertEquals(9, writeCount);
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
    }

    @Test
    void allOperationsHaveUniqueMeaningfulIdentifiers()
            throws Exception {

        Map<String, Map<String, Object>> paths =
                pathsOf(specification());

        Set<String> operationIds = new HashSet<>();

        for (Map<String, Object> path : paths.values()) {
            for (Map.Entry<String, Object> entry : path.entrySet()) {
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

        assertEquals(13, operationIds.size());
        assertTrue(operationIds.contains("createBookTitle"));
        assertTrue(operationIds.contains("releaseBookCopy"));
        assertTrue(operationIds.contains("deleteBookCopy"));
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
        Map<String, Map<String, Object>> paths = pathsOf(json);
        Map<String, Object> pathDefinition = paths.get(path);

        assertNotNull(pathDefinition, "Missing path: " + path);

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