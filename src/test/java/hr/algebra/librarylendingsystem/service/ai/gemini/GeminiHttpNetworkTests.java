
package hr.algebra.librarylendingsystem.service.ai.gemini;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;
import hr.algebra.librarylendingsystem.service.ai.PurchaseSuggestionAnalysisInput;
import hr.algebra.librarylendingsystem.service.ai.gemini.GeminiProviderException.Reason;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.json.JsonMapper;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@Timeout(20)
class GeminiHttpNetworkTests {

    private static final URI GOOGLE_ENDPOINT =
            URI.create(
                    "https://generativelanguage.googleapis.com/v1/interactions"
            );

    private static final String TEST_API_KEY =
            "synthetic-network-test-key";

    private static final int MAX_RESPONSE_BYTES =
            256 * 1024;

    private static final Duration SHORT_TIMEOUT =
            Duration.ofSeconds(2);

    private static final Duration LONG_TIMEOUT =
            Duration.ofSeconds(10);

    private static final String EMPTY_OUTPUT = """
            {
                "suggestedCategories": [],
                "duplicateCandidates": []
            }
            """;

    private HttpServer server;

    private ExecutorService serverExecutor;

    private CountDownLatch releaseServer;

    private AtomicInteger requestCount;

    private URI localEndpoint;

    private JsonMapper jsonMapper;

    private PurchaseSuggestionAnalysisInput input;

    private List<HttpClient> httpClients;

    @BeforeEach
    void setUp() throws IOException {

        jsonMapper = JsonMapper.builder().build();

        requestCount = new AtomicInteger();

        releaseServer = new CountDownLatch(1);

        httpClients = new ArrayList<>();

        server = HttpServer.create(
                new InetSocketAddress(
                        "127.0.0.1",
                        0
                ),
                0
        );

        serverExecutor =
                Executors.newVirtualThreadPerTaskExecutor();

        server.setExecutor(serverExecutor);

        server.start();

        localEndpoint = URI.create(
                "http://127.0.0.1:"
                        + server.getAddress().getPort()
                        + "/v1/interactions"
        );

        input = new PurchaseSuggestionAnalysisInput(
                "Clean Code",
                "A book about software development.",
                List.of(),
                List.of()
        );
    }

    @AfterEach
    void tearDown() {

        if (releaseServer != null) {

            releaseServer.countDown();
        }

        if (httpClients != null) {

            httpClients.forEach(
                    HttpClient::shutdownNow
            );
        }

        if (server != null) {

            server.stop(0);
        }

        if (serverExecutor != null) {

            serverExecutor.shutdownNow();
        }
    }

    @Test
    void realNetworkRequestReturnsParsedResponse() {

        AtomicReference<String> receivedMethod =
                new AtomicReference<>();

        AtomicReference<String> receivedApiKey =
                new AtomicReference<>();

        AtomicReference<String> receivedBody =
                new AtomicReference<>();

        registerHandler(exchange -> {

            receivedMethod.set(
                    exchange.getRequestMethod()
            );

            receivedApiKey.set(
                    exchange.getRequestHeaders()
                            .getFirst("x-goog-api-key")
            );

            receivedBody.set(
                    new String(
                            exchange.getRequestBody()
                                    .readAllBytes(),
                            StandardCharsets.UTF_8
                    )
            );

            sendJson(
                    exchange,
                    200,
                    completedResponse()
            );
        });

        GeminiHttpClient client =
                createClient(LONG_TIMEOUT);

        GeminiParsedResponse response =
                client.analyze(input);

        assertThat(response.reportedModel())
                .isEqualTo("gemini-3.5-flash-lite");

        assertThat(
                response.output().suggestedCategories()
        ).isEmpty();

        assertThat(
                response.output().duplicateCandidates()
        ).isEmpty();

        assertThat(receivedMethod.get())
                .isEqualTo("POST");

        assertThat(receivedApiKey.get())
                .isEqualTo(TEST_API_KEY);

        assertThat(receivedBody.get())
                .contains("gemini-3.5-flash-lite")
                .doesNotContain(TEST_API_KEY);

        assertThat(requestCount.get())
                .isEqualTo(1);
    }

