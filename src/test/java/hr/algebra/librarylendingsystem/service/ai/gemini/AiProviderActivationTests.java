
package hr.algebra.librarylendingsystem.service.ai.gemini;

import hr.algebra.librarylendingsystem.domain.AiProviderType;
import hr.algebra.librarylendingsystem.service.ai.AiProviderExecutionResult;
import hr.algebra.librarylendingsystem.service.ai.PurchaseSuggestionAiProvider;
import hr.algebra.librarylendingsystem.service.ai.PurchaseSuggestionAnalysisInput;
import hr.algebra.librarylendingsystem.service.ai.StubPurchaseSuggestionAiProvider;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import tools.jackson.databind.json.JsonMapper;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class AiProviderActivationTests {

    private static final String SYNTHETIC_API_KEY =
            "synthetic-activation-test-key";

    private final ApplicationContextRunner contextRunner =
            new ApplicationContextRunner()
                    .withBean(
                            JsonMapper.class,
                            () -> JsonMapper.builder().build()
                    )
                    .withUserConfiguration(
                            GeminiConfiguration.class,
                            GeminiHttpConfiguration.class,
                            GeminiPromptFactory.class,
                            GeminiRequestFactory.class,
                            GeminiResponseParser.class,
                            StubPurchaseSuggestionAiProvider.class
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
    void unspecifiedProviderDefaultsToStub() {

        contextRunner.run(context -> {

            assertThat(context)
                    .hasNotFailed()
                    .hasSingleBean(
                            PurchaseSuggestionAiProvider.class
                    )
                    .hasSingleBean(
                            StubPurchaseSuggestionAiProvider.class
                    )
                    .doesNotHaveBean(
                            GeminiPurchaseSuggestionAiProvider.class
                    )
                    .doesNotHaveBean(
                            GeminiHttpClient.class
                    )
                    .doesNotHaveBean(
                            "geminiJdkHttpClient"
                    );

            PurchaseSuggestionAiProvider provider =
                    context.getBean(
                            PurchaseSuggestionAiProvider.class
                    );

            assertThat(provider.metadata().provider())
                    .isEqualTo(AiProviderType.STUB);
        });
    }

    @Test
    void explicitStubStartsWithoutApiKey() {

        contextRunner
                .withPropertyValues(
                        "library.ai.provider=stub"
                )
                .run(context -> {

                    assertThat(context)
                            .hasNotFailed()
                            .hasSingleBean(
                                    PurchaseSuggestionAiProvider.class
                            )
                            .hasSingleBean(
                                    StubPurchaseSuggestionAiProvider.class
                            )
                            .doesNotHaveBean(
                                    GeminiPurchaseSuggestionAiProvider.class
                            );

                    GeminiProperties properties =
                            context.getBean(
                                    GeminiProperties.class
                            );

                    assertThat(properties.hasApiKey())
                            .isFalse();
                });
    }

    @Test
    void stubRemainsActiveEvenWhenApiKeyIsAvailable() {

        contextRunner
                .withPropertyValues(
                        "library.ai.provider=stub",
                        "library.ai.gemini.api-key="
                                + SYNTHETIC_API_KEY
                )
                .run(context -> {

                    assertThat(context)
                            .hasNotFailed()
                            .hasSingleBean(
                                    PurchaseSuggestionAiProvider.class
                            )
                            .hasSingleBean(
                                    StubPurchaseSuggestionAiProvider.class
                            )
                            .doesNotHaveBean(
                                    GeminiPurchaseSuggestionAiProvider.class
                            )
                            .doesNotHaveBean(
                                    GeminiHttpClient.class
                            )
                            .doesNotHaveBean(
                                    "geminiJdkHttpClient"
                            );
                });
    }

    @Test
    void stubCanExecuteWithoutGeminiInfrastructure() {

        contextRunner
                .withPropertyValues(
                        "library.ai.provider=stub"
                )
                .run(context -> {

                    assertThat(context)
                            .hasNotFailed();

                    PurchaseSuggestionAiProvider provider =
                            context.getBean(
                                    PurchaseSuggestionAiProvider.class
                            );

                    AiProviderExecutionResult result =
                            provider.execute(
                                    new PurchaseSuggestionAnalysisInput(
                                            "Clean Code",
                                            "A software programming book.",
                                            List.of(
                                                    new PurchaseSuggestionAnalysisInput.CategoryCandidate(
                                                            "TECHNOLOGY_COMPUTING",
                                                            "Technology & Computing"
                                                    )
                                            ),
                                            List.of()
                                    )
                            );

                    assertThat(
                            result.output()
                                    .suggestedCategories()
                    ).hasSize(1);

                    assertThat(
                            result.output()
                                    .suggestedCategories()
                                    .getFirst()
                                    .code()
                    ).isEqualTo(
                            "TECHNOLOGY_COMPUTING"
                    );

                    assertThat(result.reportedModel())
                            .isNull();

                    assertThat(context)
                            .doesNotHaveBean(
                                    GeminiHttpClient.class
                            );
                });
    }

    @Test
    void explicitGeminiSelectionCreatesOnlyGeminiProvider() {

        geminiContextRunner()
                .run(context -> {

                    assertThat(context)
                            .hasNotFailed()
                            .hasSingleBean(
                                    PurchaseSuggestionAiProvider.class
                            )
                            .hasSingleBean(
                                    GeminiPurchaseSuggestionAiProvider.class
                            )
                            .doesNotHaveBean(
                                    StubPurchaseSuggestionAiProvider.class
                            )
                            .hasSingleBean(
                                    GeminiHttpClient.class
                            )
                            .hasBean(
                                    "geminiJdkHttpClient"
                            );

                    PurchaseSuggestionAiProvider provider =
                            context.getBean(
                                    PurchaseSuggestionAiProvider.class
                            );

                    assertThat(provider.metadata().provider())
                            .isEqualTo(
                                    AiProviderType.GEMINI
                            );

                    assertThat(
                            provider.metadata()
                                    .requestedModel()
                    ).isEqualTo(
                            "gemini-3.5-flash-lite"
                    );

                    assertThat(
                            provider.metadata()
                                    .promptVersion()
                    ).isEqualTo(
                            GeminiPromptFactory.PROMPT_VERSION
                    );
                });
    }

    @Test
    void geminiUsesConfiguredAlternativeModel() {

        geminiContextRunner()
                .withPropertyValues(
                        "library.ai.gemini.model=gemini-alternative-model"
                )
                .run(context -> {

                    assertThat(context)
                            .hasNotFailed();

                    PurchaseSuggestionAiProvider provider =
                            context.getBean(
                                    PurchaseSuggestionAiProvider.class
                            );

                    assertThat(
                            provider.metadata()
                                    .requestedModel()
                    ).isEqualTo(
                            "gemini-alternative-model"
                    );
                });
    }

    @Test
    void geminiRetainsConfiguredConnectionTimeoutAndRedirectPolicy() {

        geminiContextRunner()
                .withPropertyValues(
                        "library.ai.gemini.connect-timeout=7s"
                )
                .run(context -> {

                    assertThat(context)
                            .hasNotFailed();

                    HttpClient client = context.getBean(
                            "geminiJdkHttpClient",
                            HttpClient.class
                    );

                    assertThat(client.connectTimeout())
                            .contains(
                                    Duration.ofSeconds(7)
                            );

                    assertThat(client.followRedirects())
                            .isEqualTo(
                                    HttpClient.Redirect.NEVER
                            );
                });
    }

    @Test
    void geminiProviderAndHttpTransportAreSingletons() {

        geminiContextRunner()
                .run(context -> {

                    assertThat(context)
                            .hasNotFailed();

                    PurchaseSuggestionAiProvider first =
                            context.getBean(
                                    PurchaseSuggestionAiProvider.class
                            );

                    PurchaseSuggestionAiProvider second =
                            context.getBean(
                                    PurchaseSuggestionAiProvider.class
                            );

                    assertThat(first)
                            .isSameAs(second);

                    assertThat(
                            context.getBean(
                                    GeminiHttpClient.class
                            )
                    ).isSameAs(
                            context.getBean(
                                    GeminiHttpClient.class
                            )
                    );
                });
    }

    @Test
    void geminiWithoutApiKeyFailsStartup() {

        contextRunner
                .withPropertyValues(
                        "library.ai.provider=gemini"
                )
                .run(context -> {

                    assertThat(context)
                            .hasFailed();

                    assertThat(
                            context.getStartupFailure()
                    ).hasRootCauseInstanceOf(
                            GeminiProviderException.class
                    ).hasStackTraceContaining(
                            "Gemini API configuration is incomplete."
                    );
                });
    }

    @Test
    void geminiWithWhitespaceOnlyApiKeyFailsStartup() {

        geminiContextRunner()
                .withPropertyValues(
                        "library.ai.gemini.api-key=   "
                )
                .run(context -> {

                    assertThat(context)
                            .hasFailed();

                    assertThat(
                            context.getStartupFailure()
                    ).hasRootCauseInstanceOf(
                            GeminiProviderException.class
                    ).hasStackTraceContaining(
                            "Gemini API configuration is incomplete."
                    );
                });
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "",
            "unknown",
            "openai",
            "gemni",
            "GEMINI",
            "STUB"
    })
    void unsupportedProviderSelectionFailsStartup(
            String provider
    ) {

        contextRunner
                .withPropertyValues(
                        "library.ai.provider=" + provider,
                        "library.ai.gemini.api-key="
                                + SYNTHETIC_API_KEY
                )
                .run(context -> {

                    assertThat(context)
                            .hasFailed();

                    assertThat(
                            context.getStartupFailure()
                    ).hasRootCauseInstanceOf(
                            IllegalStateException.class
                    ).hasStackTraceContaining(
                            "Unsupported AI provider."
                    );
                });
    }

    @Test
    void invalidGeminiConfigurationPreventsActivation() {

        geminiContextRunner()
                .withPropertyValues(
                        "library.ai.gemini.model=invalid/model"
                )
                .run(context -> {

                    assertThat(context)
                            .hasFailed();
                });
    }

    @Test
    void invalidGeminiRequestLimitsPreventActivation() {

        geminiContextRunner()
                .withPropertyValues(
                        "library.ai.gemini.max-concurrent-requests=3",
                        "library.ai.gemini.max-requests-per-minute=2"
                )
                .run(context -> {

                    assertThat(context)
                            .hasFailed();
                });
    }

    @Test
    void geminiHttpClientIsShutDownWhenContextCloses()
            throws InterruptedException {

        HttpClient[] clientReference =
                new HttpClient[1];

        geminiContextRunner()
                .run(context -> {

                    assertThat(context)
                            .hasNotFailed();

                    clientReference[0] =
                            context.getBean(
                                    "geminiJdkHttpClient",
                                    HttpClient.class
                            );

                    assertThat(clientReference[0])
                            .isNotNull();
                });

        assertThat(clientReference[0].awaitTermination(
                Duration.ofSeconds(5)
        )).isTrue();

        assertThat(clientReference[0].isTerminated())
                .isTrue();
    }

    private ApplicationContextRunner geminiContextRunner() {

        return contextRunner
                .withPropertyValues(
                        "library.ai.provider=gemini",
                        "library.ai.gemini.api-key="
                                + SYNTHETIC_API_KEY
                );
    }
}
