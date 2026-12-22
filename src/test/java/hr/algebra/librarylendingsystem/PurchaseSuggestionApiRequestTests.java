package hr.algebra.librarylendingsystem;

import hr.algebra.librarylendingsystem.domain.PurchaseSuggestionStatus;
import hr.algebra.librarylendingsystem.service.dto.PurchaseSuggestionCommand;
import hr.algebra.librarylendingsystem.service.dto.PurchaseSuggestionReviewCommand;
import hr.algebra.librarylendingsystem.web.api.dto.PurchaseSuggestionCreateRequest;
import hr.algebra.librarylendingsystem.web.api.dto.PurchaseSuggestionReviewRequest;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class PurchaseSuggestionApiRequestTests {

    private static ValidatorFactory validatorFactory;
    private static Validator validator;

    @BeforeAll
    static void setUpValidator() {
        validatorFactory =
                Validation.buildDefaultValidatorFactory();

        validator = validatorFactory.getValidator();
    }

    @AfterAll
    static void closeValidator() {
        validatorFactory.close();
    }

    @Test
    void shouldAcceptValidSubmission() {
        PurchaseSuggestionCreateRequest request =
                new PurchaseSuggestionCreateRequest(
                        "Clean Code",
                        "A useful addition to the library."
                );

        assertValid(request);
    }

    @Test
    void shouldNormalizeSubmissionAndMapCommand() {
        PurchaseSuggestionCreateRequest request =
                new PurchaseSuggestionCreateRequest(
                        "  Clean Code  ",
                        "  A useful addition.  "
                );

        assertValid(request);

        assertEquals(
                new PurchaseSuggestionCommand(
                        "Clean Code",
                        "A useful addition."
                ),
                request.toCommand()
        );
    }

    @Test
    void shouldRejectMissingSuggestedTitle() {
        assertInvalidField(
                new PurchaseSuggestionCreateRequest(
                        null,
                        "A valid description."
                ),
                "suggestedTitle"
        );
    }

    @Test
    void shouldRejectBlankSuggestedTitle() {
        assertInvalidField(
                new PurchaseSuggestionCreateRequest(
                        "   ",
                        "A valid description."
                ),
                "suggestedTitle"
        );
    }

    @Test
    void shouldRejectOversizedSuggestedTitle() {
        assertInvalidField(
                new PurchaseSuggestionCreateRequest(
                        "A".repeat(256),
                        "A valid description."
                ),
                "suggestedTitle"
        );
    }

    @Test
    void shouldRejectMissingDescription() {
        assertInvalidField(
                new PurchaseSuggestionCreateRequest(
                        "Clean Code",
                        null
                ),
                "description"
        );
    }

    @Test
    void shouldRejectBlankDescription() {
        assertInvalidField(
                new PurchaseSuggestionCreateRequest(
                        "Clean Code",
                        "   "
                ),
                "description"
        );
    }

    @Test
    void shouldRejectOversizedDescription() {
        assertInvalidField(
                new PurchaseSuggestionCreateRequest(
                        "Clean Code",
                        "A".repeat(4001)
                ),
                "description"
        );
    }

    @Test
    void shouldAcceptMaximumSubmissionLengths() {
        assertValid(
                new PurchaseSuggestionCreateRequest(
                        "A".repeat(255),
                        "B".repeat(4000)
                )
        );
    }

    @Test
    void shouldValidateSubmissionLengthsAfterNormalization() {
        PurchaseSuggestionCreateRequest request =
                new PurchaseSuggestionCreateRequest(
                        "  " + "A".repeat(255) + "  ",
                        "  " + "B".repeat(4000) + "  "
                );

        assertValid(request);
        assertEquals(255, request.suggestedTitle().length());
        assertEquals(4000, request.description().length());
    }

    @Test
    void shouldAcceptManualApprovalWithExplicitEmptySelections() {
        PurchaseSuggestionReviewRequest request =
                new PurchaseSuggestionReviewRequest(
                        "APPROVED",
                        null,
                        null,
                        List.of(),
                        List.of()
                );

        assertValid(request);

        assertEquals(
                new PurchaseSuggestionReviewCommand(
                        PurchaseSuggestionStatus.APPROVED,
                        null,
                        null,
                        List.of(),
                        List.of()
                ),
                request.toCommand()
        );
    }

    @Test
    void shouldAcceptManualRejectionWithIndependentSelections() {
        PurchaseSuggestionReviewRequest request =
                new PurchaseSuggestionReviewRequest(
                        "REJECTED",
                        "Already represented in the collection.",
                        null,
                        List.of("TECHNOLOGY_COMPUTING"),
                        List.of(42L)
                );

        assertValid(request);

        assertEquals(
                new PurchaseSuggestionReviewCommand(
                        PurchaseSuggestionStatus.REJECTED,
                        "Already represented in the collection.",
                        null,
                        List.of("TECHNOLOGY_COMPUTING"),
                        List.of(42L)
                ),
                request.toCommand()
        );
    }

    @Test
    void shouldMapAiAssistedReviewToCommand() {
        PurchaseSuggestionReviewRequest request =
                new PurchaseSuggestionReviewRequest(
                        "APPROVED",
                        "  Additional copies would be useful.  ",
                        101L,
                        List.of(
                                "  TECHNOLOGY_COMPUTING  ",
                                "SCIENCE"
                        ),
                        List.of(42L, 43L)
                );

        assertValid(request);

        assertEquals(
                new PurchaseSuggestionReviewCommand(
                        PurchaseSuggestionStatus.APPROVED,
                        "Additional copies would be useful.",
                        101L,
                        List.of(
                                "TECHNOLOGY_COMPUTING",
                                "SCIENCE"
                        ),
                        List.of(42L, 43L)
                ),
                request.toCommand()
        );
    }

    @Test
    void shouldAcceptDismissingAllAiRecommendations() {
        PurchaseSuggestionReviewRequest request =
                new PurchaseSuggestionReviewRequest(
                        "REJECTED",
                        null,
                        101L,
                        List.of(),
                        List.of()
                );

        assertValid(request);

        PurchaseSuggestionReviewCommand command =
                request.toCommand();

        assertEquals(101L, command.reviewedAiResultId());
        assertTrue(command.confirmedCategoryCodes().isEmpty());
        assertTrue(command.confirmedDuplicateTitleIds().isEmpty());
    }

    @Test
    void shouldRejectMissingDecision() {
        assertInvalidField(
                reviewWithDecision(null),
                "decision"
        );
    }

    @Test
    void shouldRejectBlankDecision() {
        assertInvalidField(
                reviewWithDecision("   "),
                "decision"
        );
    }

    @Test
    void shouldRejectPendingDecision() {
        assertInvalidField(
                reviewWithDecision("PENDING"),
                "decision"
        );
    }

    @Test
    void shouldRejectUnknownDecision() {
        assertInvalidField(
                reviewWithDecision("ACCEPTED"),
                "decision"
        );
    }

    @Test
    void shouldRejectLowercaseDecision() {
        assertInvalidField(
                reviewWithDecision("approved"),
                "decision"
        );
    }

    @Test
    void shouldAcceptMaximumReviewNotesLength() {
        assertValid(
                new PurchaseSuggestionReviewRequest(
                        "APPROVED",
                        "A".repeat(2000),
                        null,
                        List.of(),
                        List.of()
                )
        );
    }

    @Test
    void shouldRejectOversizedReviewNotes() {
        assertInvalidField(
                new PurchaseSuggestionReviewRequest(
                        "APPROVED",
                        "A".repeat(2001),
                        null,
                        List.of(),
                        List.of()
                ),
                "reviewNotes"
        );
    }

    @Test
    void shouldRejectZeroAnalysisId() {
        assertInvalidField(
                new PurchaseSuggestionReviewRequest(
                        "APPROVED",
                        null,
                        0L,
                        List.of(),
                        List.of()
                ),
                "reviewedAiResultId"
        );
    }

    @Test
    void shouldRejectNegativeAnalysisId() {
        assertInvalidField(
                new PurchaseSuggestionReviewRequest(
                        "APPROVED",
                        null,
                        -1L,
                        List.of(),
                        List.of()
                ),
                "reviewedAiResultId"
        );
    }

    @Test
    void shouldRejectMissingCategoryCollection() {
        assertInvalidField(
                reviewWithSelections(
                        null,
                        List.of()
                ),
                "confirmedCategoryCodes"
        );
    }

    @Test
    void shouldRejectMissingDuplicateCollection() {
        assertInvalidField(
                reviewWithSelections(
                        List.of(),
                        null
                ),
                "confirmedDuplicateTitleIds"
        );
    }

    @Test
    void shouldRejectNullCategoryCode() {
        assertInvalidField(
                reviewWithSelections(
                        Arrays.asList(
                                "TECHNOLOGY_COMPUTING",
                                null
                        ),
                        List.of()
                ),
                "confirmedCategoryCodes"
        );
    }

    @Test
    void shouldRejectBlankCategoryCode() {
        assertInvalidField(
                reviewWithSelections(
                        List.of("   "),
                        List.of()
                ),
                "confirmedCategoryCodes"
        );
    }

    @Test
    void shouldRejectOversizedCategoryCode() {
        assertInvalidField(
                reviewWithSelections(
                        List.of("A".repeat(51)),
                        List.of()
                ),
                "confirmedCategoryCodes"
        );
    }

    @Test
    void shouldRejectNullDuplicateTitleId() {
        assertInvalidField(
                reviewWithSelections(
                        List.of(),
                        Arrays.asList(42L, null)
                ),
                "confirmedDuplicateTitleIds"
        );
    }

    @Test
    void shouldRejectZeroDuplicateTitleId() {
        assertInvalidField(
                reviewWithSelections(
                        List.of(),
                        List.of(0L)
                ),
                "confirmedDuplicateTitleIds"
        );
    }

    @Test
    void shouldRejectNegativeDuplicateTitleId() {
        assertInvalidField(
                reviewWithSelections(
                        List.of(),
                        List.of(-1L)
                ),
                "confirmedDuplicateTitleIds"
        );
    }

    @Test
    void shouldDefensivelyCopyReviewSelections() {
        List<String> categories =
                new ArrayList<>(
                        List.of("TECHNOLOGY_COMPUTING")
                );

        List<Long> duplicateIds =
                new ArrayList<>(
                        List.of(42L)
                );

        PurchaseSuggestionReviewRequest request =
                reviewWithSelections(
                        categories,
                        duplicateIds
                );

        categories.clear();
        duplicateIds.clear();

        assertEquals(
                List.of("TECHNOLOGY_COMPUTING"),
                request.confirmedCategoryCodes()
        );

        assertEquals(
                List.of(42L),
                request.confirmedDuplicateTitleIds()
        );
    }

    @Test
    void shouldExposeImmutableReviewSelections() {
        PurchaseSuggestionReviewRequest request =
                reviewWithSelections(
                        List.of("TECHNOLOGY_COMPUTING"),
                        List.of(42L)
                );

        assertThrows(
                UnsupportedOperationException.class,
                () -> request.confirmedCategoryCodes()
                        .add("SCIENCE")
        );

        assertThrows(
                UnsupportedOperationException.class,
                () -> request.confirmedDuplicateTitleIds()
                        .add(43L)
        );
    }

    @Test
    void shouldDelegateRepeatedSelectionsToBusinessValidation() {
        PurchaseSuggestionReviewRequest request =
                reviewWithSelections(
                        List.of(
                                "TECHNOLOGY_COMPUTING",
                                "TECHNOLOGY_COMPUTING"
                        ),
                        List.of(42L, 42L)
                );

        assertValid(request);

        PurchaseSuggestionReviewCommand command =
                request.toCommand();

        assertEquals(
                2,
                command.confirmedCategoryCodes().size()
        );

        assertEquals(
                2,
                command.confirmedDuplicateTitleIds().size()
        );
    }

    private PurchaseSuggestionReviewRequest reviewWithDecision(
            String decision
    ) {
        return new PurchaseSuggestionReviewRequest(
                decision,
                null,
                null,
                List.of(),
                List.of()
        );
    }

    private PurchaseSuggestionReviewRequest reviewWithSelections(
            List<String> categoryCodes,
            List<Long> duplicateTitleIds
    ) {
        return new PurchaseSuggestionReviewRequest(
                "APPROVED",
                null,
                null,
                categoryCodes,
                duplicateTitleIds
        );
    }

    private void assertValid(Object request) {
        var violations = validator.validate(request);

        assertTrue(
                violations.isEmpty(),
                () -> "Unexpected validation violations: "
                        + violations
        );
    }

    private void assertInvalidField(
            Object request,
            String fieldName
    ) {
        var violations = validator.validate(request);

        assertTrue(
                violations.stream()
                        .anyMatch(violation -> {
                            String path = violation
                                    .getPropertyPath()
                                    .toString();

                            return path.equals(fieldName)
                                    || path.startsWith(
                                    fieldName + "["
                            );
                        }),
                () -> "Expected validation violation for "
                        + fieldName
                        + ", actual violations: "
                        + violations
        );
    }
}