    @Test
    void configuredClientDisablesRedirectsAndSetsConnectTimeout() {

        GeminiProperties properties =
                properties(LONG_TIMEOUT);

        GeminiHttpConfiguration configuration =
                new GeminiHttpConfiguration();

        HttpClient httpClient =
                configuration.geminiJdkHttpClient(
                        properties
                );

        httpClients.add(httpClient);

        assertThat(httpClient.followRedirects())
                .isEqualTo(HttpClient.Redirect.NEVER);

        assertThat(httpClient.connectTimeout())
                .contains(properties.connectTimeout());
    }

    @Test
    void serverWithholdingResponseHeadersTimesOut() {

        registerHandler(exchange -> {

            exchange.getRequestBody().readAllBytes();

            awaitServerRelease();

            sendJson(
                    exchange,
                    200,
                    completedResponse()
            );
        });

        GeminiHttpClient client =
                createClient(SHORT_TIMEOUT);

        long startedAt = System.nanoTime();

        assertFailure(
                client,
                Reason.TRANSPORT_FAILURE
        );

        assertDeadlineReached(startedAt);

        assertThat(requestCount.get())
                .isEqualTo(1);
    }

    @Test
    void serverStallingAfterResponseHeadersTimesOut() {

        registerHandler(exchange -> {

            exchange.getRequestBody().readAllBytes();

            exchange.getResponseHeaders().set(
                    "Content-Type",
                    "application/json"
            );

            exchange.sendResponseHeaders(
                    200,
                    0
            );

            OutputStream body =
                    exchange.getResponseBody();

            body.write(
                    "{\"status\":".getBytes(
                            StandardCharsets.UTF_8
                    )
            );

            body.flush();

            awaitServerRelease();
        });

        GeminiHttpClient client =
                createClient(SHORT_TIMEOUT);

        long startedAt = System.nanoTime();

        assertFailure(
                client,
                Reason.TRANSPORT_FAILURE,
                Reason.INVALID_RESPONSE
        );

        assertDeadlineReached(startedAt);

        assertThat(requestCount.get())
                .isEqualTo(1);
    }

    @Test
    void continuousSlowResponseCannotExtendDeadlineIndefinitely() {

        registerHandler(exchange -> {

            exchange.getRequestBody().readAllBytes();

            exchange.getResponseHeaders().set(
                    "Content-Type",
                    "application/json"
            );

            exchange.sendResponseHeaders(
                    200,
                    0
            );

            OutputStream body =
                    exchange.getResponseBody();

            body.write(
                    "{\"status\":".getBytes(
                            StandardCharsets.UTF_8
                    )
            );

            body.flush();

            for (int i = 0; i < 80; i++) {

                if (releaseServer.getCount() == 0) {

                    return;
                }

                body.write(' ');

                body.flush();

                try {

                    Thread.sleep(
                            Duration.ofMillis(150)
                    );

                } catch (InterruptedException exception) {

                    Thread.currentThread().interrupt();

                    return;
                }
            }
        });

        GeminiHttpClient client =
                createClient(SHORT_TIMEOUT);

        long startedAt = System.nanoTime();

        assertFailure(
                client,
                Reason.TRANSPORT_FAILURE,
                Reason.INVALID_RESPONSE
        );

        assertDeadlineReached(startedAt);

        assertThat(requestCount.get())
                .isEqualTo(1);
    }

    @ParameterizedTest
    @ValueSource(ints = {
            301,
            302,
            303,
            307,
            308
    })
    void realRedirectIsNotFollowed(int status) {

        AtomicInteger redirectedRequests =
                new AtomicInteger();

        server.createContext(
                "/redirect-target",
                exchange -> {

                    redirectedRequests.incrementAndGet();

                    try (exchange) {

                        exchange.getRequestBody()
                                .readAllBytes();

                        sendJson(
                                exchange,
                                200,
                                completedResponse()
                        );
                    }
                }
        );

        registerHandler(exchange -> {

            exchange.getRequestBody().readAllBytes();

            exchange.getResponseHeaders().set(
                    "Location",
                    "http://127.0.0.1:"
                            + server.getAddress().getPort()
                            + "/redirect-target"
            );

            exchange.sendResponseHeaders(
                    status,
                    -1
            );
        });

        GeminiHttpClient client =
                createClient(LONG_TIMEOUT);

        assertFailure(
                client,
                Reason.INVALID_RESPONSE
        );

        assertThat(requestCount.get())
                .isEqualTo(1);

        assertThat(redirectedRequests.get())
                .isZero();
    }

