package hr.algebra.librarylendingsystem.service.ai;

public record AiProviderExecutionResult(

        PurchaseSuggestionAnalysisOutput output,

        String reportedModel

) {

    private static final String REPORTED_MODEL_PATTERN =
            "[a-zA-Z0-9][a-zA-Z0-9._/-]{0,99}";

    public AiProviderExecutionResult {

        if (output == null) {

            throw new IllegalArgumentException(
                    "AI analysis output is required."
            );
        }

        if (reportedModel != null
                && !reportedModel.matches(
                REPORTED_MODEL_PATTERN
        )) {

            throw new IllegalArgumentException(
                    "Invalid provider-reported model."
            );
        }
    }

    public static AiProviderExecutionResult withoutReportedModel(
            PurchaseSuggestionAnalysisOutput output
    ) {

        return new AiProviderExecutionResult(
                output,
                null
        );
    }
}