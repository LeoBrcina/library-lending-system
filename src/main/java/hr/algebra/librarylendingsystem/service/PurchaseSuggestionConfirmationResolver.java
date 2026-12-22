package hr.algebra.librarylendingsystem.service;

import hr.algebra.librarylendingsystem.domain.AiProcessingStatus;
import hr.algebra.librarylendingsystem.domain.AiSuggestionResult;
import hr.algebra.librarylendingsystem.domain.BookTitle;
import hr.algebra.librarylendingsystem.domain.Category;
import hr.algebra.librarylendingsystem.repository.AiSuggestionResultRepository;
import hr.algebra.librarylendingsystem.repository.BookTitleRepository;
import hr.algebra.librarylendingsystem.repository.CategoryRepository;
import hr.algebra.librarylendingsystem.service.dto.PurchaseSuggestionConfirmation;
import hr.algebra.librarylendingsystem.service.exception.InvalidPurchaseSuggestionConfirmationException;
import hr.algebra.librarylendingsystem.service.exception.InvalidPurchaseSuggestionException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class PurchaseSuggestionConfirmationResolver {

    private static final int MAX_CATEGORY_CODE_LENGTH = 50;

    private final AiSuggestionResultRepository aiResultRepository;
    private final CategoryRepository categoryRepository;
    private final BookTitleRepository bookTitleRepository;

    public PurchaseSuggestionConfirmationResolver(
            AiSuggestionResultRepository aiResultRepository,
            CategoryRepository categoryRepository,
            BookTitleRepository bookTitleRepository
    ) {
        this.aiResultRepository = aiResultRepository;
        this.categoryRepository = categoryRepository;
        this.bookTitleRepository = bookTitleRepository;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public PurchaseSuggestionConfirmation resolve(
            Long suggestionId,
            Long reviewedAiResultId,
            List<String> confirmedCategoryCodes,
            List<Long> confirmedDuplicateTitleIds
    ) {
        validatePositiveIdentifier(
                suggestionId,
                "Purchase suggestion ID"
        );

        List<String> categoryCodes =
                normalizeCategoryCodes(
                        confirmedCategoryCodes
                );

        List<Long> duplicateTitleIds =
                validateDuplicateTitleIds(
                        confirmedDuplicateTitleIds
                );

        AiSuggestionResult analysis = resolveAnalysis(
                suggestionId,
                reviewedAiResultId
        );

        if (analysis != null
                && !duplicateTitleIds.isEmpty()) {

            validateRecommendedDuplicates(
                    analysis,
                    duplicateTitleIds
            );
        }

        List<Map<String, Object>> categorySnapshots =
                resolveCategories(categoryCodes);

        List<Map<String, Object>> duplicateSnapshots =
                resolveDuplicates(duplicateTitleIds);

        return new PurchaseSuggestionConfirmation(
                reviewedAiResultId,
                categorySnapshots,
                duplicateSnapshots
        );
    }

    private AiSuggestionResult resolveAnalysis(
            Long suggestionId,
            Long reviewedAiResultId
    ) {
        if (reviewedAiResultId == null) {
            return null;
        }

        validatePositiveIdentifier(
                reviewedAiResultId,
                "AI analysis ID"
        );

        AiSuggestionResult analysis = aiResultRepository
                .findById(reviewedAiResultId)
                .orElseThrow(() ->
                        new InvalidPurchaseSuggestionConfirmationException(
                                "The selected AI analysis is unavailable."
                        )
                );

        if (!suggestionId.equals(
                analysis.getPurchaseSuggestion().getId()
        )) {
            throw new InvalidPurchaseSuggestionConfirmationException(
                    "The selected AI analysis is unavailable."
            );
        }

        if (analysis.getProcessingStatus()
                != AiProcessingStatus.COMPLETED) {

            throw new InvalidPurchaseSuggestionConfirmationException(
                    "Only completed AI analyses can be confirmed."
            );
        }

        return analysis;
    }

    private List<String> normalizeCategoryCodes(
            List<String> categoryCodes
    ) {
        if (categoryCodes == null) {
            throw new InvalidPurchaseSuggestionException(
                    "Confirmed categories must be provided."
            );
        }

        Set<String> normalizedCodes =
                new LinkedHashSet<>();

        for (String code : categoryCodes) {

            if (code == null || code.isBlank()) {
                throw new InvalidPurchaseSuggestionException(
                        "Confirmed category codes must not be blank."
                );
            }

            String normalizedCode = code.trim();

            if (normalizedCode.length()
                    > MAX_CATEGORY_CODE_LENGTH) {

                throw new InvalidPurchaseSuggestionException(
                        "Confirmed category codes must not exceed "
                                + MAX_CATEGORY_CODE_LENGTH
                                + " characters."
                );
            }

            if (!normalizedCodes.add(normalizedCode)) {
                throw new InvalidPurchaseSuggestionConfirmationException(
                        "Confirmed categories must not contain duplicates."
                );
            }
        }

        return List.copyOf(normalizedCodes);
    }

    private List<Long> validateDuplicateTitleIds(
            List<Long> titleIds
    ) {
        if (titleIds == null) {
            throw new InvalidPurchaseSuggestionException(
                    "Confirmed duplicate titles must be provided."
            );
        }

        Set<Long> uniqueTitleIds =
                new LinkedHashSet<>();

        for (Long titleId : titleIds) {

            validatePositiveIdentifier(
                    titleId,
                    "Confirmed duplicate title ID"
            );

            if (!uniqueTitleIds.add(titleId)) {
                throw new InvalidPurchaseSuggestionConfirmationException(
                        "Confirmed duplicate titles must not contain repeated IDs."
                );
            }
        }

        return List.copyOf(uniqueTitleIds);
    }

    private void validateRecommendedDuplicates(
            AiSuggestionResult analysis,
            List<Long> confirmedTitleIds
    ) {
        Set<Long> recommendedTitleIds =
                new HashSet<>();

        List<Map<String, Object>> recommendations =
                analysis.getDuplicateCandidates();

        if (recommendations != null) {

            for (Map<String, Object> recommendation
                    : recommendations) {

                if (recommendation == null) {
                    throw invalidStoredRecommendation();
                }

                Long titleId = readStoredTitleId(
                        recommendation.get("titleId")
                );

                recommendedTitleIds.add(titleId);
            }
        }

        if (!recommendedTitleIds.containsAll(
                confirmedTitleIds
        )) {
            throw new InvalidPurchaseSuggestionConfirmationException(
                    "Confirmed duplicate titles must belong to "
                            + "the selected AI analysis."
            );
        }
    }

    private Long readStoredTitleId(Object value) {
        if (!(value instanceof Number number)) {
            throw invalidStoredRecommendation();
        }

        try {
            long titleId = new BigDecimal(
                    number.toString()
            ).longValueExact();

            if (titleId <= 0) {
                throw invalidStoredRecommendation();
            }

            return titleId;

        } catch (ArithmeticException
                 | NumberFormatException exception) {

            throw invalidStoredRecommendation();
        }
    }

    private InvalidPurchaseSuggestionConfirmationException
    invalidStoredRecommendation() {

        return new InvalidPurchaseSuggestionConfirmationException(
                "The selected AI analysis contains invalid duplicate "
                        + "recommendation data. Select another completed "
                        + "analysis or continue with a manual review."
        );
    }

    private List<Map<String, Object>> resolveCategories(
            List<String> categoryCodes
    ) {
        if (categoryCodes.isEmpty()) {
            return List.of();
        }

        Map<String, Category> categoriesByCode =
                categoryRepository.findAll()
                        .stream()
                        .collect(Collectors.toMap(
                                Category::getCode,
                                Function.identity()
                        ));

        List<Map<String, Object>> snapshots =
                new ArrayList<>();

        for (String categoryCode : categoryCodes) {

            Category category =
                    categoriesByCode.get(categoryCode);

            if (category == null) {
                throw new InvalidPurchaseSuggestionConfirmationException(
                        "A confirmed category is no longer available."
                );
            }

            snapshots.add(
                    Map.of(
                            "code", category.getCode(),
                            "name", category.getName()
                    )
            );
        }

        return snapshots;
    }

    private List<Map<String, Object>> resolveDuplicates(
            List<Long> titleIds
    ) {
        if (titleIds.isEmpty()) {
            return List.of();
        }

        Map<Long, BookTitle> titlesById =
                bookTitleRepository.findAllById(titleIds)
                        .stream()
                        .collect(Collectors.toMap(
                                BookTitle::getId,
                                Function.identity()
                        ));

        List<Map<String, Object>> snapshots =
                new ArrayList<>();

        for (Long titleId : titleIds) {

            BookTitle title =
                    titlesById.get(titleId);

            if (title == null) {
                throw new InvalidPurchaseSuggestionConfirmationException(
                        "A confirmed duplicate title is no longer available."
                );
            }

            snapshots.add(
                    Map.of(
                            "titleId", title.getId(),
                            "title", title.getTitle()
                    )
            );
        }

        return snapshots;
    }

    private void validatePositiveIdentifier(
            Long identifier,
            String fieldName
    ) {
        if (identifier == null || identifier <= 0) {
            throw new InvalidPurchaseSuggestionException(
                    fieldName + " must be positive."
            );
        }
    }
}