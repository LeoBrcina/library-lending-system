
package hr.algebra.librarylendingsystem;

import hr.algebra.librarylendingsystem.service.ai.PurchaseSuggestionAnalysisInput;
import hr.algebra.librarylendingsystem.service.ai.PurchaseSuggestionAnalysisInput.CatalogCandidate;
import hr.algebra.librarylendingsystem.service.ai.PurchaseSuggestionAnalysisInput.CategoryCandidate;
import hr.algebra.librarylendingsystem.service.ai.gemini.GeminiHttpClient;
import hr.algebra.librarylendingsystem.service.ai.gemini.GeminiParsedResponse;
import hr.algebra.librarylendingsystem.service.ai.gemini.GeminiPromptFactory;
import hr.algebra.librarylendingsystem.service.ai.gemini.GeminiProperties;
import hr.algebra.librarylendingsystem.service.ai.gemini.GeminiProviderException;
import hr.algebra.librarylendingsystem.service.ai.gemini.GeminiProviderException.Reason;
import hr.algebra.librarylendingsystem.service.ai.gemini.GeminiRequestFactory;
import hr.algebra.librarylendingsystem.service.ai.gemini.GeminiResponseParser;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.mock.http.client.MockClientHttpResponse;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.net.SocketTimeoutException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.ExpectedCount.once;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

class GeminiHttpClientTests {

    private static final String ENDPOINT =
            "https://generativelanguage.googleapis.com/v1/interactions";

    private static final String TEST_API_KEY =
            "synthetic-gemini-api-key";

    private static final String SENSITIVE_ERROR =
            "synthetic-sensitive-provider-error";

    private static final int MAX_RESPONSE_BYTES =
            256 * 1024;

    private static final String VALID_OUTPUT = """
            {
                "suggestedCategories": [
                    {
                        "code": "TECHNOLOGY_COMPUTING",
                        "confidence": 0.95
                    }
                ],
                "duplicateCandidates": [
                    {
                        "titleId": 42,
                        "similarity": 0.98,
                        "reason": "The title and author match."
                    }
                ]
            }
            """;

    private static final String EMPTY_OUTPUT = """
            {
                "suggestedCategories": [],
                "duplicateCandidates": []
            }
            """;

    private JsonMapper jsonMapper;
    private RestClient.Builder restClientBuilder;
    private MockRestServiceServer server;
    private GeminiHttpClient client;
    private PurchaseSuggestionAnalysisInput input;

    @BeforeEach
    void setUp() {

        jsonMapper = JsonMapper.builder().build();

        restClientBuilder = RestClient.builder();

        server = MockRestServiceServer
                .bindTo(restClientBuilder)
                .build();

        client = createClient(TEST_API_KEY);

        input = new PurchaseSuggestionAnalysisInput(
                "Clean Code",
                "A book about maintainable Java applications.",
                List.of(
                        new CategoryCandidate(
                                "TECHNOLOGY_COMPUTING",
                                "Technology & Computing"
                        )
                ),
                List.of(
                        new CatalogCandidate(
                                42L,
                                "Clean Code",
                                "Robert C. Martin",
                                "9780132350884"
                        )
                )
        );
    }

    @AfterEach
    void verifyRequests() {

        server.verify();
    }

    @Test
    void successfulRequestReturnsParsedRecommendations() {

        server.expect(
                        once(),
                        requestTo(ENDPOINT)
                )
                .andExpect(method(HttpMethod.POST))
                .andExpect(
                        header(
                                "x-goog-api-key",
                                TEST_API_KEY
                        )
                )
                .andExpect(
                        content().contentType(
                                MediaType.APPLICATION_JSON
                        )
                )
                .andRespond(
                        withSuccess(
                                completedResponse(VALID_OUTPUT),
                                MediaType.APPLICATION_JSON
                        )
                );

        GeminiParsedResponse response =
                client.analyze(input);

        assertThat(response.reportedModel())
                .isEqualTo("gemini-3.5-flash-lite");

        assertThat(
                response.output().suggestedCategories()
        ).hasSize(1);

        var category = response.output()
                .suggestedCategories().getFirst();

        assertThat(category.code())
                .isEqualTo("TECHNOLOGY_COMPUTING");

        assertThat(category.confidence())
                .isEqualTo(0.95);

        var duplicate = response.output()
                .duplicateCandidates().getFirst();

        assertThat(duplicate.titleId())
                .isEqualTo(42L);

        assertThat(duplicate.similarity())
                .isEqualTo(0.98);
    }

