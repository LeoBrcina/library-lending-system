
package hr.algebra.librarylendingsystem.service.ai;

import hr.algebra.librarylendingsystem.service.ai
        .PurchaseSuggestionAnalysisInput.CatalogCandidate;
import hr.algebra.librarylendingsystem.service.ai
        .PurchaseSuggestionAnalysisInput.CategoryCandidate;
import hr.algebra.librarylendingsystem.service.ai
        .PurchaseSuggestionAnalysisOutput.CategoryRecommendation;
import hr.algebra.librarylendingsystem.service.ai
        .PurchaseSuggestionAnalysisOutput.DuplicateRecommendation;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

@Component
@ConditionalOnProperty(
        prefix = "library.ai",
        name = "provider",
        havingValue = "stub",
        matchIfMissing = true
)
public class StubPurchaseSuggestionAiProvider
        implements PurchaseSuggestionAiProvider {

    private static final int MAX_CATEGORY_RECOMMENDATIONS = 3;
    private static final int MAX_DUPLICATE_CANDIDATES = 5;

    private static final double MIN_DUPLICATE_SIMILARITY = 0.60;

    private static final Map<String, List<String>> CATEGORY_KEYWORDS =
            Map.ofEntries(
                    Map.entry(
                            "FICTION",
                            List.of(
                                    "novel", "fiction", "literature",
                                    "roman", "knjizevnost", "pripovijetka"
                            )
                    ),
                    Map.entry(
                            "MYSTERY_THRILLER",
                            List.of(
                                    "mystery", "thriller", "detective",
                                    "crime", "kriminalisticki",
                                    "detektiv", "triler"
                            )
                    ),
                    Map.entry(
                            "SCI_FI_FANTASY",
                            List.of(
                                    "science fiction", "sci fi",
                                    "fantasy", "space travel",
                                    "znanstvena fantastika",
                                    "fantastika", "svemirski"
                            )
                    ),
                    Map.entry(
                            "HISTORY",
                            List.of(
                                    "history", "historical",
                                    "civilization", "ancient",
                                    "povijest", "povijesni",
                                    "civilizacija", "antika"
                            )
                    ),
                    Map.entry(
                            "BIOGRAPHY_MEMOIR",
                            List.of(
                                    "biography", "autobiography",
                                    "memoir", "biografija",
                                    "autobiografija", "memoari"
                            )
                    ),
                    Map.entry(
                            "SCIENCE",
                            List.of(
                                    "physics", "chemistry",
                                    "biology", "astronomy",
                                    "fizika", "kemija",
                                    "biologija", "astronomija"
                            )
                    ),
                    Map.entry(
                            "TECHNOLOGY_COMPUTING",
                            List.of(
                                    "programming", "software",
                                    "java", "python", "computing",
                                    "technology", "database",
                                    "programiranje", "racunalstvo",
                                    "tehnologija", "baza podataka"
                            )
                    ),
                    Map.entry(
                            "BUSINESS_ECONOMICS",
                            List.of(
                                    "business", "economics",
                                    "finance", "management",
                                    "poduzetnistvo", "ekonomija",
                                    "financije", "poslovanje"
                            )
                    ),
                    Map.entry(
                            "PHILOSOPHY",
                            List.of(
                                    "philosophy", "ethics",
                                    "logic", "stoicism",
                                    "filozofija", "etika",
                                    "logika", "stoicizam"
                            )
                    ),
                    Map.entry(
                            "CHILDRENS_LITERATURE",
                            List.of(
                                    "children", "picture book",
                                    "fairy tale", "kids",
                                    "djeca", "djecja",
                                    "slikovnica", "bajka"
                            )
                    )
            );

    @Override
    public AiProviderMetadata metadata() {

        return AiProviderMetadata.stub();
    }

    @Override
    public PurchaseSuggestionAnalysisOutput analyze(
            PurchaseSuggestionAnalysisInput input
    ) {
        Objects.requireNonNull(input, "AI input is required.");

        String normalizedText = normalize(
                input.suggestedTitle() + " " + input.description()
        );

        List<CategoryRecommendation> categories =
                recommendCategories(
                        normalizedText,
                        input.allowedCategories()
                );

        List<DuplicateRecommendation> duplicates =
                findDuplicateCandidates(
                        normalize(input.suggestedTitle()),
                        input.catalogCandidates()
                );

        return new PurchaseSuggestionAnalysisOutput(
                categories,
                duplicates
        );
    }

    private List<CategoryRecommendation> recommendCategories(
            String normalizedText,
            List<CategoryCandidate> allowedCategories
    ) {
        List<CategoryRecommendation> recommendations =
                new ArrayList<>();

        for (CategoryCandidate category : allowedCategories) {
            List<String> keywords = CATEGORY_KEYWORDS
                    .getOrDefault(category.code(), List.of());

            long matches = keywords.stream()
                    .filter(keyword ->
                            containsKeyword(
                                    normalizedText,
                                    keyword
                            )
                    )
                    .count();

            if (matches > 0) {
                recommendations.add(
                        new CategoryRecommendation(
                                category.code(),
                                categoryScore(matches)
                        )
                );
            }
        }

        return recommendations.stream()
                .sorted(
                        Comparator.comparingDouble(
                                        CategoryRecommendation::confidence
                                )
                                .reversed()
                                .thenComparing(
                                        CategoryRecommendation::code
                                )
                )
                .limit(MAX_CATEGORY_RECOMMENDATIONS)
                .toList();
    }

    private boolean containsKeyword(
            String normalizedText,
            String keyword
    ) {
        String paddedText = " " + normalizedText + " ";
        String paddedKeyword = " " + normalize(keyword) + " ";

        return paddedText.contains(paddedKeyword);
    }

    private double categoryScore(long matches) {
        if (matches == 1) {
            return 0.65;
        }

        if (matches == 2) {
            return 0.80;
        }

        return 0.90;
    }

    private List<DuplicateRecommendation> findDuplicateCandidates(
            String normalizedSuggestedTitle,
            List<CatalogCandidate> catalogCandidates
    ) {
        List<DuplicateRecommendation> recommendations =
                new ArrayList<>();

        if (normalizedSuggestedTitle.isBlank()) {
            return List.of();
        }

        for (CatalogCandidate candidate : catalogCandidates) {
            String normalizedCatalogTitle = normalize(
                    candidate.title()
            );

            if (normalizedCatalogTitle.isBlank()) {
                continue;
            }

            if (normalizedSuggestedTitle.equals(
                    normalizedCatalogTitle
            )) {
                recommendations.add(
                        new DuplicateRecommendation(
                                candidate.titleId(),
                                1.0,
                                "Normalized titles match."
                        )
                );

                continue;
            }

            double similarity = calculateTitleSimilarity(
                    normalizedSuggestedTitle,
                    normalizedCatalogTitle
            );

            if (similarity >= MIN_DUPLICATE_SIMILARITY) {
                recommendations.add(
                        new DuplicateRecommendation(
                                candidate.titleId(),
                                similarity,
                                "Titles share several words."
                        )
                );
            }
        }

        return recommendations.stream()
                .sorted(
                        Comparator.comparingDouble(
                                        DuplicateRecommendation::similarity
                                )
                                .reversed()
                                .thenComparing(
                                        DuplicateRecommendation::titleId
                                )
                )
                .limit(MAX_DUPLICATE_CANDIDATES)
                .toList();
    }

    private double calculateTitleSimilarity(
            String firstTitle,
            String secondTitle
    ) {
        Set<String> firstWords = words(firstTitle);
        Set<String> secondWords = words(secondTitle);

        Set<String> intersection = new HashSet<>(firstWords);
        intersection.retainAll(secondWords);

        if (intersection.size() < 2) {
            return 0.0;
        }

        Set<String> union = new HashSet<>(firstWords);
        union.addAll(secondWords);

        if (union.isEmpty()) {
            return 0.0;
        }

        return (double) intersection.size() / union.size();
    }

    private Set<String> words(String normalizedText) {
        if (normalizedText.isBlank()) {
            return Set.of();
        }

        return new HashSet<>(
                List.of(normalizedText.split(" "))
        );
    }

    private String normalize(String value) {
        if (value == null || value.isBlank()) {
            return "";
        }

        return Normalizer.normalize(
                        value,
                        Normalizer.Form.NFD
                )
                .replaceAll("\\p{M}+", "")
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^\\p{L}\\p{N}]+", " ")
                .trim();
    }
}
