package hr.algebra.librarylendingsystem.service.ai;

import hr.algebra.librarylendingsystem.domain.AiProcessingStatus;
import hr.algebra.librarylendingsystem.domain.AiSuggestionResult;
import hr.algebra.librarylendingsystem.domain.AppUser;
import hr.algebra.librarylendingsystem.repository.AiSuggestionResultRepository;
import hr.algebra.librarylendingsystem.repository.AppUserRepository;
import hr.algebra.librarylendingsystem.repository.PurchaseSuggestionRepository;
import hr.algebra.librarylendingsystem.service.PaginationSupport;
import hr.algebra.librarylendingsystem.service.dto.PurchaseSuggestionAnalysisHistoryItem;
import hr.algebra.librarylendingsystem.service.dto.PurchaseSuggestionAnalysisHistoryItem.CategoryRecommendation;
import hr.algebra.librarylendingsystem.service.dto.PurchaseSuggestionAnalysisHistoryItem.DuplicateRecommendation;
import hr.algebra.librarylendingsystem.service.exception.InvalidPurchaseSuggestionException;
import hr.algebra.librarylendingsystem.service.exception.PurchaseSuggestionAnalysisNotFoundException;
import hr.algebra.librarylendingsystem.service.exception.PurchaseSuggestionNotFoundException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

@Service
public class PurchaseSuggestionAnalysisHistoryService {

    private static final Sort ANALYSIS_HISTORY_SORT =
            Sort.by(
                    Sort.Direction.DESC,
                    "createdAt",
                    "id"
            );

    private final PurchaseSuggestionRepository suggestionRepository;
    private final AiSuggestionResultRepository aiResultRepository;
    private final AppUserRepository appUserRepository;

    public PurchaseSuggestionAnalysisHistoryService(
            PurchaseSuggestionRepository suggestionRepository,
            AiSuggestionResultRepository aiResultRepository,
            AppUserRepository appUserRepository
    ) {
        this.suggestionRepository = suggestionRepository;
        this.aiResultRepository = aiResultRepository;
        this.appUserRepository = appUserRepository;
    }

    @PreAuthorize("hasAnyRole('LIBRARIAN', 'ADMIN')")
    @Transactional(readOnly = true)
    public List<PurchaseSuggestionAnalysisHistoryItem> findHistory(
            Long suggestionId
    ) {
        validateSuggestionId(suggestionId);
        requireActiveStaffAccount();

        if (!suggestionRepository.existsById(suggestionId)) {
            throw new PurchaseSuggestionNotFoundException(
                    suggestionId
            );
        }

        return aiResultRepository
                .findByPurchaseSuggestion_IdOrderByCreatedAtDescIdDesc(
                        suggestionId
                )
                .stream()
                .map(result -> toHistoryItem(result, suggestionId))
                .toList();
    }

    @PreAuthorize("hasAnyRole('LIBRARIAN', 'ADMIN')")
    @Transactional(readOnly = true)
    public Page<PurchaseSuggestionAnalysisHistoryItem> findHistory(
            Long suggestionId,
            int page,
            int size
    ) {
        validateSuggestionId(suggestionId);
        requireActiveStaffAccount();

        Pageable pageable = PaginationSupport.fixed(
                page,
                size,
                ANALYSIS_HISTORY_SORT
        );

        if (!suggestionRepository.existsById(suggestionId)) {
            throw new PurchaseSuggestionNotFoundException(
                    suggestionId
            );
        }

        return aiResultRepository
                .findByPurchaseSuggestion_Id(
                        suggestionId,
                        pageable
                )
                .map(result -> toHistoryItem(
                        result,
                        suggestionId
                ));
    }

    @PreAuthorize("hasAnyRole('LIBRARIAN', 'ADMIN')")
    @Transactional(readOnly = true)
    public PurchaseSuggestionAnalysisHistoryItem findAnalysis(
            Long suggestionId,
            Long analysisId
    ) {
        validateSuggestionId(suggestionId);
        validateAnalysisId(analysisId);

        requireActiveStaffAccount();

        if (!suggestionRepository.existsById(suggestionId)) {
            throw new PurchaseSuggestionNotFoundException(
                    suggestionId
            );
        }

        AiSuggestionResult result = aiResultRepository
                .findByIdAndPurchaseSuggestion_Id(
                        analysisId,
                        suggestionId
                )
                .orElseThrow(() ->
                        new PurchaseSuggestionAnalysisNotFoundException(
                                suggestionId,
                                analysisId
                        )
                );

        return toHistoryItem(result, suggestionId);
    }

