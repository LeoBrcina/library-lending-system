package hr.algebra.librarylendingsystem.service.ai.gemini;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;

@Configuration(proxyBeanMethods = false)
public class GeminiHttpConfiguration {

    @Bean(destroyMethod = "shutdownNow")
    public HttpClient geminiJdkHttpClient(
            GeminiProperties properties
    ) {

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