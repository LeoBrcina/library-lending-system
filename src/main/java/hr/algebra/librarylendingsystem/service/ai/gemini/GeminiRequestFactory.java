package hr.algebra.librarylendingsystem.service.ai.gemini;

import hr.algebra.librarylendingsystem.service.ai.PurchaseSuggestionAnalysisInput;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Component
public class GeminiRequestFactory {

    private final GeminiProperties properties;
    private final GeminiPromptFactory promptFactory;

    public GeminiRequestFactory(
            GeminiProperties properties,
            GeminiPromptFactory promptFactory
    ) {

        this.properties = properties;
        this.promptFactory = promptFactory;
    }

    public Map<String, Object> create(
            PurchaseSuggestionAnalysisInput input
    ) {

        return Map.of(
                "model",
                properties.model(),

                "system_instruction",
                promptFactory.systemInstruction(),

                "input",
                promptFactory.createInput(input),

                "store",
                false,

                "stream",
                false,

                "background",
                false,

                "tools",
                List.of(),

                "generation_config",
                Map.of(
                        "max_output_tokens",
                        properties.maxOutputTokens()
                ),

                "response_format",
                Map.of(
                        "type",
                        "text",

                        "mime_type",
                        "application/json",

                        "schema",
                        GeminiResponseSchema.create()
                )
        );
    }
}