-- V5: Purchase suggestion review metadata and integrity
-- Shared by the normal and demo databases.
-- V4 is reserved for demo-only catalog data.

ALTER TABLE PurchaseSuggestions
    ADD COLUMN ReviewNotes VARCHAR(2000);

-- Pending suggestions must not have a final review.
-- Approved or rejected suggestions must identify their reviewer
-- and the time of the decision.
ALTER TABLE PurchaseSuggestions
    ADD CONSTRAINT ck_purchasesuggestions_review_state
        CHECK (
            (
                Status = 'PENDING'
                    AND ReviewedById IS NULL
                    AND ReviewedAt IS NULL
                    AND ReviewNotes IS NULL
                )
                OR
            (
                Status IN ('APPROVED', 'REJECTED')
                    AND ReviewedById IS NOT NULL
                    AND ReviewedAt IS NOT NULL
                )
            );
