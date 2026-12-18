package hr.algebra.librarylendingsystem;

import hr.algebra.librarylendingsystem.service.ai
        .PurchaseSuggestionAnalysisInput;
import hr.algebra.librarylendingsystem.service.ai
        .PurchaseSuggestionAnalysisInput.CatalogCandidate;
import hr.algebra.librarylendingsystem.service.ai
        .PurchaseSuggestionAnalysisInput.CategoryCandidate;
import hr.algebra.librarylendingsystem.service.ai
        .PurchaseSuggestionAnalysisOutput;
import hr.algebra.librarylendingsystem.service.ai
        .PurchaseSuggestionAnalysisOutput.CategoryRecommendation;
import hr.algebra.librarylendingsystem.service.ai
        .PurchaseSuggestionAnalysisOutput.DuplicateRecommendation;
import hr.algebra.librarylendingsystem.service.ai
        .PurchaseSuggestionAnalysisValidator;
import hr.algebra.librarylendingsystem.service.exception.InvalidAiAnalysisOutputException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.stream.LongStream;

import static org.junit.jupiter.api.Assertions.*;

class PurchaseSuggestionAnalysisValidatorTests {

    private PurchaseSuggestionAnalysisValidator validator;
    private PurchaseSuggestionAnalysisInput input;

    @BeforeEach
    void setUp() {
        validator = new PurchaseSuggestionAnalysisValidator();

        input = new PurchaseSuggestionAnalysisInput(
                "Clean Code",
                "A book about software development.",
                List.of(
                        new CategoryCandidate(
                                "TECHNOLOGY_COMPUTING",
                                "Technology & Computing"
                        ),
                        new CategoryCandidate(
                                "HISTORY",
                                "History"
                        ),
                        new CategoryCandidate(
                                "SCIENCE",
                                "Science"
                        ),
                        new CategoryCandidate(
                                "PHILOSOPHY",
                                "Philosophy"
                        )
                ),
                LongStream.rangeClosed(1, 6)
                        .mapToObj(id ->
                                new CatalogCandidate(
                                        id,
                                        "Catalog Title " + id,
                                        "Test Author",
                                        null
                                )
                        )
                        .toList()
        );
    }

    @Test
    void shouldAcceptValidRecommendations() {
        PurchaseSuggestionAnalysisOutput output =
                new PurchaseSuggestionAnalysisOutput(
                        List.of(
                                category(
                                        "TECHNOLOGY_COMPUTING",
                                        0.90
                                )
                        ),
                        List.of(
                                duplicate(
                                        1L,
                                        0.85,
                                        "The titles may refer to the same book."
                                )
                        )
                );

        assertDoesNotThrow(
                () -> validator.validate(input, output)
        );
    }

    @Test
    void shouldAcceptEmptyRecommendations() {
        PurchaseSuggestionAnalysisOutput output =
                new PurchaseSuggestionAnalysisOutput(
                        List.of(),
                        List.of()
                );

        assertDoesNotThrow(
                () -> validator.validate(input, output)
        );
    }

    @Test
    void shouldRejectMissingOutput() {
        assertInvalid(null);
    }

    @Test
    void shouldRejectUnknownCategory() {
        assertInvalid(
                new PurchaseSuggestionAnalysisOutput(
                        List.of(
                                category(
                                        "UNKNOWN_CATEGORY",
                                        0.90
                                )
                        ),
                        List.of()
                )
        );
    }

    @Test
    void shouldRejectUnknownCatalogTitle() {
        assertInvalid(
                new PurchaseSuggestionAnalysisOutput(
                        List.of(),
                        List.of(
                                duplicate(
                                        999L,
                                        0.95,
                                        "Potential duplicate."
                                )
                        )
                )
        );
    }

