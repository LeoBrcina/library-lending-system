
package hr.algebra.librarylendingsystem;

import hr.algebra.librarylendingsystem.service.ai.gemini.GeminiConfiguration;
import hr.algebra.librarylendingsystem.service.ai.gemini.GeminiProperties;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

class GeminiPropertiesTests {

    private final ApplicationContextRunner contextRunner =
            new ApplicationContextRunner()
                    .withUserConfiguration(
                            GeminiConfiguration.class
                    )
                    .withPropertyValues(
                            "library.ai.gemini.api-key=",
                            "library.ai.gemini.model=gemini-3.5-flash-lite",
                            "library.ai.gemini.connect-timeout=5s",
                            "library.ai.gemini.read-timeout=30s",
                            "library.ai.gemini.max-output-tokens=2048",
                            "library.ai.gemini.max-concurrent-requests=2",
                            "library.ai.gemini.max-requests-per-minute=5",
                            "library.ai.gemini.max-requests-per-day=50"
                    );

    @Test
    void validConfigurationBindsSuccessfully() {

        contextRunner.run(context -> {

            assertThat(context)
                    .hasNotFailed()
                    .hasSingleBean(GeminiProperties.class);

            GeminiProperties properties =
                    context.getBean(GeminiProperties.class);

            assertThat(properties.model())
                    .isEqualTo("gemini-3.5-flash-lite");

            assertThat(properties.connectTimeout())
                    .isEqualTo(Duration.ofSeconds(5));

            assertThat(properties.readTimeout())
                    .isEqualTo(Duration.ofSeconds(30));

            assertThat(properties.maxOutputTokens())
                    .isEqualTo(2048);

            assertThat(properties.maxConcurrentRequests())
                    .isEqualTo(2);

            assertThat(properties.maxRequestsPerMinute())
                    .isEqualTo(5);

            assertThat(properties.maxRequestsPerDay())
                    .isEqualTo(50);
        });
    }

    @Test
    void missingApiKeyDoesNotPreventConfigurationStartup() {

        contextRunner.run(context -> {

            assertThat(context).hasNotFailed();

            GeminiProperties properties =
                    context.getBean(GeminiProperties.class);

            assertThat(properties.apiKey()).isEmpty();

            assertThat(properties.hasApiKey()).isFalse();
        });
    }

    @Test
    void configuredApiKeyIsRecognized() {

        contextRunner
                .withPropertyValues(
                        "library.ai.gemini.api-key=synthetic-test-key"
                )
                .run(context -> {

                    assertThat(context).hasNotFailed();

                    GeminiProperties properties =
                            context.getBean(GeminiProperties.class);

                    assertThat(properties.hasApiKey()).isTrue();

                    assertThat(properties.apiKey())
                            .isEqualTo("synthetic-test-key");
                });
    }

    @Test
    void apiKeyIsTrimmed() {

        GeminiProperties properties = new GeminiProperties(
                "  synthetic-test-key  ",
                "gemini-3.5-flash-lite",
                Duration.ofSeconds(5),
                Duration.ofSeconds(30),
                2048,
                2,
                5,
                50
        );

        assertThat(properties.apiKey())
                .isEqualTo("synthetic-test-key");
    }

    @Test
    void nullApiKeyIsNormalizedToEmptyString() {

        GeminiProperties properties = new GeminiProperties(
                null,
                "gemini-3.5-flash-lite",
                Duration.ofSeconds(5),
                Duration.ofSeconds(30),
                2048,
                2,
                5,
                50
        );

        assertThat(properties.apiKey()).isEmpty();

        assertThat(properties.hasApiKey()).isFalse();
    }

    @Test
    void configurationStringDoesNotExposeApiKey() {

        contextRunner
                .withPropertyValues(
                        "library.ai.gemini.api-key=synthetic-secret-key"
                )
                .run(context -> {

                    assertThat(context).hasNotFailed();

                    GeminiProperties properties =
                            context.getBean(GeminiProperties.class);

                    assertThat(properties.toString())
                            .contains("apiKey=[REDACTED]")
                            .contains("gemini-3.5-flash-lite")
                            .doesNotContain("synthetic-secret-key");
                });
    }

    @Test
    void modelCanBeChangedThroughConfiguration() {

        contextRunner
                .withPropertyValues(
                        "library.ai.gemini.model=gemini-3.1-flash-lite"
                )
                .run(context -> {

                    assertThat(context).hasNotFailed();

                    GeminiProperties properties =
                            context.getBean(GeminiProperties.class);

                    assertThat(properties.model())
                            .isEqualTo("gemini-3.1-flash-lite");
                });
    }

    @Test
    void blankModelIsRejected() {

        assertInvalidProperty(
                "library.ai.gemini.model="
        );
    }

    @Test
    void modelContainingPathSeparatorsIsRejected() {

        assertInvalidProperty(
                "library.ai.gemini.model=../invalid-model"
        );
    }

    @Test
    void modelContainingUrlCharactersIsRejected() {

        assertInvalidProperty(
                "library.ai.gemini.model=https://example.test"
        );
    }

    @Test
    void zeroConnectTimeoutIsRejected() {

        assertInvalidProperty(
                "library.ai.gemini.connect-timeout=0s"
        );
    }

    @Test
    void excessiveConnectTimeoutIsRejected() {

        assertInvalidProperty(
                "library.ai.gemini.connect-timeout=16s"
        );
    }

    @Test
    void negativeReadTimeoutIsRejected() {

        assertInvalidProperty(
                "library.ai.gemini.read-timeout=-1s"
        );
    }