    @Test
    void requestUsesJsonAcceptHeader() {

        server.expect(requestTo(ENDPOINT))
                .andExpect(
                        header(
                                HttpHeaders.ACCEPT,
                                MediaType.APPLICATION_JSON_VALUE
                        )
                )
                .andRespond(
                        withSuccess(
                                completedResponse(EMPTY_OUTPUT),
                                MediaType.APPLICATION_JSON
                        )
                );

        client.analyze(input);
    }

    @Test
    void requestUsesConfiguredModelAndOutputLimit() {

        server.expect(requestTo(ENDPOINT))
                .andExpect(
                        jsonPath("$.model")
                                .value("gemini-3.5-flash-lite")
                )
                .andExpect(
                        jsonPath(
                                "$.generation_config.max_output_tokens"
                        ).value(2048)
                )
                .andRespond(
                        withSuccess(
                                completedResponse(EMPTY_OUTPUT),
                                MediaType.APPLICATION_JSON
                        )
                );

        client.analyze(input);
    }

    @Test
    void requestPreservesStatelessExecutionSettings() {

        server.expect(requestTo(ENDPOINT))
                .andExpect(
                        jsonPath("$.store").value(false)
                )
                .andExpect(
                        jsonPath("$.stream").value(false)
                )
                .andExpect(
                        jsonPath("$.background").value(false)
                )
                .andExpect(
                        jsonPath("$.tools").isEmpty()
                )
                .andExpect(
                        jsonPath("$.previous_interaction_id")
                                .doesNotExist()
                )
                .andRespond(
                        withSuccess(
                                completedResponse(EMPTY_OUTPUT),
                                MediaType.APPLICATION_JSON
                        )
                );

        client.analyze(input);
    }

    @Test
    void requestIncludesStructuredResponseSchema() {

        server.expect(requestTo(ENDPOINT))
                .andExpect(
                        jsonPath("$.response_format.type")
                                .value("text")
                )
                .andExpect(
                        jsonPath("$.response_format.mime_type")
                                .value("application/json")
                )
                .andExpect(
                        jsonPath(
                                "$.response_format.schema.properties"
                                        + ".suggestedCategories.maxItems"
                        ).value(3)
                )
                .andExpect(
                        jsonPath(
                                "$.response_format.schema.properties"
                                        + ".duplicateCandidates.maxItems"
                        ).value(5)
                )
                .andRespond(
                        withSuccess(
                                completedResponse(EMPTY_OUTPUT),
                                MediaType.APPLICATION_JSON
                        )
                );

        client.analyze(input);
    }

    @Test
    void requestBodyContainsSerializedAnalysisInput() {

        server.expect(requestTo(ENDPOINT))
                .andExpect(request -> {

                    var mockRequest =
                            (org.springframework.mock.http.client
                                    .MockClientHttpRequest) request;

                    JsonNode body = jsonMapper.readTree(
                            mockRequest.getBodyAsString()
                    );

                    JsonNode analysisData =
                            jsonMapper.readTree(
                                    body.path("input").asText()
                            );

                    assertThat(
                            analysisData.path("suggestedTitle")
                                    .asText()
                    ).isEqualTo("Clean Code");

                    assertThat(
                            analysisData.path("catalogCandidates")
                                    .get(0)
                                    .path("titleId")
                                    .asLong()
                    ).isEqualTo(42L);

                    assertThat(analysisData.size())
                            .isEqualTo(4);
                })
                .andRespond(
                        withSuccess(
                                completedResponse(EMPTY_OUTPUT),
                                MediaType.APPLICATION_JSON
                        )
                );

        client.analyze(input);
    }

    @Test
    void apiKeyIsNotIncludedInUrlOrRequestBody() {

        server.expect(requestTo(ENDPOINT))
                .andExpect(request -> {

                    var mockRequest =
                            (org.springframework.mock.http.client
                                    .MockClientHttpRequest) request;

                    assertThat(
                            request.getURI().toString()
                    ).doesNotContain(TEST_API_KEY);

                    assertThat(
                            mockRequest.getBodyAsString()
                    ).doesNotContain(TEST_API_KEY);

                    assertThat(
                            request.getURI().getQuery()
                    ).isNull();
                })
                .andRespond(
                        withSuccess(
                                completedResponse(EMPTY_OUTPUT),
                                MediaType.APPLICATION_JSON
                        )
                );

        client.analyze(input);
    }