    @Test
    void oversizedDeclaredBodyIsRejectedWithoutWaitingForRemainder() {

        registerHandler(exchange -> {

            exchange.getRequestBody().readAllBytes();

            exchange.getResponseHeaders().set(
                    "Content-Type",
                    "application/json"
            );

            exchange.sendResponseHeaders(
                    200,
                    MAX_RESPONSE_BYTES + 1L
            );

            OutputStream body =
                    exchange.getResponseBody();

            body.write('{');

            body.flush();

            awaitServerRelease();
        });

        GeminiHttpClient client =
                createClient(LONG_TIMEOUT);

        long startedAt = System.nanoTime();

        assertFailure(
                client,
                Reason.INVALID_RESPONSE
        );

        assertPromptRejection(startedAt);

        assertThat(requestCount.get())
                .isEqualTo(1);
    }

    @Test
    void oversizedChunkedBodyIsRejectedWithoutWaitingForEndOfStream() {

        registerHandler(exchange -> {

            exchange.getRequestBody().readAllBytes();

            exchange.getResponseHeaders().set(
                    "Content-Type",
                    "application/json"
            );

            exchange.sendResponseHeaders(
                    200,
                    0
            );

            OutputStream body =
                    exchange.getResponseBody();

            byte[] chunk =
                    "A".repeat(8192)
                            .getBytes(
                                    StandardCharsets.UTF_8
                            );

            for (int i = 0; i < 33; i++) {

                body.write(chunk);
            }

            body.flush();

            awaitServerRelease();
        });

        GeminiHttpClient client =
                createClient(LONG_TIMEOUT);

        long startedAt = System.nanoTime();

        assertFailure(
                client,
                Reason.INVALID_RESPONSE
        );

        assertPromptRejection(startedAt);

        assertThat(requestCount.get())
                .isEqualTo(1);
    }

    @ParameterizedTest
    @ValueSource(ints = {
            401,
            429,
            503
    })
    void unsuccessfulStatusDoesNotWaitForUnfinishedErrorBody(
            int status
    ) {

        registerHandler(exchange -> {

            exchange.getRequestBody().readAllBytes();

            exchange.getResponseHeaders().set(
                    "Content-Type",
                    "application/json"
            );

            exchange.sendResponseHeaders(
                    status,
                    0
            );

            OutputStream body =
                    exchange.getResponseBody();

            body.write(
                    "{\"error\":".getBytes(
                            StandardCharsets.UTF_8
                    )
            );

            body.flush();

            awaitServerRelease();
        });

        GeminiHttpClient client =
                createClient(LONG_TIMEOUT);

        Reason expectedReason = switch (status) {

            case 401 -> Reason.AUTHENTICATION_FAILED;

            case 429 -> Reason.RATE_LIMITED;

            case 503 -> Reason.SERVICE_UNAVAILABLE;

            default -> throw new IllegalArgumentException();
        };

        long startedAt = System.nanoTime();

        assertFailure(
                client,
                expectedReason
        );

        assertPromptRejection(startedAt);

        assertThat(requestCount.get())
                .isEqualTo(1);
    }

    @Test
    void timedOutRequestReleasesConcurrencyCapacity() {

        AtomicInteger sequence =
                new AtomicInteger();

        registerHandler(exchange -> {

            exchange.getRequestBody().readAllBytes();

            if (sequence.incrementAndGet() == 1) {

                awaitServerRelease();

                return;
            }

            sendJson(
                    exchange,
                    200,
                    completedResponse()
            );
        });

        GeminiHttpClient client =
                createClient(SHORT_TIMEOUT);

        assertFailure(
                client,
                Reason.TRANSPORT_FAILURE
        );

        releaseServer.countDown();

        GeminiParsedResponse response =
                client.analyze(input);

        assertThat(
                response.output().suggestedCategories()
        ).isEmpty();

        assertThat(requestCount.get())
                .isEqualTo(2);
    }