    private PurchaseSuggestionAnalysisHistoryItem toHistoryItem(
            AiSuggestionResult result,
            Long suggestionId
    ) {
        List<CategoryRecommendation> categories = List.of();
        List<DuplicateRecommendation> duplicates = List.of();

        if (result.getProcessingStatus()
                == AiProcessingStatus.COMPLETED) {

            categories = mapCategories(
                    result.getSuggestedCategories()
            );

            duplicates = mapDuplicates(
                    result.getDuplicateCandidates()
            );
        }

        return new PurchaseSuggestionAnalysisHistoryItem(
                result.getId(),
                suggestionId,
                result.getProcessingStatus(),
                result.getCreatedAt(),
                categories,
                duplicates,
                result.getProvider(),
                result.getRequestedModel(),
                result.getReportedModel(),
                result.getPromptVersion()
        );
    }

    private List<CategoryRecommendation> mapCategories(
            List<Map<String, Object>> categories
    ) {
        if (categories == null) {
            return List.of();
        }

        return categories.stream()
                .map(category -> {
                    String code = requiredText(
                            category,
                            "code"
                    );

                    return new CategoryRecommendation(
                            code,
                            optionalText(
                                    category,
                                    "name",
                                    code
                            ),
                            requiredScore(
                                    category,
                                    "confidence"
                            )
                    );
                })
                .toList();
    }

    private List<DuplicateRecommendation> mapDuplicates(
            List<Map<String, Object>> duplicates
    ) {
        if (duplicates == null) {
            return List.of();
        }

        return duplicates.stream()
                .map(duplicate -> {
                    Long titleId = requiredIdentifier(
                            duplicate,
                            "titleId"
                    );

                    return new DuplicateRecommendation(
                            titleId,
                            optionalText(
                                    duplicate,
                                    "title",
                                    "Catalog title #" + titleId
                            ),
                            requiredScore(
                                    duplicate,
                                    "similarity"
                            ),
                            optionalText(
                                    duplicate,
                                    "reason",
                                    null
                            )
                    );
                })
                .toList();
    }

    private String requiredText(
            Map<String, Object> values,
            String key
    ) {
        Object value = values.get(key);

        if (!(value instanceof String text)
                || text.isBlank()) {

            throw new IllegalStateException(
                    "Invalid stored AI text field: " + key
            );
        }

        return text;
    }

    private String optionalText(
            Map<String, Object> values,
            String key,
            String fallback
    ) {
        Object value = values.get(key);

        if (value == null) {
            return fallback;
        }

        if (!(value instanceof String text)) {
            throw new IllegalStateException(
                    "Invalid stored AI text field: " + key
            );
        }

        return text.isBlank() ? fallback : text;
    }

    private double requiredScore(
            Map<String, Object> values,
            String key
    ) {
        Object value = values.get(key);

        if (!(value instanceof Number number)) {
            throw new IllegalStateException(
                    "Invalid stored AI score: " + key
            );
        }

        double score = number.doubleValue();

        if (!Double.isFinite(score)
                || score < 0.0
                || score > 1.0) {

            throw new IllegalStateException(
                    "Invalid stored AI score: " + key
            );
        }

        return score;
    }

    private Long requiredIdentifier(
            Map<String, Object> values,
            String key
    ) {
        Object value = values.get(key);

        if (!(value instanceof Number number)) {
            throw new IllegalStateException(
                    "Invalid stored AI identifier: " + key
            );
        }

        try {
            long identifier = new java.math.BigDecimal(
                    number.toString()
            ).longValueExact();

            if (identifier <= 0) {
                throw new IllegalStateException(
                        "Invalid stored AI identifier: " + key
                );
            }

            return identifier;

        } catch (ArithmeticException
                 | NumberFormatException exception) {

            throw new IllegalStateException(
                    "Invalid stored AI identifier: " + key,
                    exception
            );
        }
    }

    private void validateSuggestionId(Long suggestionId) {
        if (suggestionId == null || suggestionId <= 0) {
            throw new InvalidPurchaseSuggestionException(
                    "Purchase suggestion ID must be positive."
            );
        }
    }

    private void validateAnalysisId(Long analysisId) {
        if (analysisId == null || analysisId <= 0) {
            throw new InvalidPurchaseSuggestionException(
                    "AI analysis ID must be positive."
            );
        }
    }

    private void requireActiveStaffAccount() {
        Authentication authentication = SecurityContextHolder
                .getContext()
                .getAuthentication();

        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {

            throw new AccessDeniedException(
                    "Staff authentication is required."
            );
        }

        AppUser account = appUserRepository
                .findWithRolesByEmailIgnoreCase(
                        authentication.getName()
                )
                .filter(AppUser::isEnabled)
                .orElseThrow(() ->
                        new AccessDeniedException(
                                "The authenticated account is unavailable."
                        )
                );

        boolean staff = account.getRoles()
                .stream()
                .anyMatch(role ->
                        "LIBRARIAN".equals(role.getName())
                                || "ADMIN".equals(role.getName())
                );

        if (!staff) {
            throw new AccessDeniedException(
                    "An active staff role is required."
            );
        }
    }
}