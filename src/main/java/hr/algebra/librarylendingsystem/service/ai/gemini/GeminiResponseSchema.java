package hr.algebra.librarylendingsystem.service.ai.gemini;

import java.util.List;
import java.util.Map;

public final class GeminiResponseSchema {

    private GeminiResponseSchema() {
    }

    public static Map<String, Object> create() {

        Map<String, Object> categoryItem = objectSchema(
                Map.of(
                        "code", Map.of(
                                "type", "string",
                                "description",
                                "Exact code of a supplied library category."
                        ),
                        "confidence", scoreSchema(
                                "Estimated relevance of the category."
                        )
                ),
                List.of(
                        "code",
                        "confidence"
                )
        );

        Map<String, Object> duplicateItem = objectSchema(
                Map.of(
                        "titleId", Map.of(
                                "type", "integer",
                                "minimum", 1,
                                "description",
                                "Exact ID of a supplied catalog candidate."
                        ),
                        "similarity", scoreSchema(
                                "Estimated likelihood of a bibliographic duplicate."
                        ),
                        "reason", Map.of(
                                "type", "string",
                                "description",
                                "Nonblank English explanation of 1 to 500 characters."
                        )
                ),
                List.of(
                        "titleId",
                        "similarity",
                        "reason"
                )
        );

        return objectSchema(
                Map.of(
                        "suggestedCategories",
                        arraySchema(
                                categoryItem,
                                3
                        ),
                        "duplicateCandidates",
                        arraySchema(
                                duplicateItem,
                                5
                        )
                ),
                List.of(
                        "suggestedCategories",
                        "duplicateCandidates"
                )
        );
    }

    private static Map<String, Object> objectSchema(
            Map<String, Object> properties,
            List<String> required
    ) {

        return Map.of(
                "type", "object",
                "properties", properties,
                "required", required,
                "additionalProperties", false
        );
    }

    private static Map<String, Object> arraySchema(
            Map<String, Object> items,
            int maximumItems
    ) {

        return Map.of(
                "type", "array",
                "items", items,
                "minItems", 0,
                "maxItems", maximumItems
        );
    }

    private static Map<String, Object> scoreSchema(
            String description
    ) {

        return Map.of(
                "type", "number",
                "minimum", 0.0,
                "maximum", 1.0,
                "description", description
        );
    }
}