    @Test
    void shouldRejectRepeatedCategory() {
        assertInvalid(
                new PurchaseSuggestionAnalysisOutput(
                        List.of(
                                category(
                                        "TECHNOLOGY_COMPUTING",
                                        0.90
                                ),
                                category(
                                        "TECHNOLOGY_COMPUTING",
                                        0.80
                                )
                        ),
                        List.of()
                )
        );
    }

    @Test
    void shouldRejectRepeatedCatalogTitle() {
        assertInvalid(
                new PurchaseSuggestionAnalysisOutput(
                        List.of(),
                        List.of(
                                duplicate(
                                        1L,
                                        0.90,
                                        "First recommendation."
                                ),
                                duplicate(
                                        1L,
                                        0.80,
                                        "Repeated recommendation."
                                )
                        )
                )
        );
    }

    @Test
    void shouldRejectInvalidCategoryConfidence() {
        Double[] invalidScores = {
                null,
                -0.01,
                1.01,
                Double.NaN,
                Double.POSITIVE_INFINITY,
                Double.NEGATIVE_INFINITY
        };

        for (Double score : invalidScores) {
            assertInvalid(
                    new PurchaseSuggestionAnalysisOutput(
                            List.of(
                                    category(
                                            "TECHNOLOGY_COMPUTING",
                                            score
                                    )
                            ),
                            List.of()
                    )
            );
        }
    }

    @Test
    void shouldRejectInvalidDuplicateSimilarity() {
        Double[] invalidScores = {
                null,
                -0.01,
                1.01,
                Double.NaN,
                Double.POSITIVE_INFINITY,
                Double.NEGATIVE_INFINITY
        };

        for (Double score : invalidScores) {
            assertInvalid(
                    new PurchaseSuggestionAnalysisOutput(
                            List.of(),
                            List.of(
                                    duplicate(
                                            1L,
                                            score,
                                            "Potential duplicate."
                                    )
                            )
                    )
            );
        }
    }

    @Test
    void shouldRejectTooManyCategoryRecommendations() {
        assertInvalid(
                new PurchaseSuggestionAnalysisOutput(
                        List.of(
                                category(
                                        "TECHNOLOGY_COMPUTING",
                                        0.90
                                ),
                                category(
                                        "HISTORY",
                                        0.80
                                ),
                                category(
                                        "SCIENCE",
                                        0.70
                                ),
                                category(
                                        "PHILOSOPHY",
                                        0.60
                                )
                        ),
                        List.of()
                )
        );
    }

    @Test
    void shouldRejectTooManyDuplicateCandidates() {
        List<DuplicateRecommendation> duplicates =
                LongStream.rangeClosed(1, 6)
                        .mapToObj(id ->
                                duplicate(
                                        id,
                                        0.85,
                                        "Potential duplicate."
                                )
                        )
                        .toList();

        assertInvalid(
                new PurchaseSuggestionAnalysisOutput(
                        List.of(),
                        duplicates
                )
        );
    }

    @Test
    void shouldRejectInvalidDuplicateReasons() {
        String[] invalidReasons = {
                null,
                "",
                "   ",
                "A".repeat(501)
        };

        for (String reason : invalidReasons) {
            assertInvalid(
                    new PurchaseSuggestionAnalysisOutput(
                            List.of(),
                            List.of(
                                    duplicate(
                                            1L,
                                            0.85,
                                            reason
                                    )
                            )
                    )
            );
        }
    }

    private CategoryRecommendation category(
            String code,
            Double confidence
    ) {
        return new CategoryRecommendation(
                code,
                confidence
        );
    }

    private DuplicateRecommendation duplicate(
            Long titleId,
            Double similarity,
            String reason
    ) {
        return new DuplicateRecommendation(
                titleId,
                similarity,
                reason
        );
    }

    private void assertInvalid(
            PurchaseSuggestionAnalysisOutput output
    ) {
        assertThrows(
                InvalidAiAnalysisOutputException.class,
                () -> validator.validate(input, output)
        );
    }
}