    @Test
    void oversizedResponseReleasesConcurrencyCapacity() {

        AtomicInteger sequence =
                new AtomicInteger();

        registerHandler(exchange -> {

            exchange.getRequestBody().readAllBytes();

            if (sequence.incrementAndGet() == 1) {

                exchange.getResponseHeaders().set(
                        "Content-Type",
                        "application/json"
                );

                exchange.sendResponseHeaders(
                        200,
                        MAX_RESPONSE_BYTES + 1L
                );

                exchange.getResponseBody().write('{');

                exchange.getResponseBody().flush();

                awaitServerRelease();

                return;
            }

            sendJson(
                    exchange,
                    200,
                    completedResponse()
            );
        });

        GeminiHttpClient client =
                createClient(LONG_TIMEOUT);

        assertFailure(
                client,
                Reason.INVALID_RESPONSE
        );

        releaseServer.countDown();

        GeminiParsedResponse response =
                client.analyze(input);

        assertThat(
                response.output().suggestedCategories()
        ).isEmpty();

        assertThat(requestCount.get())
                .isEqualTo(2);
    }

    private GeminiHttpClient createClient(
            Duration timeout
    ) {

        GeminiProperties properties =
                properties(timeout);

        GeminiHttpConfiguration configuration =
                new GeminiHttpConfiguration();

        HttpClient httpClient =
                configuration.geminiJdkHttpClient(
                        properties
                );

        httpClients.add(httpClient);

        JdkClientHttpRequestFactory networkFactory =
                configuration.createRequestFactory(
                        httpClient,
                        properties
                );

        RestClient restClient = RestClient.builder()
                .requestFactory((uri, method) -> {

                    assertThat(uri)
                            .isEqualTo(GOOGLE_ENDPOINT);

                    return networkFactory.createRequest(
                            localEndpoint,
                            method
                    );
                })
                .build();

        GeminiRequestFactory requestFactory =
                new GeminiRequestFactory(
                        properties,
                        new GeminiPromptFactory(jsonMapper)
                );

        return new GeminiHttpClient(
                restClient,
                properties,
                requestFactory,
                new GeminiResponseParser()
        );
    }

    private GeminiProperties properties(
            Duration timeout
    ) {

        return new GeminiProperties(
                TEST_API_KEY,
                "gemini-3.5-flash-lite",
                Duration.ofSeconds(2),
                timeout,
                2048,
                1,
                5,
                50
        );
    }

    private void registerHandler(
            HttpHandler handler
    ) {

        server.createContext(
                "/v1/interactions",
                exchange -> {

                    requestCount.incrementAndGet();

                    try (exchange) {

                        handler.handle(exchange);

                    } catch (IOException ignored) {

                        // Expected when a timed-out or rejected
                        // client closes an unfinished response.
                    }
                }
        );
    }

    private void sendJson(
            HttpExchange exchange,
            int status,
            String response
    ) throws IOException {

        byte[] bytes = response.getBytes(
                StandardCharsets.UTF_8
        );

        exchange.getResponseHeaders().set(
                "Content-Type",
                "application/json"
        );

        exchange.sendResponseHeaders(
                status,
                bytes.length
        );

        exchange.getResponseBody().write(bytes);
    }

    private void awaitServerRelease() {

        try {

            releaseServer.await(
                    12,
                    TimeUnit.SECONDS
            );

        } catch (InterruptedException exception) {

            Thread.currentThread().interrupt();
        }
    }

    private String completedResponse() {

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
                                                        "text", EMPTY_OUTPUT
                                                )
                                        )
                                )
                        )
                )
        );
    }

    private void assertFailure(
            GeminiHttpClient client,
            Reason... expectedReasons
    ) {

        assertThatThrownBy(
                () -> client.analyze(input)
        )
                .isInstanceOfSatisfying(
                        GeminiProviderException.class,
                        exception -> {

                            assertThat(
                                    exception.getReason()
                            ).isIn(expectedReasons);

                            assertThat(
                                    exception.getCause()
                            ).isNull();

                            assertThat(
                                    exception.getMessage()
                            ).doesNotContain(TEST_API_KEY);
                        }
                );
    }

    private void assertDeadlineReached(
            long startedAt
    ) {

        Duration elapsed = Duration.ofNanos(
                System.nanoTime() - startedAt
        );

        assertThat(elapsed)
                .isGreaterThanOrEqualTo(
                        Duration.ofSeconds(1)
                )
                .isLessThan(
                        Duration.ofSeconds(6)
                );
    }

    private void assertPromptRejection(
            long startedAt
    ) {

        Duration elapsed = Duration.ofNanos(
                System.nanoTime() - startedAt
        );

        assertThat(elapsed)
                .isLessThan(
                        Duration.ofSeconds(6)
                );
    }
}
