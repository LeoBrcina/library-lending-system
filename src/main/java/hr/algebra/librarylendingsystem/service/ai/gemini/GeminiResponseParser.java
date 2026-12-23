
package hr.algebra.librarylendingsystem.service.ai.gemini;

import hr.algebra.librarylendingsystem.service.ai.PurchaseSuggestionAnalysisOutput;
import hr.algebra.librarylendingsystem.service.ai.PurchaseSuggestionAnalysisOutput.CategoryRecommendation;
import hr.algebra.librarylendingsystem.service.ai.PurchaseSuggestionAnalysisOutput.DuplicateRecommendation;
import hr.algebra.librarylendingsystem.service.ai.gemini.GeminiProviderException.Reason;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.util.ArrayList;
import java.util.List;

@Component
public class GeminiResponseParser {

    private static final int MAX_RESPONSE_LENGTH =
            256 * 1024;

    private static final int MAX_OUTPUT_LENGTH =
            32 * 1024;

    private static final int MAX_REPORTED_MODEL_LENGTH =
            100;

    private final JsonMapper jsonMapper =
            JsonMapper.builder()
                    .enable(
                            DeserializationFeature
                                    .FAIL_ON_READING_DUP_TREE_KEY
                    )
                    .enable(
                            DeserializationFeature
                                    .FAIL_ON_TRAILING_TOKENS
                    )
                    .build();

    public GeminiParsedResponse parse(String responseBody) {

        JsonNode interaction = readJsonObject(
                responseBody,
                MAX_RESPONSE_LENGTH,
                Reason.INVALID_RESPONSE
        );

        requireCompletedInteraction(interaction);

        String reportedModel =
                extractReportedModel(interaction);

        String generatedOutput =
                extractGeneratedOutput(interaction);

        PurchaseSuggestionAnalysisOutput output =
                parseOutput(generatedOutput);

        return new GeminiParsedResponse(
                output,
                reportedModel
        );
    }

    private void requireCompletedInteraction(
            JsonNode interaction
    ) {

        JsonNode status = interaction.path("status");

        if (!status.isTextual()
                || status.asText().isBlank()) {

            throw failure(Reason.INVALID_RESPONSE);
        }

        if (!"completed".equals(status.asText())) {

            throw failure(
                    Reason.INCOMPLETE_INTERACTION
            );
        }
    }

    private String extractReportedModel(
            JsonNode interaction
    ) {

        JsonNode model = interaction.path("model");

        if (model.isMissingNode() || model.isNull()) {

            return null;
        }

        if (!model.isTextual()) {

            throw failure(Reason.INVALID_RESPONSE);
        }

        String value = model.asText();

        if (value.isBlank()
                || value.length() > MAX_REPORTED_MODEL_LENGTH
                || !value.matches(
                "[a-zA-Z0-9][a-zA-Z0-9._/-]*"
        )) {

            throw failure(Reason.INVALID_RESPONSE);
        }

        return value;
    }

    private String extractGeneratedOutput(
            JsonNode interaction
    ) {

        JsonNode steps = interaction.path("steps");

        if (!steps.isArray()) {

            throw failure(Reason.INVALID_RESPONSE);
        }

        StringBuilder output = new StringBuilder();

        boolean modelOutputFound = false;

        for (JsonNode step : steps) {

            if (!step.isObject()
                    || !step.path("type").isTextual()) {

                throw failure(Reason.INVALID_RESPONSE);
            }

            String stepType =
                    step.path("type").asText();

            switch (stepType) {

                case "thought", "user_input" -> {
                    // Neither step contains the final analysis.
                }

                case "model_output" -> {

                    if (modelOutputFound) {

                        throw failure(
                                Reason.INVALID_RESPONSE
                        );
                    }

                    modelOutputFound = true;

                    appendModelOutput(
                            step,
                            output
                    );
                }

                default -> throw failure(
                        Reason.INVALID_RESPONSE
                );
            }
        }

        if (!modelOutputFound
                || output.toString().isBlank()) {

            throw failure(Reason.MISSING_OUTPUT);
        }

        return output.toString();
    }

    private void appendModelOutput(
            JsonNode step,
            StringBuilder output
    ) {

        JsonNode content = step.path("content");

        if (!content.isArray()) {

            throw failure(Reason.INVALID_RESPONSE);
        }

        for (JsonNode item : content) {

            if (!item.isObject()
                    || !item.path("type").isTextual()
                    || !"text".equals(
                    item.path("type").asText()
            )
                    || !item.path("text").isTextual()) {

                throw failure(
                        Reason.INVALID_RESPONSE
                );
            }

            String text = item.path("text").asText();

            if (text.length()
                    > MAX_OUTPUT_LENGTH - output.length()) {

                throw failure(Reason.INVALID_OUTPUT);
            }

            output.append(text);
        }
    }

