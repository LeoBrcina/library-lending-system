package hr.algebra.librarylendingsystem.service.ai;

import hr.algebra.librarylendingsystem.domain.AiProviderType;

public record AiProviderMetadata(

        AiProviderType provider,

        String requestedModel,

        String promptVersion

) {

    private static final String REQUESTED_MODEL_PATTERN =
            "[a-zA-Z0-9][a-zA-Z0-9._-]{0,99}";

    private static final String PROMPT_VERSION_PATTERN =
            "[a-zA-Z0-9][a-zA-Z0-9._-]{0,49}";

    public AiProviderMetadata {

        if (provider == null) {

            throw new IllegalArgumentException(
                    "AI provider is required."
            );
        }

        switch (provider) {

            case STUB -> {

                if (requestedModel != null
                        || promptVersion != null) {

                    throw new IllegalArgumentException(
                            "Stub provider cannot have model or prompt metadata."
                    );
                }
            }

            case GEMINI -> {

                if (requestedModel == null
                        || !requestedModel.matches(
                        REQUESTED_MODEL_PATTERN
                )) {

                    throw new IllegalArgumentException(
                            "A valid requested model is required for Gemini."
                    );
                }

                if (promptVersion == null
                        || !promptVersion.matches(
                        PROMPT_VERSION_PATTERN
                )) {

                    throw new IllegalArgumentException(
                            "A valid prompt version is required for Gemini."
                    );
                }
            }
        }
    }

    public static AiProviderMetadata stub() {

        return new AiProviderMetadata(
                AiProviderType.STUB,
                null,
                null
        );
    }

    public static AiProviderMetadata gemini(
            String requestedModel,
            String promptVersion
    ) {

        return new AiProviderMetadata(
                AiProviderType.GEMINI,
                requestedModel,
                promptVersion
        );
    }
}