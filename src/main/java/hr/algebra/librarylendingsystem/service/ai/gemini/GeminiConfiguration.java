package hr.algebra.librarylendingsystem.service.ai.gemini;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;

@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(GeminiProperties.class)
public class GeminiConfiguration {

    public GeminiConfiguration(Environment environment) {

        String provider = environment.getProperty(
                "library.ai.provider",
                "stub"
        );

        if (!"stub".equals(provider)
                && !"gemini".equals(provider)) {

            throw new IllegalStateException(
                    "Unsupported AI provider. "
                            + "Use 'stub' or 'gemini'."
            );
        }
    }
}