    private PurchaseSuggestionAnalysisOutput parseOutput(
            String generatedOutput
    ) {

        JsonNode root = readJsonObject(
                generatedOutput,
                MAX_OUTPUT_LENGTH,
                Reason.INVALID_OUTPUT
        );

        requireExactFields(
                root,
                "suggestedCategories",
                "duplicateCandidates"
        );

        List<CategoryRecommendation> categories =
                parseCategories(
                        root.path("suggestedCategories")
                );

        List<DuplicateRecommendation> duplicates =
                parseDuplicates(
                        root.path("duplicateCandidates")
                );

        return new PurchaseSuggestionAnalysisOutput(
                categories,
                duplicates
        );
    }

    private List<CategoryRecommendation> parseCategories(
            JsonNode categories
    ) {

        requireArray(categories, 3);

        List<CategoryRecommendation> result =
                new ArrayList<>();

        for (JsonNode category : categories) {

            requireExactFields(
                    category,
                    "code",
                    "confidence"
            );

            String code = requireText(
                    category.path("code"),
                    50
            );

            double confidence = requireScore(
                    category.path("confidence")
            );

            result.add(
                    new CategoryRecommendation(
                            code,
                            confidence
                    )
            );
        }

        return result;
    }

    private List<DuplicateRecommendation> parseDuplicates(
            JsonNode duplicates
    ) {

        requireArray(duplicates, 5);

        List<DuplicateRecommendation> result =
                new ArrayList<>();

        for (JsonNode duplicate : duplicates) {

            requireExactFields(
                    duplicate,
                    "titleId",
                    "similarity",
                    "reason"
            );

            long titleId = requirePositiveLong(
                    duplicate.path("titleId")
            );

            double similarity = requireScore(
                    duplicate.path("similarity")
            );

            String reason = requireText(
                    duplicate.path("reason"),
                    500
            );

            result.add(
                    new DuplicateRecommendation(
                            titleId,
                            similarity,
                            reason
                    )
            );
        }

        return result;
    }

    private JsonNode readJsonObject(
            String json,
            int maximumLength,
            Reason reason
    ) {

        if (json == null
                || json.isBlank()
                || json.length() > maximumLength) {

            throw failure(reason);
        }

        JsonNode node;

        try {

            node = jsonMapper.readTree(json);

        } catch (JacksonException exception) {

            throw failure(reason);
        }

        if (node == null || !node.isObject()) {

            throw failure(reason);
        }

        return node;
    }

    private void requireExactFields(
            JsonNode node,
            String... fields
    ) {

        if (!node.isObject()
                || node.size() != fields.length) {

            throw failure(Reason.INVALID_OUTPUT);
        }

        for (String field : fields) {

            if (!node.has(field)) {

                throw failure(Reason.INVALID_OUTPUT);
            }
        }
    }

    private void requireArray(
            JsonNode node,
            int maximumItems
    ) {

        if (!node.isArray()
                || node.size() > maximumItems) {

            throw failure(Reason.INVALID_OUTPUT);
        }
    }

    private String requireText(
            JsonNode node,
            int maximumLength
    ) {

        if (!node.isTextual()) {

            throw failure(Reason.INVALID_OUTPUT);
        }

        String text = node.asText();

        if (text.isBlank()
                || text.length() > maximumLength) {

            throw failure(Reason.INVALID_OUTPUT);
        }

        return text;
    }

    private long requirePositiveLong(
            JsonNode node
    ) {

        if (!node.isIntegralNumber()
                || !node.canConvertToLong()) {

            throw failure(Reason.INVALID_OUTPUT);
        }

        long value = node.asLong();

        if (value <= 0) {

            throw failure(Reason.INVALID_OUTPUT);
        }

        return value;
    }

    private double requireScore(
            JsonNode node
    ) {

        if (!node.isNumber()) {

            throw failure(Reason.INVALID_OUTPUT);
        }

        double score = node.asDouble();

        if (!Double.isFinite(score)
                || score < 0.0
                || score > 1.0) {

            throw failure(Reason.INVALID_OUTPUT);
        }

        return score;
    }

    private GeminiProviderException failure(
            Reason reason
    ) {

        return new GeminiProviderException(reason);
    }
}
