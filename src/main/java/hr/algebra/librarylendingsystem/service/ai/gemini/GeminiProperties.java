package hr.algebra.librarylendingsystem.service.ai.gemini;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

@Validated
@ConfigurationProperties(prefix = "library.ai.gemini")
public record GeminiProperties(

        String apiKey,

        @NotBlank
        @Pattern(regexp = "[a-zA-Z0-9][a-zA-Z0-9._-]{0,99}")
        String model,

        @NotNull
        Duration connectTimeout,

        @NotNull
        Duration readTimeout,

        @Min(256)
        @Max(8192)
        int maxOutputTokens,

        @Min(1)
        @Max(5)
        int maxConcurrentRequests,

        @Min(1)
        @Max(15)
        int maxRequestsPerMinute,

        @Min(1)
        @Max(500)
        int maxRequestsPerDay

) {

    private static final Duration MIN_TIMEOUT =
            Duration.ofSeconds(1);

    private static final Duration MAX_CONNECT_TIMEOUT =
            Duration.ofSeconds(15);

    private static final Duration MAX_READ_TIMEOUT =
            Duration.ofSeconds(120);

    public GeminiProperties {
        apiKey = apiKey == null ? "" : apiKey.trim();
    }

    public boolean hasApiKey() {
        return !apiKey.isBlank();
    }

    @AssertTrue(message =
            "Gemini connection timeout must be between 1 and 15 seconds.")
    public boolean isConnectTimeoutValid() {

        return connectTimeout == null
                || isDurationWithinRange(
                connectTimeout,
                MIN_TIMEOUT,
                MAX_CONNECT_TIMEOUT
        );
    }

    @AssertTrue(message =
            "Gemini read timeout must be between 1 and 120 seconds.")
    public boolean isReadTimeoutValid() {

        return readTimeout == null
                || isDurationWithinRange(
                readTimeout,
                MIN_TIMEOUT,
                MAX_READ_TIMEOUT
        );
    }

    @AssertTrue(message =
            "Gemini concurrency must not exceed the per-minute request limit.")
    public boolean isConcurrencyLimitValid() {

        return maxConcurrentRequests
                <= maxRequestsPerMinute;
    }

    @AssertTrue(message =
            "Gemini per-minute request limit must not exceed the daily limit.")
    public boolean isRequestLimitOrderValid() {

        return maxRequestsPerMinute
                <= maxRequestsPerDay;
    }

    private static boolean isDurationWithinRange(
            Duration duration,
            Duration minimum,
            Duration maximum
    ) {

        return duration.compareTo(minimum) >= 0
                && duration.compareTo(maximum) <= 0;
    }

    @Override
    public String toString() {

        return "GeminiProperties[" +
                "apiKey=[REDACTED]" +
                ", model=" + model +
                ", connectTimeout=" + connectTimeout +
                ", readTimeout=" + readTimeout +
                ", maxOutputTokens=" + maxOutputTokens +
                ", maxConcurrentRequests=" + maxConcurrentRequests +
                ", maxRequestsPerMinute=" + maxRequestsPerMinute +
                ", maxRequestsPerDay=" + maxRequestsPerDay +
                "]";
    }
}