    @Test
    void excessiveReadTimeoutIsRejected() {

        assertInvalidProperty(
                "library.ai.gemini.read-timeout=121s"
        );
    }

    @Test
    void malformedDurationIsRejected() {

        assertInvalidProperty(
                "library.ai.gemini.read-timeout=invalid"
        );
    }

    @Test
    void outputTokenLimitBelowMinimumIsRejected() {

        assertInvalidProperty(
                "library.ai.gemini.max-output-tokens=255"
        );
    }

    @Test
    void excessiveOutputTokenLimitIsRejected() {

        assertInvalidProperty(
                "library.ai.gemini.max-output-tokens=8193"
        );
    }

    @Test
    void zeroConcurrencyLimitIsRejected() {

        assertInvalidProperty(
                "library.ai.gemini.max-concurrent-requests=0"
        );
    }

    @Test
    void excessiveConcurrencyLimitIsRejected() {

        assertInvalidProperty(
                "library.ai.gemini.max-concurrent-requests=6"
        );
    }

    @Test
    void zeroPerMinuteLimitIsRejected() {

        assertInvalidProperty(
                "library.ai.gemini.max-requests-per-minute=0"
        );
    }

    @Test
    void perMinuteLimitAboveConfiguredFreeTierCeilingIsRejected() {

        assertInvalidProperty(
                "library.ai.gemini.max-requests-per-minute=16"
        );
    }

    @Test
    void zeroDailyRequestLimitIsRejected() {

        assertInvalidProperty(
                "library.ai.gemini.max-requests-per-day=0"
        );
    }

    @Test
    void dailyLimitAboveConfiguredFreeTierCeilingIsRejected() {

        assertInvalidProperty(
                "library.ai.gemini.max-requests-per-day=501"
        );
    }

    @Test
    void concurrencyCannotExceedPerMinuteLimit() {

        assertInvalidProperty(
                "library.ai.gemini.max-concurrent-requests=3",
                "library.ai.gemini.max-requests-per-minute=2"
        );
    }

    @Test
    void perMinuteLimitCannotExceedDailyLimit() {

        assertInvalidProperty(
                "library.ai.gemini.max-requests-per-minute=5",
                "library.ai.gemini.max-requests-per-day=4"
        );
    }

    @Test
    void validCustomLimitsAreAccepted() {

        contextRunner
                .withPropertyValues(
                        "library.ai.gemini.connect-timeout=10s",
                        "library.ai.gemini.read-timeout=60s",
                        "library.ai.gemini.max-output-tokens=4096",
                        "library.ai.gemini.max-concurrent-requests=3",
                        "library.ai.gemini.max-requests-per-minute=10",
                        "library.ai.gemini.max-requests-per-day=100"
                )
                .run(context -> {

                    assertThat(context).hasNotFailed();

                    GeminiProperties properties =
                            context.getBean(GeminiProperties.class);

                    assertThat(properties.connectTimeout())
                            .isEqualTo(Duration.ofSeconds(10));

                    assertThat(properties.readTimeout())
                            .isEqualTo(Duration.ofSeconds(60));

                    assertThat(properties.maxOutputTokens())
                            .isEqualTo(4096);

                    assertThat(properties.maxConcurrentRequests())
                            .isEqualTo(3);

                    assertThat(properties.maxRequestsPerMinute())
                            .isEqualTo(10);

                    assertThat(properties.maxRequestsPerDay())
                            .isEqualTo(100);
                });
    }

    @Test
    void minimumSupportedLimitsAreAccepted() {

        contextRunner
                .withPropertyValues(
                        "library.ai.gemini.connect-timeout=1s",
                        "library.ai.gemini.read-timeout=1s",
                        "library.ai.gemini.max-output-tokens=256",
                        "library.ai.gemini.max-concurrent-requests=1",
                        "library.ai.gemini.max-requests-per-minute=1",
                        "library.ai.gemini.max-requests-per-day=1"
                )
                .run(context -> {

                    assertThat(context).hasNotFailed();

                    GeminiProperties properties =
                            context.getBean(GeminiProperties.class);

                    assertThat(properties.maxConcurrentRequests())
                            .isEqualTo(1);

                    assertThat(properties.maxRequestsPerMinute())
                            .isEqualTo(1);

                    assertThat(properties.maxRequestsPerDay())
                            .isEqualTo(1);
                });
    }

    @Test
    void maximumSupportedLimitsAreAccepted() {

        contextRunner
                .withPropertyValues(
                        "library.ai.gemini.connect-timeout=15s",
                        "library.ai.gemini.read-timeout=120s",
                        "library.ai.gemini.max-output-tokens=8192",
                        "library.ai.gemini.max-concurrent-requests=5",
                        "library.ai.gemini.max-requests-per-minute=15",
                        "library.ai.gemini.max-requests-per-day=500"
                )
                .run(context -> {

                    assertThat(context).hasNotFailed();

                    GeminiProperties properties =
                            context.getBean(GeminiProperties.class);

                    assertThat(properties.maxOutputTokens())
                            .isEqualTo(8192);

                    assertThat(properties.maxConcurrentRequests())
                            .isEqualTo(5);

                    assertThat(properties.maxRequestsPerMinute())
                            .isEqualTo(15);

                    assertThat(properties.maxRequestsPerDay())
                            .isEqualTo(500);
                });
    }

    private void assertInvalidProperty(
            String... propertyValues
    ) {

        contextRunner
                .withPropertyValues(propertyValues)
                .run(context ->
                        assertThat(context).hasFailed()
                );
    }
}