    @Test
    void missingApiKeyFailsWithoutSendingRequest() {

        GeminiHttpClient clientWithoutKey =
                createClient("");

        assertFailure(
                clientWithoutKey,
                Reason.MISSING_API_KEY
        );
    }

    @Test
    void blankApiKeyFailsWithoutSendingRequest() {

        GeminiHttpClient clientWithoutKey =
                createClient("   ");

        assertFailure(
                clientWithoutKey,
                Reason.MISSING_API_KEY
        );
    }

    @Test
    void nullInputFailsWithoutSendingRequest() {

        assertThatThrownBy(
                () -> client.analyze(null)
        )
                .isInstanceOf(NullPointerException.class)
                .hasMessage("Analysis input is required.");
    }

    @Test
    void emptyRecommendationsAreAccepted() {

        respondWithJson(
                completedResponse(EMPTY_OUTPUT)
        );

        var output = client.analyze(input).output();

        assertThat(output.suggestedCategories())
                .isEmpty();

        assertThat(output.duplicateCandidates())
                .isEmpty();
    }

    @ParameterizedTest
    @CsvSource({
            "400, REQUEST_REJECTED",
            "401, AUTHENTICATION_FAILED",
            "403, AUTHENTICATION_FAILED",
            "404, REQUEST_REJECTED",
            "405, REQUEST_REJECTED",
            "408, SERVICE_UNAVAILABLE",
            "409, REQUEST_REJECTED",
            "413, REQUEST_REJECTED",
            "415, REQUEST_REJECTED",
            "422, REQUEST_REJECTED",
            "429, RATE_LIMITED",
            "500, SERVICE_UNAVAILABLE",
            "501, SERVICE_UNAVAILABLE",
            "502, SERVICE_UNAVAILABLE",
            "503, SERVICE_UNAVAILABLE",
            "504, SERVICE_UNAVAILABLE",
            "507, SERVICE_UNAVAILABLE"
    })
    void unsuccessfulHttpStatusesAreMapped(
            int status,
            Reason expectedReason
    ) {

        server.expect(
                        once(),
                        requestTo(ENDPOINT)
                )
                .andRespond(
                        withStatus(
                                HttpStatusCode.valueOf(status)
                        )
                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )
                                .body(
                                        "{\"error\":\""
                                                + SENSITIVE_ERROR
                                                + "\"}"
                                )
                );

