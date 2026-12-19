-- V6: Human confirmation of purchase suggestion recommendations.
-- Shared by the normal and demo databases.

ALTER TABLE PurchaseSuggestions
    ADD COLUMN ReviewedAiResultId BIGINT,
    ADD COLUMN ConfirmedCategories JSONB,
    ADD COLUMN ConfirmedDuplicates JSONB;

-- Support a composite foreign key that identifies both the
-- analysis attempt and its owning purchase suggestion.
ALTER TABLE AiSuggestionResults
    ADD CONSTRAINT uq_aisuggestionresults_id_suggestion
        UNIQUE (Id, PurchaseSuggestionId);

-- A purchase suggestion may only reference one of its own
-- analysis attempts.
ALTER TABLE PurchaseSuggestions
    ADD CONSTRAINT fk_purchasesuggestions_reviewed_ai_result
        FOREIGN KEY (ReviewedAiResultId, Id)
            REFERENCES AiSuggestionResults (Id, PurchaseSuggestionId)
            ON DELETE RESTRICT;

-- Confirmation data must be stored as JSON arrays.
ALTER TABLE PurchaseSuggestions
    ADD CONSTRAINT ck_purchasesuggestions_confirmed_categories
        CHECK (
            ConfirmedCategories IS NULL
                OR JSONB_TYPEOF(ConfirmedCategories) = 'array'
            );

ALTER TABLE PurchaseSuggestions
    ADD CONSTRAINT ck_purchasesuggestions_confirmed_duplicates
        CHECK (
            ConfirmedDuplicates IS NULL
                OR JSONB_TYPEOF(ConfirmedDuplicates) = 'array'
            );

-- Pending suggestions cannot have final human confirmation.
--
-- Reviewed suggestions may retain null confirmation fields for
-- compatibility with decisions recorded before this migration.
--
-- New explicit confirmations require both collections, including
-- empty arrays when no recommendations are confirmed.
ALTER TABLE PurchaseSuggestions
    ADD CONSTRAINT ck_purchasesuggestions_confirmation_state
        CHECK (
            (
                Status = 'PENDING'
                    AND ReviewedAiResultId IS NULL
                    AND ConfirmedCategories IS NULL
                    AND ConfirmedDuplicates IS NULL
                )
                OR
            (
                Status IN ('APPROVED', 'REJECTED')
                    AND
                (
                    (
                        ReviewedAiResultId IS NULL
                            AND ConfirmedCategories IS NULL
                            AND ConfirmedDuplicates IS NULL
                        )
                        OR
                    (
                        ConfirmedCategories IS NOT NULL
                            AND ConfirmedDuplicates IS NOT NULL
                        )
                    )
                )
            );

CREATE INDEX idx_purchasesuggestions_reviewed_ai_result
    ON PurchaseSuggestions (ReviewedAiResultId)
    WHERE ReviewedAiResultId IS NOT NULL;