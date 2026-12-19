package hr.algebra.librarylendingsystem;

import hr.algebra.librarylendingsystem.domain.PurchaseSuggestionStatus;
import hr.algebra.librarylendingsystem.service.dto.PurchaseSuggestionReviewCommand;
import hr.algebra.librarylendingsystem.web.form.PurchaseSuggestionReviewForm;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class PurchaseSuggestionReviewFormTests {

    private static ValidatorFactory validatorFactory;
    private static Validator validator;

    private PurchaseSuggestionReviewForm form;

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

    @BeforeEach
    void setUp() {
        form = new PurchaseSuggestionReviewForm();
    }

    @Test
    void shouldNotDefaultFinalDecision() {
        assertNull(form.getDecision());
    }

    @Test
    void shouldDefaultToEmptyConfirmationSelections() {
        assertNotNull(form.getConfirmedCategoryCodes());
        assertNotNull(form.getConfirmedDuplicateTitleIds());

        assertTrue(
                form.getConfirmedCategoryCodes().isEmpty()
        );

        assertTrue(
                form.getConfirmedDuplicateTitleIds().isEmpty()
        );

        assertNull(form.getReviewedAiResultId());
    }

    @Test
    void shouldRequireFinalDecision() {
        assertInvalidField("decision");
    }

    @Test
    void shouldAcceptManualApprovalWithoutSelections() {
        form.setDecision(
                PurchaseSuggestionStatus.APPROVED
        );

        assertTrue(
                validator.validate(form).isEmpty()
        );
    }

    @Test
    void shouldAcceptManualRejectionWithoutNotes() {
        form.setDecision(
                PurchaseSuggestionStatus.REJECTED
        );

        assertTrue(
                validator.validate(form).isEmpty()
        );
    }

    @Test
    void shouldTrimReviewNotes() {
        form.setReviewNotes(
                "  Catalog verified.  "
        );

        assertEquals(
                "Catalog verified.",
                form.getReviewNotes()
        );
    }

    @Test
    void shouldAcceptMaximumReviewNotesLength() {
        form.setDecision(
                PurchaseSuggestionStatus.APPROVED
        );

        form.setReviewNotes("A".repeat(2000));

        assertTrue(
                validator.validate(form).isEmpty()
        );
    }

    @Test
    void shouldRejectOversizedReviewNotes() {
        form.setDecision(
                PurchaseSuggestionStatus.APPROVED
        );

        form.setReviewNotes("A".repeat(2001));

        assertInvalidField("reviewNotes");
    }

    @Test
    void shouldRejectZeroAnalysisId() {
        form.setDecision(
                PurchaseSuggestionStatus.APPROVED
        );

        form.setReviewedAiResultId(0L);

        assertInvalidField("reviewedAiResultId");
    }

    @Test
    void shouldRejectNegativeAnalysisId() {
        form.setDecision(
                PurchaseSuggestionStatus.APPROVED
        );

        form.setReviewedAiResultId(-1L);

        assertInvalidField("reviewedAiResultId");
    }

    @Test
    void shouldRejectNullCategoryCollection() {
        form.setDecision(
                PurchaseSuggestionStatus.APPROVED
        );

        form.setConfirmedCategoryCodes(null);

        assertInvalidField("confirmedCategoryCodes");
    }

    @Test
    void shouldRejectNullDuplicateCollection() {
        form.setDecision(
                PurchaseSuggestionStatus.APPROVED
        );

        form.setConfirmedDuplicateTitleIds(null);

        assertInvalidField("confirmedDuplicateTitleIds");
    }

    @Test
    void shouldMapAiAssistedReviewToCommand() {
        form.setDecision(
                PurchaseSuggestionStatus.APPROVED
        );

        form.setReviewNotes(
                "  Additional copies would be useful.  "
        );

        form.setReviewedAiResultId(101L);

        form.setConfirmedCategoryCodes(
                List.of("TECHNOLOGY", "SCIENCE")
        );

        form.setConfirmedDuplicateTitleIds(
                List.of(42L, 43L)
        );

        PurchaseSuggestionReviewCommand command =
                form.toCommand();

        assertEquals(
                PurchaseSuggestionStatus.APPROVED,
                command.decision()
        );

        assertEquals(
                "Additional copies would be useful.",
                command.reviewNotes()
        );

        assertEquals(
                101L,
                command.reviewedAiResultId()
        );

        assertEquals(
                List.of("TECHNOLOGY", "SCIENCE"),
                command.confirmedCategoryCodes()
        );

        assertEquals(
                List.of(42L, 43L),
                command.confirmedDuplicateTitleIds()
        );
    }

    @Test
    void shouldMapManualReviewToCommand() {
        form.setDecision(
                PurchaseSuggestionStatus.REJECTED
        );

        PurchaseSuggestionReviewCommand command =
                form.toCommand();

        assertEquals(
                PurchaseSuggestionStatus.REJECTED,
                command.decision()
        );

        assertNull(command.reviewNotes());
        assertNull(command.reviewedAiResultId());

        assertTrue(
                command.confirmedCategoryCodes().isEmpty()
        );

        assertTrue(
                command.confirmedDuplicateTitleIds().isEmpty()
        );
    }

    @Test
    void shouldDefensivelyCopySubmittedCollections() {
        List<String> categoryCodes =
                new ArrayList<>(
                        List.of("TECHNOLOGY")
                );

        List<Long> duplicateTitleIds =
                new ArrayList<>(
                        List.of(42L)
                );

        form.setConfirmedCategoryCodes(
                categoryCodes
        );

        form.setConfirmedDuplicateTitleIds(
                duplicateTitleIds
        );

        categoryCodes.clear();
        duplicateTitleIds.clear();

        assertEquals(
                List.of("TECHNOLOGY"),
                form.getConfirmedCategoryCodes()
        );

        assertEquals(
                List.of(42L),
                form.getConfirmedDuplicateTitleIds()
        );
    }

    @Test
    void shouldPreserveCommandAfterFormSelectionsChange() {
        form.setDecision(
                PurchaseSuggestionStatus.APPROVED
        );

        form.setConfirmedCategoryCodes(
                List.of("TECHNOLOGY")
        );

        form.setConfirmedDuplicateTitleIds(
                List.of(42L)
        );

        PurchaseSuggestionReviewCommand command =
                form.toCommand();

        form.getConfirmedCategoryCodes().clear();

        form.getConfirmedDuplicateTitleIds().clear();

        assertEquals(
                List.of("TECHNOLOGY"),
                command.confirmedCategoryCodes()
        );

        assertEquals(
                List.of(42L),
                command.confirmedDuplicateTitleIds()
        );
    }

    private void assertInvalidField(String fieldName) {
        Set<ConstraintViolation<PurchaseSuggestionReviewForm>>
                violations = validator.validate(form);

        assertTrue(
                violations.stream()
                        .anyMatch(violation ->
                                fieldName.equals(
                                        violation.getPropertyPath()
                                                .toString()
                                )
                        ),
                "Expected validation violation for "
                        + fieldName
        );
    }
}