        assertFailure(client, expectedReason);
    }

    @ParameterizedTest
    @ValueSource(ints = {
            301,
            302,
            303,
            307,
            308
    })
    void redirectResponsesAreRejected(
            int status
    ) {

        server.expect(
                        once(),
                        requestTo(ENDPOINT)
                )
                .andRespond(
                        withStatus(
                                HttpStatusCode.valueOf(status)
                        )
                                .location(
                                        java.net.URI.create(
                                                "https://example.test/other"
                                        )
                                )
                );

        assertFailure(
                client,
                Reason.INVALID_RESPONSE
        );
    }

    @Test
    void rateLimitedRequestIsNotRetried() {

        server.expect(
                        once(),
                        requestTo(ENDPOINT)
                )
                .andRespond(
                        withStatus(
                                HttpStatus.TOO_MANY_REQUESTS
                        )
                                .header("Retry-After", "30")
                );

        assertFailure(
                client,
                Reason.RATE_LIMITED
        );
    }

    @Test
    void serviceUnavailableRequestIsNotRetried() {

        server.expect(
                        once(),
                        requestTo(ENDPOINT)
                )
                .andRespond(
                        withStatus(
                                HttpStatus.SERVICE_UNAVAILABLE
                        )
                );

        assertFailure(
                client,
                Reason.SERVICE_UNAVAILABLE
        );
    }

    @Test
    void transportFailureIsSanitized() {

        server.expect(
                        once(),
                        requestTo(ENDPOINT)
                )
                .andRespond(request -> {

                    throw new java.io.IOException(
                            SENSITIVE_ERROR
                    );
                });

        assertFailure(
                client,
                Reason.TRANSPORT_FAILURE
        );
    }

    @Test
    void readTimeoutIsSanitizedWithoutRetry() {

        server.expect(
                        once(),
                        requestTo(ENDPOINT)
                )
                .andRespond(request -> {

                    throw new SocketTimeoutException(
                            SENSITIVE_ERROR
                    );
                });

        assertFailure(
                client,
                Reason.TRANSPORT_FAILURE
        );
    }

    @Test
    void nonJsonSuccessfulResponseIsRejected() {

        server.expect(requestTo(ENDPOINT))
                .andRespond(
                        withSuccess(
                                "<html>Unexpected response</html>",
                                MediaType.TEXT_HTML
                        )
                );

        assertFailure(
                client,
                Reason.INVALID_RESPONSE
        );
    }

    @Test
    void missingContentTypeIsRejected() {

        server.expect(requestTo(ENDPOINT))
                .andRespond(
                        withStatus(HttpStatus.OK)
                                .body(
                                        completedResponse(
                                                VALID_OUTPUT
                                        )
                                )
                );

        assertFailure(
                client,
                Reason.INVALID_RESPONSE
        );
    }

    @Test
    void jsonContentTypeWithCharsetIsAccepted() {

        server.expect(requestTo(ENDPOINT))
                .andRespond(
                        withSuccess(
                                completedResponse(VALID_OUTPUT),
                                MediaType.parseMediaType(
                                        "application/json;charset=UTF-8"
                                )
                        )
                );

        assertThat(
                client.analyze(input)
                        .output()
                        .suggestedCategories()
        ).hasSize(1);
    }

    @Test
    void emptySuccessfulResponseIsRejected() {

        respondWithJson("");

        assertFailure(
                client,
                Reason.INVALID_RESPONSE
        );
    }

    @Test
    void noContentResponseIsRejected() {

        server.expect(requestTo(ENDPOINT))
                .andRespond(
                        withStatus(HttpStatus.NO_CONTENT)
                );

        assertFailure(
                client,
                Reason.INVALID_RESPONSE
        );
    }

    @Test
    void malformedJsonResponseIsRejectedByParser() {

        respondWithJson(
                "{" + SENSITIVE_ERROR
        );

        assertFailure(
                client,
                Reason.INVALID_RESPONSE
        );
    }

    @Test
    void incompleteInteractionPreservesParserFailureReason() {

        respondWithJson("""
                {
                    "status": "incomplete",
                    "steps": []
                }
                """);

        assertFailure(
                client,
                Reason.INCOMPLETE_INTERACTION
        );
    }

    @Test
    void missingOutputPreservesParserFailureReason() {

        respondWithJson("""
                {
                    "status": "completed",
                    "steps": []
                }
                """);

        assertFailure(
                client,
                Reason.MISSING_OUTPUT
        );
    }

    @Test
    void invalidOutputPreservesParserFailureReason() {

        respondWithJson(
                completedResponse("{}")
        );

        assertFailure(
                client,
                Reason.INVALID_OUTPUT
        );
    }

    @Test
    void oversizedDeclaredContentLengthIsRejected() {

        server.expect(requestTo(ENDPOINT))
                .andRespond(
                        withSuccess(
                                completedResponse(VALID_OUTPUT),
                                MediaType.APPLICATION_JSON
                        )
                                .header(
                                        HttpHeaders.CONTENT_LENGTH,
                                        String.valueOf(
                                                MAX_RESPONSE_BYTES + 1
                                        )
                                )
                );

        assertFailure(
                client,
                Reason.INVALID_RESPONSE
        );
    }

    @Test
    void oversizedBodyWithoutContentLengthIsRejected() {

        byte[] oversizedBody =
                "A".repeat(
                        MAX_RESPONSE_BYTES + 1
                ).getBytes(StandardCharsets.UTF_8);

        server.expect(requestTo(ENDPOINT))
                .andRespond(request -> {

                    MockClientHttpResponse response =
                            new MockClientHttpResponse(
                                    oversizedBody,
                                    HttpStatus.OK
                            );

                    response.getHeaders().setContentType(
                            MediaType.APPLICATION_JSON
                    );

                    response.getHeaders().remove(
                            HttpHeaders.CONTENT_LENGTH
                    );

                    return response;
                });

        assertFailure(
                client,
                Reason.INVALID_RESPONSE
        );
    }

    @Test
    void responseExactlyAtByteLimitIsAccepted() {

        String baseResponse =
                completedResponse(EMPTY_OUTPUT);

        int remainingBytes =
                MAX_RESPONSE_BYTES
                        - baseResponse.getBytes(
                        StandardCharsets.UTF_8
                ).length;

        String response =
                baseResponse + " ".repeat(remainingBytes);

        assertThat(
                response.getBytes(StandardCharsets.UTF_8)
        ).hasSize(MAX_RESPONSE_BYTES);

        respondWithJson(response);

        assertThat(
                client.analyze(input)
                        .output()
                        .suggestedCategories()
        ).isEmpty();
    }

    @Test
    void multibyteTextIsSubjectToByteLimit() {

        String response =
                completedResponse(EMPTY_OUTPUT)
                        + "č".repeat(
                        MAX_RESPONSE_BYTES / 2
                );

        assertThat(response.length())
                .isLessThan(MAX_RESPONSE_BYTES);

        assertThat(
                response.getBytes(StandardCharsets.UTF_8).length
        ).isGreaterThan(MAX_RESPONSE_BYTES);

        server.expect(requestTo(ENDPOINT))
                .andRespond(request -> {

                    MockClientHttpResponse mockResponse =
                            new MockClientHttpResponse(
                                    response.getBytes(
                                            StandardCharsets.UTF_8
                                    ),
                                    HttpStatus.OK
                            );

                    mockResponse.getHeaders().setContentType(
                            MediaType.APPLICATION_JSON
                    );

                    return mockResponse;
                });

        assertFailure(
                client,
                Reason.INVALID_RESPONSE
        );
    }

    @Test
    void malformedUtf8ResponseIsRejected() {

        byte[] malformedUtf8 = {
                (byte) 0xC3,
                (byte) 0x28
        };

        server.expect(requestTo(ENDPOINT))
                .andRespond(request -> {

                    MockClientHttpResponse response =
                            new MockClientHttpResponse(
                                    malformedUtf8,
                                    HttpStatus.OK
                            );

                    response.getHeaders().setContentType(
                            MediaType.APPLICATION_JSON
                    );

                    return response;
                });

        assertFailure(
                client,
                Reason.INVALID_RESPONSE
        );
    }

    private GeminiHttpClient createClient(String apiKey) {

        GeminiProperties properties =
                new GeminiProperties(
                        apiKey,
                        "gemini-3.5-flash-lite",
                        Duration.ofSeconds(5),
                        Duration.ofSeconds(30),
                        2048,
                        2,
                        5,
                        50
                );

        GeminiPromptFactory promptFactory =
                new GeminiPromptFactory(jsonMapper);

        GeminiRequestFactory requestFactory =
                new GeminiRequestFactory(
                        properties,
                        promptFactory
                );

        return new GeminiHttpClient(
                restClientBuilder.build(),
                properties,
                requestFactory,
                new GeminiResponseParser()
        );
    }

    private void respondWithJson(String body) {

        server.expect(requestTo(ENDPOINT))
                .andRespond(
                        withSuccess(
                                body,
                                MediaType.APPLICATION_JSON
                        )
                );
    }

    private String completedResponse(String output) {

        return jsonMapper.writeValueAsString(
                Map.of(
                        "status", "completed",
                        "model", "gemini-3.5-flash-lite",
                        "steps", List.of(
                                Map.of(
                                        "type", "model_output",
                                        "content", List.of(
                                                Map.of(
                                                        "type", "text",
                                                        "text", output
                                                )
                                        )
                                )
                        )
                )
        );
    }

    private void assertFailure(
            GeminiHttpClient testedClient,
            Reason expectedReason
    ) {

        assertThatThrownBy(
                () -> testedClient.analyze(input)
        )
                .isInstanceOfSatisfying(
                        GeminiProviderException.class,
                        exception -> {

                            assertThat(
                                    exception.getReason()
                            ).isEqualTo(expectedReason);

                            assertThat(
                                    exception.getMessage()
                            ).doesNotContain(
                                    TEST_API_KEY,
                                    SENSITIVE_ERROR
                            );

                            assertThat(
                                    exception.getCause()
                            ).isNull();
                        }
                );
    }
}
