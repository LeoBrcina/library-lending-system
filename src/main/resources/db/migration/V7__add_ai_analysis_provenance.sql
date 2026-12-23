-- V7: Record provider and model provenance for AI analysis attempts.
-- Existing attempts retain unknown provenance.

ALTER TABLE AiSuggestionResults
    ADD COLUMN Provider VARCHAR(30),
    ADD COLUMN RequestedModel VARCHAR(100),
    ADD COLUMN ReportedModel VARCHAR(100),
    ADD COLUMN PromptVersion VARCHAR(50);

-- Historical attempts may retain entirely unknown provenance.
-- Stub attempts do not have model identifiers or system prompts.
-- Gemini attempts require the requested model and prompt version.
-- The reported model remains optional.

ALTER TABLE AiSuggestionResults
    ADD CONSTRAINT ck_aisuggestionresults_provenance
        CHECK (
            (
                Provider IS NULL
                    AND RequestedModel IS NULL
                    AND ReportedModel IS NULL
                    AND PromptVersion IS NULL
                )
                OR
            (
                Provider IS NOT NULL
                    AND Provider = 'STUB'
                    AND RequestedModel IS NULL
                    AND ReportedModel IS NULL
                    AND PromptVersion IS NULL
                )
                OR
            (
                Provider IS NOT NULL
                    AND Provider = 'GEMINI'
                    AND RequestedModel IS NOT NULL
                    AND RequestedModel ~ '^[a-zA-Z0-9][a-zA-Z0-9._-]{0,99}$'
                    AND PromptVersion IS NOT NULL
                    AND PromptVersion ~ '^[a-zA-Z0-9][a-zA-Z0-9._-]{0,49}$'
                    AND
                    (
                        ReportedModel IS NULL
                        OR ReportedModel ~ '^[a-zA-Z0-9][a-zA-Z0-9._/-]{0,99}$'
                    )
                )
            );

-- A pending analysis cannot already contain provider-reported
-- model metadata from a finished execution.

ALTER TABLE AiSuggestionResults
    ADD CONSTRAINT ck_aisuggestionresults_reported_model_state
        CHECK (
            ReportedModel IS NULL
                OR ProcessingStatus IN ('COMPLETED', 'FAILED')
            );