package hr.algebra.librarylendingsystem.service.ai.gemini;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;

@Configuration(proxyBeanMethods = false)
public class GeminiHttpConfiguration {

    @Bean
    public GeminiHttpClient geminiHttpClient(
            GeminiProperties properties,
            GeminiRequestFactory requestFactory,
            GeminiResponseParser responseParser
    ) {

        return new GeminiHttpClient(
                createRestClient(properties),
                properties,
                requestFactory,
                responseParser
        );
    }

    private RestClient createRestClient(
            GeminiProperties properties
    ) {

        HttpClient httpClient =
                HttpClient.newBuilder()
                        .connectTimeout(
                                properties.connectTimeout()
                        )
                        .followRedirects(
                                HttpClient.Redirect.NEVER
                        )
                        .build();

        JdkClientHttpRequestFactory requestFactory =
                new JdkClientHttpRequestFactory(
                        httpClient
                );

        requestFactory.setReadTimeout(
                properties.readTimeout()
        );

        return RestClient.builder()
                .requestFactory(requestFactory)
                .build();
    }
}