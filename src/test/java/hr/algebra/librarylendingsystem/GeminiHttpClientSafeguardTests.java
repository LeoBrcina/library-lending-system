
package hr.algebra.librarylendingsystem;

import hr.algebra.librarylendingsystem.service.ai.PurchaseSuggestionAnalysisInput;
import hr.algebra.librarylendingsystem.service.ai.gemini.GeminiHttpClient;
import hr.algebra.librarylendingsystem.service.ai.gemini.GeminiPromptFactory;
import hr.algebra.librarylendingsystem.service.ai.gemini.GeminiProperties;
import hr.algebra.librarylendingsystem.service.ai.gemini.GeminiProviderException;
import hr.algebra.librarylendingsystem.service.ai.gemini.GeminiProviderException.Reason;
import hr.algebra.librarylendingsystem.service.ai.gemini.GeminiRequestFactory;
import hr.algebra.librarylendingsystem.service.ai.gemini.GeminiResponseParser;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.time.Duration;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.ExpectedCount.once;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class GeminiHttpClientSafeguardTests {

    private static final String ENDPOINT =
            "https://generativelanguage.googleapis.com/v1/interactions";

    private static final String EMPTY_OUTPUT = """
            {
                "suggestedCategories": [],
                "duplicateCandidates": []
            }
            """;

    private JsonMapper jsonMapper;

    private RestClient.Builder builder;

    private MockRestServiceServer server;

    private PurchaseSuggestionAnalysisInput input;

    @BeforeEach
    void setUp() {

        jsonMapper = JsonMapper.builder().build();

        builder = RestClient.builder();

        server = MockRestServiceServer
                .bindTo(builder)
                .build();

        input = new PurchaseSuggestionAnalysisInput(
                "Clean Code",
                "A book about software development.",
                List.of(),
                List.of()
        );
    }

    @AfterEach
    void verifyRequests() {

        server.verify();
    }

    @Test
    void successfulRequestConsumesQuota() {

        GeminiHttpClient client =
                createClient(1, 1);

        expectSuccessfulRequest();

        assertSuccessfulAnalysis(client);

        assertFailure(
                client,
                Reason.RATE_LIMITED
        );
    }

    @Test
    void repeatedLocallyRejectedRequestsNeverReachTransport() {

        GeminiHttpClient client =
                createClient(1, 1);

        expectSuccessfulRequest();

        assertSuccessfulAnalysis(client);

        for (int i = 0; i < 10; i++) {

            assertFailure(
                    client,
                    Reason.RATE_LIMITED
            );
        }
    }

    @Test
    void httpFailureConsumesQuota() {

        GeminiHttpClient client =
                createClient(1, 1);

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

        assertFailure(
                client,
                Reason.RATE_LIMITED
        );
    }

    @Test
    void httpFailureReleasesConcurrencyPermit() {

        GeminiHttpClient client =
                createClient(2, 2);

        server.expect(
                        once(),
                        requestTo(ENDPOINT)
                )
                .andRespond(
                        withStatus(
                                HttpStatus.SERVICE_UNAVAILABLE
                        )
                );

        expectSuccessfulRequest();

        assertFailure(
                client,
                Reason.SERVICE_UNAVAILABLE
        );

        assertSuccessfulAnalysis(client);

        assertFailure(
                client,
                Reason.RATE_LIMITED
        );
    }

    @Test
    void providerRateLimitConsumesLocalQuota() {

        GeminiHttpClient client =
                createClient(1, 1);

        server.expect(
                        once(),
                        requestTo(ENDPOINT)
                )
                .andRespond(
                        withStatus(
                                HttpStatus.TOO_MANY_REQUESTS
                        )
                );

        assertFailure(
                client,
                Reason.RATE_LIMITED
        );

        assertFailure(
                client,
                Reason.RATE_LIMITED
        );
    }

    @Test
    void transportFailureReleasesConcurrencyPermit() {

        GeminiHttpClient client =
                createClient(2, 2);

        server.expect(
                        once(),
                        requestTo(ENDPOINT)
                )
                .andRespond(request -> {

                    throw new IOException(
                            "Simulated transport failure"
                    );
                });

        expectSuccessfulRequest();

        assertFailure(
                client,
                Reason.TRANSPORT_FAILURE
        );

        assertSuccessfulAnalysis(client);

        assertFailure(
                client,
                Reason.RATE_LIMITED
        );
    }

    @Test
    void parserFailureReleasesConcurrencyPermit() {

        GeminiHttpClient client =
                createClient(2, 2);

        server.expect(
                        once(),
                        requestTo(ENDPOINT)
                )
                .andRespond(
                        withSuccess(
                                completedResponse("{}"),
                                MediaType.APPLICATION_JSON
                        )
                );

        expectSuccessfulRequest();

        assertFailure(
                client,
                Reason.INVALID_OUTPUT
        );

        assertSuccessfulAnalysis(client);

        assertFailure(
                client,
                Reason.RATE_LIMITED
        );
    }

    @Test
    void incompleteInteractionConsumesQuota() {

        GeminiHttpClient client =
                createClient(1, 1);

        server.expect(
                        once(),
                        requestTo(ENDPOINT)
                )
                .andRespond(
                        withSuccess(
                                """
                                {
                                    "status": "incomplete",
                                    "steps": []
                                }
                                """,
                                MediaType.APPLICATION_JSON
                        )
                );

        assertFailure(
                client,
                Reason.INCOMPLETE_INTERACTION
        );

        assertFailure(
                client,
                Reason.RATE_LIMITED
        );
    }

    @Test
    void invalidInputDoesNotConsumeQuota() {

        GeminiHttpClient client =
                createClient(1, 1);

        expectSuccessfulRequest();

        assertThatThrownBy(
                () -> client.analyze(null)
        ).isInstanceOf(NullPointerException.class);

        assertSuccessfulAnalysis(client);

        assertFailure(
                client,
                Reason.RATE_LIMITED
        );
    }

    @Test
    void sequentialRequestsReuseReleasedConcurrencyCapacity() {

        GeminiHttpClient client =
                createClient(3, 3);

        expectSuccessfulRequest();
        expectSuccessfulRequest();
        expectSuccessfulRequest();

        assertSuccessfulAnalysis(client);
        assertSuccessfulAnalysis(client);
        assertSuccessfulAnalysis(client);

        assertFailure(
                client,
                Reason.RATE_LIMITED
        );
    }

    private GeminiHttpClient createClient(
            int perMinute,
            int perDay
    ) {

        GeminiProperties properties =
                new GeminiProperties(
                        "synthetic-test-key",
                        "gemini-3.5-flash-lite",
                        Duration.ofSeconds(5),
                        Duration.ofSeconds(30),
                        2048,
                        1,
                        perMinute,
                        perDay
                );

        GeminiRequestFactory requestFactory =
                new GeminiRequestFactory(
                        properties,
                        new GeminiPromptFactory(jsonMapper)
                );

        return new GeminiHttpClient(
                builder.build(),
                properties,
                requestFactory,
                new GeminiResponseParser()
        );
    }

    private void expectSuccessfulRequest() {

        server.expect(
                        once(),
                        requestTo(ENDPOINT)
                )
                .andRespond(
                        withSuccess(
                                completedResponse(EMPTY_OUTPUT),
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

    private void assertSuccessfulAnalysis(
            GeminiHttpClient client
    ) {

        var response = client.analyze(input);

        assertThat(
                response.output().suggestedCategories()
        ).isEmpty();

        assertThat(
                response.output().duplicateCandidates()
        ).isEmpty();
    }

    private void assertFailure(
            GeminiHttpClient client,
            Reason reason
    ) {

        assertThatThrownBy(
                () -> client.analyze(input)
        )
                .isInstanceOfSatisfying(
                        GeminiProviderException.class,
                        exception ->
                                assertThat(
                                        exception.getReason()
                                ).isEqualTo(reason)
                );
    }
}
