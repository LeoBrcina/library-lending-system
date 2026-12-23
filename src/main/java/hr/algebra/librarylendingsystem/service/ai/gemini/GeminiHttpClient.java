
package hr.algebra.librarylendingsystem.service.ai.gemini;

import hr.algebra.librarylendingsystem.service.ai.PurchaseSuggestionAnalysisInput;
import hr.algebra.librarylendingsystem.service.ai.gemini.GeminiProviderException.Reason;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Objects;

public class GeminiHttpClient {

    private static final URI INTERACTIONS_URI =
            URI.create(
                    "https://generativelanguage.googleapis.com/v1/interactions"
            );

    private static final String API_KEY_HEADER =
            "x-goog-api-key";

    private static final int MAX_RESPONSE_BYTES =
            256 * 1024;

    private final RestClient restClient;
    private final GeminiProperties properties;
    private final GeminiRequestFactory requestFactory;
    private final GeminiResponseParser responseParser;
    private final GeminiRequestLimiter requestLimiter;

    public GeminiHttpClient(
            RestClient restClient,
            GeminiProperties properties,
            GeminiRequestFactory requestFactory,
            GeminiResponseParser responseParser
    ) {

        this.restClient = restClient;
        this.properties = properties;
        this.requestFactory = requestFactory;
        this.responseParser = responseParser;

        this.requestLimiter =
                new GeminiRequestLimiter(properties);
    }

    public GeminiParsedResponse analyze(
            PurchaseSuggestionAnalysisInput input
    ) {

        Objects.requireNonNull(
                input,
                "Analysis input is required."
        );

        if (!properties.hasApiKey()) {

            throw failure(Reason.MISSING_API_KEY);
        }

        Map<String, Object> requestBody =
                requestFactory.create(input);

        try (GeminiRequestLimiter.Permit permit =
                     requestLimiter.acquire()) {

            return restClient.post()
                    .uri(INTERACTIONS_URI)
                    .header(
                            API_KEY_HEADER,
                            properties.apiKey()
                    )
                    .contentType(MediaType.APPLICATION_JSON)
                    .accept(MediaType.APPLICATION_JSON)
                    .body(requestBody)
                    .exchange(
                            (request, response) ->
                                    handleResponse(response)
                    );

        } catch (RestClientException exception) {

            throw failure(Reason.TRANSPORT_FAILURE);
        }
    }

    private GeminiParsedResponse handleResponse(
            ClientHttpResponse response
    ) throws IOException {

        try (InputStream body = response.getBody()) {

            HttpStatusCode status =
                    response.getStatusCode();

            if (!status.is2xxSuccessful()) {

                throw failure(
                        mapHttpFailure(status.value())
                );
            }

            MediaType contentType =
                    response.getHeaders().getContentType();

            if (contentType == null
                    || !MediaType.APPLICATION_JSON
                    .isCompatibleWith(contentType)) {

                throw failure(Reason.INVALID_RESPONSE);
            }

            long contentLength =
                    response.getHeaders().getContentLength();

            if (contentLength > MAX_RESPONSE_BYTES) {

                throw failure(Reason.INVALID_RESPONSE);
            }

            byte[] responseBytes =
                    body.readNBytes(
                            MAX_RESPONSE_BYTES + 1
                    );

            if (responseBytes.length == 0
                    || responseBytes.length
                    > MAX_RESPONSE_BYTES) {

                throw failure(Reason.INVALID_RESPONSE);
            }

            String responseBody =
                    decodeUtf8(responseBytes);

            return responseParser.parse(responseBody);
        }
    }

    private String decodeUtf8(byte[] bytes) {

        try {

            return StandardCharsets.UTF_8
                    .newDecoder()
                    .onMalformedInput(
                            CodingErrorAction.REPORT
                    )
                    .onUnmappableCharacter(
                            CodingErrorAction.REPORT
                    )
                    .decode(ByteBuffer.wrap(bytes))
                    .toString();

        } catch (CharacterCodingException exception) {

            throw failure(Reason.INVALID_RESPONSE);
        }
    }

    private Reason mapHttpFailure(int status) {

        return switch (status) {

            case 401, 403 ->
                    Reason.AUTHENTICATION_FAILED;

            case 429 ->
                    Reason.RATE_LIMITED;

            case 408, 500, 502, 503, 504 ->
                    Reason.SERVICE_UNAVAILABLE;

            default -> {

                if (status >= 500 && status <= 599) {

                    yield Reason.SERVICE_UNAVAILABLE;
                }

                if (status >= 400 && status <= 499) {

                    yield Reason.REQUEST_REJECTED;
                }

                yield Reason.INVALID_RESPONSE;
            }
        };
    }

    private GeminiProviderException failure(
            Reason reason
    ) {

        return new GeminiProviderException(reason);
    }
}
