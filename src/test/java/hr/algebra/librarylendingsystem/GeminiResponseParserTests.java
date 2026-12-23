
package hr.algebra.librarylendingsystem;

import hr.algebra.librarylendingsystem.service.ai.PurchaseSuggestionAnalysisInput;
import hr.algebra.librarylendingsystem.service.ai.PurchaseSuggestionAnalysisInput.CatalogCandidate;
import hr.algebra.librarylendingsystem.service.ai.PurchaseSuggestionAnalysisInput.CategoryCandidate;
import hr.algebra.librarylendingsystem.service.ai.PurchaseSuggestionAnalysisValidator;
import hr.algebra.librarylendingsystem.service.ai.gemini.GeminiParsedResponse;
import hr.algebra.librarylendingsystem.service.ai.gemini.GeminiProviderException;
import hr.algebra.librarylendingsystem.service.ai.gemini.GeminiProviderException.Reason;
import hr.algebra.librarylendingsystem.service.ai.gemini.GeminiResponseParser;
import hr.algebra.librarylendingsystem.service.exception.InvalidAiAnalysisOutputException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class GeminiResponseParserTests {

    private static final String VALID_OUTPUT = """
            {
                "suggestedCategories": [
                    {
                        "code": "TECHNOLOGY_COMPUTING",
                        "confidence": 0.95
                    }
                ],
                "duplicateCandidates": [
                    {
                        "titleId": 42,
                        "similarity": 0.98,
                        "reason": "The title and author match."
                    }
                ]
            }
            """;

    private static final String EMPTY_OUTPUT = """
            {
                "suggestedCategories": [],
                "duplicateCandidates": []
            }
            """;

    private JsonMapper jsonMapper;
    private GeminiResponseParser parser;

    @BeforeEach
    void setUp() {

        jsonMapper = JsonMapper.builder().build();

        parser = new GeminiResponseParser();
    }

    @Test
    void completedInteractionProducesTypedRecommendations() {

        GeminiParsedResponse response =
                parser.parse(
                        completedResponse(VALID_OUTPUT)
                );

        assertThat(response.reportedModel())
                .isEqualTo("gemini-3.5-flash-lite");

        assertThat(
                response.output().suggestedCategories()
        ).hasSize(1);

        var category = response.output()
                .suggestedCategories().getFirst();

        assertThat(category.code())
                .isEqualTo("TECHNOLOGY_COMPUTING");

        assertThat(category.confidence())
                .isEqualTo(0.95);

        assertThat(
                response.output().duplicateCandidates()
        ).hasSize(1);

        var duplicate = response.output()
                .duplicateCandidates().getFirst();

        assertThat(duplicate.titleId())
                .isEqualTo(42L);

        assertThat(duplicate.similarity())
                .isEqualTo(0.98);

        assertThat(duplicate.reason())
                .isEqualTo(
                        "The title and author match."
                );
    }

    @Test
    void emptyRecommendationArraysAreValid() {

        GeminiParsedResponse response =
                parser.parse(
                        completedResponse(EMPTY_OUTPUT)
                );

        assertThat(
                response.output().suggestedCategories()
        ).isEmpty();

        assertThat(
                response.output().duplicateCandidates()
        ).isEmpty();
    }

    @Test
    void missingReportedModelRemainsNull() {

        String response = envelope(
                Map.of(
                        "status", "completed",
                        "steps", List.of(
                                outputStep(VALID_OUTPUT)
                        )
                )
        );

        assertThat(
                parser.parse(response).reportedModel()
        ).isNull();
    }

    @Test
    void reportedModelIsNotReplacedByConfiguredModel() {

        String response = envelope(
                Map.of(
                        "status", "completed",
                        "model", "gemini-test-revision",
                        "steps", List.of(
                                outputStep(VALID_OUTPUT)
                        )
                )
        );

        assertThat(
                parser.parse(response).reportedModel()
        ).isEqualTo("gemini-test-revision");
    }

    @Test
    void thoughtAndUserInputStepsAreIgnored() {

        String response = envelope(
                Map.of(
                        "status", "completed",
                        "steps", List.of(
                                Map.of(
                                        "type", "user_input",
                                        "content",
                                        List.of(
                                                textItem(
                                                        "Input data"
                                                )
                                        )
                                ),
                                Map.of(
                                        "type", "thought",
                                        "summary",
                                        "Not the final output"
                                ),
                                outputStep(VALID_OUTPUT)
                        )
                )
        );

        assertThat(
                parser.parse(response)
                        .output()
                        .duplicateCandidates()
        ).hasSize(1);
    }

    @Test
    void multipleTextFragmentsWithinOneOutputAreCombined() {

        String response = envelope(
                Map.of(
                        "status", "completed",
                        "steps", List.of(
                                Map.of(
                                        "type", "model_output",
                                        "content", List.of(
                                                textItem(
                                                        "{\"suggestedCategories\":"
                                                ),
                                                textItem(
                                                        "[],\"duplicateCandidates\":[]}"
                                                )
                                        )
                                )
                        )
                )
        );

        assertThat(
                parser.parse(response)
                        .output()
                        .suggestedCategories()
        ).isEmpty();
    }

    @Test
    void unknownEnvelopeMetadataDoesNotBreakParsing() {

        String response = envelope(
                Map.of(
                        "status", "completed",
                        "object", "interaction",
                        "id", "synthetic-interaction-id",
                        "usage", Map.of(
                                "total_tokens", 500
                        ),
                        "steps", List.of(
                                outputStep(VALID_OUTPUT)
                        )
                )
        );

        assertThat(
                parser.parse(response)
                        .output()
                        .duplicateCandidates()
        ).hasSize(1);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {
            " ",
            "{broken",
            "null",
            "[]",
            "\"text\"",
            "{} {}"
    })
    void invalidResponseBodiesAreRejected(
            String body
    ) {

        assertFailure(
                body,
                Reason.INVALID_RESPONSE
        );
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "in_progress",
            "failed",
            "cancelled",
            "requires_action",
            "incomplete"
    })
    void nonCompletedInteractionsAreRejected(
            String status
    ) {

        String response = envelope(
                Map.of(
                        "status", status,
                        "steps", List.of(
                                outputStep(VALID_OUTPUT)
                        )
                )
        );

        assertFailure(
                response,
                Reason.INCOMPLETE_INTERACTION
        );
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{}",
            "{\"status\":null}",
            "{\"status\":true}",
            "{\"status\":\"\"}",
            "{\"status\":\"completed\"}",
            "{\"status\":\"completed\",\"steps\":{}}",
            "{\"status\":\"completed\",\"steps\":[null]}",
            "{\"status\":\"completed\",\"steps\":[{}]}"
    })
    void malformedInteractionEnvelopesAreRejected(
            String body
    ) {

        assertFailure(
                body,
                Reason.INVALID_RESPONSE
        );
    }

    @ParameterizedTest
    @ValueSource(strings = {
            " ",
            "invalid model",
            "https://example.test/model"
    })
    void invalidReportedModelIdentifiersAreRejected(
            String model
    ) {

        String response = envelope(
                Map.of(
                        "status", "completed",
                        "model", model,
                        "steps", List.of(
                                outputStep(VALID_OUTPUT)
                        )
                )
        );

        assertFailure(
                response,
                Reason.INVALID_RESPONSE
        );
    }

    @Test
    void nonStringReportedModelIsRejected() {

        String response = envelope(
                Map.of(
                        "status", "completed",
                        "model", 42,
                        "steps", List.of(
                                outputStep(VALID_OUTPUT)
                        )
                )
        );

        assertFailure(
                response,
                Reason.INVALID_RESPONSE
        );
    }

    @Test
    void excessiveReportedModelLengthIsRejected() {

        String response = envelope(
                Map.of(
                        "status", "completed",
                        "model", "a".repeat(101),
                        "steps", List.of(
                                outputStep(VALID_OUTPUT)
                        )
                )
        );

        assertFailure(
                response,
                Reason.INVALID_RESPONSE
        );
    }

    @Test
    void emptyStepsAreRejectedAsMissingOutput() {

        String response = envelope(
                Map.of(
                        "status", "completed",
                        "steps", List.of()
                )
        );

        assertFailure(
                response,
                Reason.MISSING_OUTPUT
        );
    }

    @Test
    void thoughtWithoutFinalOutputIsRejected() {

        String response = envelope(
                Map.of(
                        "status", "completed",
                        "steps", List.of(
                                Map.of(
                                        "type", "thought"
                                )
                        )
                )
        );

        assertFailure(
                response,
                Reason.MISSING_OUTPUT
        );
    }

    @Test
    void emptyModelOutputContentIsRejected() {

        String response = envelope(
                Map.of(
                        "status", "completed",
                        "steps", List.of(
                                Map.of(
                                        "type", "model_output",
                                        "content", List.of()
                                )
                        )
                )
        );

        assertFailure(
                response,
                Reason.MISSING_OUTPUT
        );
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "",
            " ",
            "\n\t"
    })
    void blankGeneratedTextIsRejected(
            String text
    ) {

        assertFailure(
                completedResponse(text),
                Reason.MISSING_OUTPUT
        );
    }

    @Test
    void multipleModelOutputStepsAreRejected() {

        String response = envelope(
                Map.of(
                        "status", "completed",
                        "steps", List.of(
                                outputStep(VALID_OUTPUT),
                                outputStep(EMPTY_OUTPUT)
                        )
                )
        );

        assertFailure(
                response,
                Reason.INVALID_RESPONSE
        );
    }

    @Test
    void unexpectedToolStepIsRejected() {

        String response = envelope(
                Map.of(
                        "status", "completed",
                        "steps", List.of(
                                Map.of(
                                        "type",
                                        "function_call"
                                ),
                                outputStep(VALID_OUTPUT)
                        )
                )
        );

        assertFailure(
                response,
                Reason.INVALID_RESPONSE
        );
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{\"type\":\"model_output\"}",
            "{\"type\":\"model_output\",\"content\":{}}",
            "{\"type\":\"model_output\",\"content\":[null]}",
            "{\"type\":\"model_output\",\"content\":[{}]}",
            "{\"type\":\"model_output\",\"content\":[{\"type\":\"image\"}]}",
            "{\"type\":\"model_output\",\"content\":[{\"type\":\"text\"}]}",
            "{\"type\":\"model_output\",\"content\":[{\"type\":\"text\",\"text\":42}]}"
    })
    void malformedOutputStepsAreRejected(
            String step
    ) {

        String response =
                "{\"status\":\"completed\",\"steps\":["
                        + step
                        + "]}";

        assertFailure(
                response,
                Reason.INVALID_RESPONSE
        );
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{broken",
            "null",
            "[]",
            "\"text\"",
            "{}",
            "{\"suggestedCategories\":[]}",
            "{\"duplicateCandidates\":[]}",
            "{\"suggestedCategories\":null,\"duplicateCandidates\":[]}",
            "{\"suggestedCategories\":[],\"duplicateCandidates\":null}",
            "{\"suggestedCategories\":{},\"duplicateCandidates\":[]}",
            "{\"suggestedCategories\":[],\"duplicateCandidates\":{}}",
            "{\"suggestedCategories\":[],\"duplicateCandidates\":[],\"decision\":\"APPROVED\"}"
    })
    void invalidOutputObjectsAreRejected(
            String output
    ) {

        assertInvalidOutput(output);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "null",
            "{}",
            "{\"code\":\"SCIENCE\"}",
            "{\"confidence\":0.9}",
            "{\"code\":null,\"confidence\":0.9}",
            "{\"code\":42,\"confidence\":0.9}",
            "{\"code\":\"\",\"confidence\":0.9}",
            "{\"code\":\" \",\"confidence\":0.9}",
            "{\"code\":\"SCIENCE\",\"confidence\":\"0.9\"}",
            "{\"code\":\"SCIENCE\",\"confidence\":null}",
            "{\"code\":\"SCIENCE\",\"confidence\":true}",
            "{\"code\":\"SCIENCE\",\"confidence\":-0.1}",
            "{\"code\":\"SCIENCE\",\"confidence\":1.1}",
            "{\"code\":\"SCIENCE\",\"confidence\":0.9,\"name\":\"Science\"}"
    })
    void invalidCategoryRecommendationsAreRejected(
            String item
    ) {

        assertInvalidOutput(
                "{\"suggestedCategories\":["
                        + item
                        + "],\"duplicateCandidates\":[]}"
        );
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "null",
            "{}",
            "{\"titleId\":42,\"similarity\":0.9}",
            "{\"titleId\":42,\"reason\":\"Match\"}",
            "{\"similarity\":0.9,\"reason\":\"Match\"}",
            "{\"titleId\":42,\"similarity\":0.9,\"reason\":null}",
            "{\"titleId\":42,\"similarity\":0.9,\"reason\":42}",
            "{\"titleId\":42,\"similarity\":0.9,\"reason\":\"\"}",
            "{\"titleId\":42,\"similarity\":0.9,\"reason\":\" \"}",
            "{\"titleId\":42,\"similarity\":\"0.9\",\"reason\":\"Match\"}",
            "{\"titleId\":42,\"similarity\":null,\"reason\":\"Match\"}",
            "{\"titleId\":42,\"similarity\":true,\"reason\":\"Match\"}",
            "{\"titleId\":42,\"similarity\":-0.1,\"reason\":\"Match\"}",
            "{\"titleId\":42,\"similarity\":1.1,\"reason\":\"Match\"}",
            "{\"titleId\":42,\"similarity\":0.9,\"reason\":\"Match\",\"title\":\"Extra\"}"
    })
    void invalidDuplicateRecommendationsAreRejected(
            String item
    ) {

        assertInvalidOutput(
                "{\"suggestedCategories\":[],\"duplicateCandidates\":["
                        + item
                        + "]}"
        );
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "0",
            "-1",
            "42.5",
            "42.0",
            "4.2e1",
            "\"42\"",
            "true",
            "null",
            "9223372036854775808"
    })
    void invalidCatalogIdentifiersAreRejected(
            String titleId
    ) {

        String output = """
                {
                    "suggestedCategories": [],
                    "duplicateCandidates": [
                        {
                            "titleId": %s,
                            "similarity": 0.9,
                            "reason": "Match"
                        }
                    ]
                }
                """.formatted(titleId);

        assertInvalidOutput(output);
    }

    @Test
    void maximumLongIdentifierIsStructurallyAccepted() {

        String output = """
                {
                    "suggestedCategories": [],
                    "duplicateCandidates": [
                        {
                            "titleId": 9223372036854775807,
                            "similarity": 1,
                            "reason": "Match"
                        }
                    ]
                }
                """;

        assertThat(
                parser.parse(completedResponse(output))
                        .output()
                        .duplicateCandidates()
                        .getFirst()
                        .titleId()
        ).isEqualTo(Long.MAX_VALUE);
    }

    @Test
    void scoreBoundariesAreAccepted() {

        String output = """
                {
                    "suggestedCategories": [
                        {
                            "code": "SCIENCE",
                            "confidence": 0
                        }
                    ],
                    "duplicateCandidates": [
                        {
                            "titleId": 42,
                            "similarity": 1,
                            "reason": "Match"
                        }
                    ]
                }
                """;

        var parsed = parser.parse(
                completedResponse(output)
        ).output();

        assertThat(
                parsed.suggestedCategories()
                        .getFirst()
                        .confidence()
        ).isEqualTo(0.0);

        assertThat(
                parsed.duplicateCandidates()
                        .getFirst()
                        .similarity()
        ).isEqualTo(1.0);
    }

    @Test
    void excessiveCategoryCodeLengthIsRejected() {

        String output = envelope(
                Map.of(
                        "suggestedCategories",
                        List.of(
                                Map.of(
                                        "code", "A".repeat(51),
                                        "confidence", 0.9
                                )
                        ),
                        "duplicateCandidates",
                        List.of()
                )
        );

        assertInvalidOutput(output);
    }

    @Test
    void excessiveDuplicateReasonLengthIsRejected() {

        String output = duplicateOutput(
                "A".repeat(501)
        );

        assertInvalidOutput(output);
    }

    @Test
    void maximumDuplicateReasonLengthIsAccepted() {

        String reason = "A".repeat(500);

        String output = duplicateOutput(reason);

        assertThat(
                parser.parse(completedResponse(output))
                        .output()
                        .duplicateCandidates()
                        .getFirst()
                        .reason()
        ).isEqualTo(reason);
    }

    @Test
    void excessiveCategoryCountIsRejected() {

        List<Map<String, Object>> categories =
                java.util.stream.IntStream.range(0, 4)
                        .mapToObj(index ->
                                Map.<String, Object>of(
                                        "code", "CATEGORY_" + index,
                                        "confidence", 0.9
                                )
                        )
                        .toList();

        String output = envelope(
                Map.of(
                        "suggestedCategories", categories,
                        "duplicateCandidates", List.of()
                )
        );

        assertInvalidOutput(output);
    }

    @Test
    void excessiveDuplicateCountIsRejected() {

        List<Map<String, Object>> duplicates =
                java.util.stream.IntStream.rangeClosed(1, 6)
                        .mapToObj(index ->
                                Map.<String, Object>of(
                                        "titleId", index,
                                        "similarity", 0.9,
                                        "reason", "Match"
                                )
                        )
                        .toList();

        String output = envelope(
                Map.of(
                        "suggestedCategories", List.of(),
                        "duplicateCandidates", duplicates
                )
        );

        assertInvalidOutput(output);
    }

    @Test
    void duplicateKeysInResponseEnvelopeAreRejected() {

        String response = """
                {
                    "status": "failed",
                    "status": "completed",
                    "steps": []
                }
                """;

        assertFailure(
                response,
                Reason.INVALID_RESPONSE
        );
    }

    @Test
    void duplicateKeysInGeneratedOutputAreRejected() {

        String output = """
                {
                    "suggestedCategories": [],
                    "duplicateCandidates": [],
                    "duplicateCandidates": []
                }
                """;

        assertInvalidOutput(output);
    }

    @Test
    void duplicateKeysInsideRecommendationAreRejected() {

        String output = """
                {
                    "suggestedCategories": [
                        {
                            "code": "SCIENCE",
                            "code": "TECHNOLOGY_COMPUTING",
                            "confidence": 0.9
                        }
                    ],
                    "duplicateCandidates": []
                }
                """;

        assertInvalidOutput(output);
    }

    @Test
    void trailingJsonDocumentIsRejected() {

        assertInvalidOutput(
                EMPTY_OUTPUT + EMPTY_OUTPUT
        );
    }

    @Test
    void markdownWrappedJsonIsRejected() {

        assertInvalidOutput(
                "```json\n"
                        + VALID_OUTPUT
                        + "\n```"
        );
    }

    @Test
    void excessiveResponseBodyLengthIsRejected() {

        assertFailure(
                "A".repeat(256 * 1024 + 1),
                Reason.INVALID_RESPONSE
        );
    }

    @Test
    void excessiveGeneratedOutputLengthIsRejected() {

        String output =
                EMPTY_OUTPUT + " ".repeat(32 * 1024);

        assertInvalidOutput(output);
    }

    @Test
    void malformedResponseExceptionDoesNotExposeRawContent() {

        String sensitiveContent =
                "synthetic-sensitive-provider-content";

        assertThatThrownBy(
                () -> parser.parse(
                        "{" + sensitiveContent
                )
        )
                .isInstanceOf(GeminiProviderException.class)
                .hasMessage(
                        "Gemini returned an invalid response."
                )
                .hasMessageNotContaining(sensitiveContent)
                .hasNoCause();
    }

    @Test
    void parsedOutputCanBeValidatedByExistingBusinessValidator() {

        var output = parser.parse(
                completedResponse(VALID_OUTPUT)
        ).output();

        PurchaseSuggestionAnalysisValidator validator =
                new PurchaseSuggestionAnalysisValidator();

        assertThatCode(
                () -> validator.validate(
                        analysisInput(),
                        output
                )
        ).doesNotThrowAnyException();
    }

    @Test
    void unknownCategoryIsRejectedByBusinessValidator() {

        String output = VALID_OUTPUT.replace(
                "TECHNOLOGY_COMPUTING",
                "NON_EXISTENT_CATEGORY"
        );

        var parsed = parser.parse(
                completedResponse(output)
        ).output();

        PurchaseSuggestionAnalysisValidator validator =
                new PurchaseSuggestionAnalysisValidator();

        assertThatThrownBy(
                () -> validator.validate(
                        analysisInput(),
                        parsed
                )
        ).isInstanceOf(
                InvalidAiAnalysisOutputException.class
        );
    }

    @Test
    void unknownCatalogIdentifierIsRejectedByBusinessValidator() {

        String output = VALID_OUTPUT.replace(
                "\"titleId\": 42",
                "\"titleId\": 999"
        );

        var parsed = parser.parse(
                completedResponse(output)
        ).output();

        PurchaseSuggestionAnalysisValidator validator =
                new PurchaseSuggestionAnalysisValidator();

        assertThatThrownBy(
                () -> validator.validate(
                        analysisInput(),
                        parsed
                )
        ).isInstanceOf(
                InvalidAiAnalysisOutputException.class
        );
    }

    @Test
    void repeatedCategoriesAreRejectedByBusinessValidator() {

        String output = """
                {
                    "suggestedCategories": [
                        {
                            "code": "TECHNOLOGY_COMPUTING",
                            "confidence": 0.9
                        },
                        {
                            "code": "TECHNOLOGY_COMPUTING",
                            "confidence": 0.8
                        }
                    ],
                    "duplicateCandidates": []
                }
                """;

        var parsed = parser.parse(
                completedResponse(output)
        ).output();

        PurchaseSuggestionAnalysisValidator validator =
                new PurchaseSuggestionAnalysisValidator();

        assertThatThrownBy(
                () -> validator.validate(
                        analysisInput(),
                        parsed
                )
        ).isInstanceOf(
                InvalidAiAnalysisOutputException.class
        );
    }

    @Test
    void repeatedCatalogIdentifiersAreRejectedByBusinessValidator() {

        String output = """
                {
                    "suggestedCategories": [],
                    "duplicateCandidates": [
                        {
                            "titleId": 42,
                            "similarity": 0.9,
                            "reason": "Match"
                        },
                        {
                            "titleId": 42,
                            "similarity": 0.8,
                            "reason": "Another match"
                        }
                    ]
                }
                """;

        var parsed = parser.parse(
                completedResponse(output)
        ).output();

        PurchaseSuggestionAnalysisValidator validator =
                new PurchaseSuggestionAnalysisValidator();

        assertThatThrownBy(
                () -> validator.validate(
                        analysisInput(),
                        parsed
                )
        ).isInstanceOf(
                InvalidAiAnalysisOutputException.class
        );
    }

    private PurchaseSuggestionAnalysisInput analysisInput() {

        return new PurchaseSuggestionAnalysisInput(
                "Clean Code",
                "A book about software development.",
                List.of(
                        new CategoryCandidate(
                                "TECHNOLOGY_COMPUTING",
                                "Technology & Computing"
                        )
                ),
                List.of(
                        new CatalogCandidate(
                                42L,
                                "Clean Code",
                                "Robert C. Martin",
                                "9780132350884"
                        )
                )
        );
    }

    private String completedResponse(String output) {

        return envelope(
                Map.of(
                        "status", "completed",
                        "model", "gemini-3.5-flash-lite",
                        "steps", List.of(
                                outputStep(output)
                        )
                )
        );
    }

    private Map<String, Object> outputStep(
            String output
    ) {

        return Map.of(
                "type", "model_output",
                "content", List.of(
                        textItem(output)
                )
        );
    }

    private Map<String, Object> textItem(
            String text
    ) {

        return Map.of(
                "type", "text",
                "text", text
        );
    }

    private String duplicateOutput(String reason) {

        return envelope(
                Map.of(
                        "suggestedCategories", List.of(),
                        "duplicateCandidates", List.of(
                                Map.of(
                                        "titleId", 42,
                                        "similarity", 0.9,
                                        "reason", reason
                                )
                        )
                )
        );
    }

    private String envelope(
            Map<String, Object> fields
    ) {

        return jsonMapper.writeValueAsString(fields);
    }

    private void assertInvalidOutput(String output) {

        assertFailure(
                completedResponse(output),
                Reason.INVALID_OUTPUT
        );
    }

    private void assertFailure(
            String response,
            Reason expectedReason
    ) {

        assertThatThrownBy(
                () -> parser.parse(response)
        )
                .isInstanceOfSatisfying(
                        GeminiProviderException.class,
                        exception ->
                                assertThat(
                                        exception.getReason()
                                ).isEqualTo(expectedReason)
                );
    }
}
