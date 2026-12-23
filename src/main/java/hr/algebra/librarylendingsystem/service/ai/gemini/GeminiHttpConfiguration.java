package hr.algebra.librarylendingsystem.service.ai.gemini;

import hr.algebra.librarylendingsystem.service.ai.gemini
        .GeminiProviderException.Reason;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;

@Configuration(proxyBeanMethods = false)
@ConditionalOnProperty(
        prefix = "library.ai",
        name = "provider",
        havingValue = "gemini"
)
public class GeminiHttpConfiguration {

    @Bean(destroyMethod = "shutdownNow")
    public HttpClient geminiJdkHttpClient(
            GeminiProperties properties
    ) {

        if (!properties.hasApiKey()) {

            throw new GeminiProviderException(
                    Reason.MISSING_API_KEY
            );
        }

        return HttpClient.newBuilder()
                .connectTimeout(
                        properties.connectTimeout()
                )
                .followRedirects(
                        HttpClient.Redirect.NEVER
                )
                .build();
    }

    @Bean
    public GeminiHttpClient geminiHttpClient(
            @Qualifier("geminiJdkHttpClient")
            HttpClient httpClient,
            GeminiProperties properties,
            GeminiRequestFactory requestFactory,
            GeminiResponseParser responseParser
    ) {

        RestClient restClient = RestClient.builder()
                .requestFactory(
                        createRequestFactory(
                                httpClient,
                                properties
                        )
                )
                .build();

        return new GeminiHttpClient(
                restClient,
                properties,
                requestFactory,
                responseParser
        );
    }

    @Bean
    public GeminiPurchaseSuggestionAiProvider
    geminiPurchaseSuggestionAiProvider(
            GeminiHttpClient httpClient,
            GeminiProperties properties
    ) {

        return new GeminiPurchaseSuggestionAiProvider(
                httpClient,
                properties
        );
    }

    JdkClientHttpRequestFactory createRequestFactory(
            HttpClient httpClient,
            GeminiProperties properties
    ) {

        JdkClientHttpRequestFactory requestFactory =
                new JdkClientHttpRequestFactory(
                        httpClient
                );

        requestFactory.setReadTimeout(
                properties.readTimeout()
        );

        return requestFactory;
    }
}