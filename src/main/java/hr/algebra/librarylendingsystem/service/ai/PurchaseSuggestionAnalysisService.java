
package hr.algebra.librarylendingsystem.service.ai;

import hr.algebra.librarylendingsystem.domain.AiProcessingStatus;
import hr.algebra.librarylendingsystem.domain.AiProviderType;
import hr.algebra.librarylendingsystem.domain.AiSuggestionResult;
import hr.algebra.librarylendingsystem.domain.AppUser;
import hr.algebra.librarylendingsystem.domain.PurchaseSuggestion;
import hr.algebra.librarylendingsystem.domain.PurchaseSuggestionStatus;
import hr.algebra.librarylendingsystem.repository.AiSuggestionResultRepository;
import hr.algebra.librarylendingsystem.repository.AppUserRepository;
import hr.algebra.librarylendingsystem.repository.PurchaseSuggestionRepository;
import hr.algebra.librarylendingsystem.service.dto.PurchaseSuggestionAnalysisResult;
import hr.algebra.librarylendingsystem.service.exception.InvalidPurchaseSuggestionException;
import hr.algebra.librarylendingsystem.service.exception.PurchaseSuggestionAnalysisConflictException;
import hr.algebra.librarylendingsystem.service.exception.PurchaseSuggestionNotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Duration;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Service
public class PurchaseSuggestionAnalysisService {

    private static final Logger LOGGER =
            LoggerFactory.getLogger(
                    PurchaseSuggestionAnalysisService.class
            );

    private static final Duration PENDING_TIMEOUT =
            Duration.ofMinutes(5);

    private final PurchaseSuggestionRepository suggestionRepository;
    private final AiSuggestionResultRepository aiResultRepository;
    private final AppUserRepository appUserRepository;
    private final PurchaseSuggestionAnalysisInputFactory inputFactory;
    private final PurchaseSuggestionAiProvider provider;
    private final PurchaseSuggestionAnalysisValidator validator;
    private final TransactionTemplate transactionTemplate;

    public PurchaseSuggestionAnalysisService(
            PurchaseSuggestionRepository suggestionRepository,
            AiSuggestionResultRepository aiResultRepository,
            AppUserRepository appUserRepository,
            PurchaseSuggestionAnalysisInputFactory inputFactory,
            PurchaseSuggestionAiProvider provider,
            PurchaseSuggestionAnalysisValidator validator,
            PlatformTransactionManager transactionManager
    ) {

        this.suggestionRepository = suggestionRepository;
        this.aiResultRepository = aiResultRepository;
        this.appUserRepository = appUserRepository;
        this.inputFactory = inputFactory;
        this.provider = provider;
        this.validator = validator;

        this.transactionTemplate =
                new TransactionTemplate(transactionManager);
    }

    @PreAuthorize("hasAnyRole('LIBRARIAN', 'ADMIN')")
    @Transactional(propagation = Propagation.NEVER)
    public PurchaseSuggestionAnalysisResult analyze(
            Long suggestionId
    ) {

        validateSuggestionId(suggestionId);

        AnalysisAttempt attempt = Objects.requireNonNull(
                transactionTemplate.execute(
                        status -> beginAnalysis(suggestionId)
                )
        );

        AnalysisPayload payload = null;

        String reportedModel = null;

        try {

            PurchaseSuggestionAnalysisInput input =
                    inputFactory.create(
                            attempt.suggestedTitle(),
                            attempt.description()
                    );

            AiProviderExecutionResult execution =
                    Objects.requireNonNull(
                            provider.execute(input),
                            "AI provider execution result is required."
                    );

            reportedModel = validateReportedModel(
                    attempt.metadata(),
                    execution.reportedModel()
            );

            PurchaseSuggestionAnalysisOutput output =
                    execution.output();

            validator.validate(input, output);

            payload = createPayload(input, output);

        } catch (RuntimeException exception) {

            LOGGER.warn(
                    "Purchase suggestion analysis {} failed ({}).",
                    attempt.id(),
                    exception.getClass().getSimpleName()
            );
        }

        AnalysisPayload finalPayload = payload;

        String finalReportedModel = reportedModel;

        return Objects.requireNonNull(
                transactionTemplate.execute(
                        status -> finishAnalysis(
                                attempt,
                                finalPayload,
                                finalReportedModel
                        )
                )
        );
    }

    private AnalysisAttempt beginAnalysis(
            Long suggestionId
    ) {

        requireActiveStaffAccount();

        PurchaseSuggestion suggestion =
                lockSuggestion(suggestionId);

        if (suggestion.getStatus()
                != PurchaseSuggestionStatus.PENDING) {

            throw new PurchaseSuggestionAnalysisConflictException(
                    "Only pending purchase suggestions can be analyzed."
            );
        }

        aiResultRepository
                .findFirstByPurchaseSuggestion_IdOrderByCreatedAtDescIdDesc(
                        suggestionId
                )
                .ifPresent(this::handlePreviousAttempt);

        AiProviderMetadata metadata =
                Objects.requireNonNull(
                        provider.metadata(),
                        "AI provider metadata is required."
                );

        AiSuggestionResult result =
                new AiSuggestionResult(
                        suggestion,
                        metadata.provider(),
                        metadata.requestedModel(),
                        metadata.promptVersion()
                );

        AiSuggestionResult saved =
                aiResultRepository.saveAndFlush(result);

        return new AnalysisAttempt(
                saved.getId(),
                suggestion.getId(),
                suggestion.getSuggestedTitle(),
                suggestion.getDescription(),
                metadata
        );
    }

    private void handlePreviousAttempt(
            AiSuggestionResult previous
    ) {

        if (previous.getProcessingStatus()
                != AiProcessingStatus.PENDING) {

            return;
        }

        OffsetDateTime expirationThreshold =
                OffsetDateTime.now(ZoneOffset.UTC)
                        .minus(PENDING_TIMEOUT);

        if (previous.getCreatedAt()
                .isAfter(expirationThreshold)) {

            throw new PurchaseSuggestionAnalysisConflictException(
                    "AI analysis is already in progress."
            );
        }

        previous.setSuggestedCategories(null);

        previous.setDuplicateCandidates(null);

        previous.setProcessingStatus(
                AiProcessingStatus.FAILED
        );

        aiResultRepository.saveAndFlush(previous);

        LOGGER.warn(
                "Recovered stale AI analysis attempt {}.",
                previous.getId()
        );
    }

    private String validateReportedModel(
            AiProviderMetadata metadata,
            String reportedModel
    ) {

        if (reportedModel == null) {

            return null;
        }

        if (metadata.provider() != AiProviderType.GEMINI) {

            throw new IllegalStateException(
                    "The selected AI provider cannot report a model."
            );
        }

        return reportedModel;
    }

    private PurchaseSuggestionAnalysisResult finishAnalysis(
            AnalysisAttempt attempt,
            AnalysisPayload payload,
            String reportedModel
    ) {

        lockSuggestion(attempt.purchaseSuggestionId());

        AiSuggestionResult result =
                aiResultRepository.findById(attempt.id())
                        .orElseThrow(() ->
                                new IllegalStateException(
                                        "AI analysis attempt is missing."
                                )
                        );

        if (result.getProcessingStatus()
                != AiProcessingStatus.PENDING) {

            return toResult(result, attempt, null);
        }

        if (reportedModel != null) {

            result.recordReportedModel(reportedModel);
        }

        if (payload == null) {

            result.setSuggestedCategories(null);

            result.setDuplicateCandidates(null);

            result.setProcessingStatus(
                    AiProcessingStatus.FAILED
            );

        } else {

            result.setSuggestedCategories(
                    payload.categories()
            );

            result.setDuplicateCandidates(
                    payload.duplicates()
            );

            result.setProcessingStatus(
                    AiProcessingStatus.COMPLETED
            );
        }

        AiSuggestionResult saved =
                aiResultRepository.saveAndFlush(result);

        return toResult(
                saved,
                attempt,
                payload == null ? null : payload.output()
        );
    }

    private AnalysisPayload createPayload(
            PurchaseSuggestionAnalysisInput input,
            PurchaseSuggestionAnalysisOutput output
    ) {

        List<Map<String, Object>> categories =
                output.suggestedCategories()
                        .stream()
                        .map(recommendation -> {

                            String categoryName =
                                    input.allowedCategories()
                                            .stream()
                                            .filter(category ->
                                                    category.code()
                                                            .equals(
                                                                    recommendation.code()
                                                            )
                                            )
                                            .findFirst()
                                            .orElseThrow()
                                            .name();

                            return Map.<String, Object>of(
                                    "code", recommendation.code(),
                                    "name", categoryName,
                                    "confidence",
                                    recommendation.confidence()
                            );
                        })
                        .toList();

        List<Map<String, Object>> duplicates =
                output.duplicateCandidates()
                        .stream()
                        .map(recommendation -> {

                            String title =
                                    input.catalogCandidates()
                                            .stream()
                                            .filter(candidate ->
                                                    candidate.titleId()
                                                            .equals(
                                                                    recommendation.titleId()
                                                            )
                                            )
                                            .findFirst()
                                            .orElseThrow()
                                            .title();

                            return Map.<String, Object>of(
                                    "titleId",
                                    recommendation.titleId(),
                                    "title", title,
                                    "similarity",
                                    recommendation.similarity(),
                                    "reason",
                                    recommendation.reason()
                            );
                        })
                        .toList();

        return new AnalysisPayload(
                output,
                categories,
                duplicates
        );
    }

    private PurchaseSuggestionAnalysisResult toResult(
            AiSuggestionResult result,
            AnalysisAttempt attempt,
            PurchaseSuggestionAnalysisOutput output
    ) {

        return new PurchaseSuggestionAnalysisResult(
                result.getId(),
                attempt.purchaseSuggestionId(),
                result.getProcessingStatus(),
                result.getCreatedAt(),
                output
        );
    }

    private PurchaseSuggestion lockSuggestion(
            Long suggestionId
    ) {

        return suggestionRepository
                .findByIdForUpdate(suggestionId)
                .orElseThrow(() ->
                        new PurchaseSuggestionNotFoundException(
                                suggestionId
                        )
                );
    }

    private void validateSuggestionId(Long suggestionId) {

        if (suggestionId == null || suggestionId <= 0) {

            throw new InvalidPurchaseSuggestionException(
                    "Purchase suggestion ID must be positive."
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

    private record AnalysisAttempt(

            Long id,

            Long purchaseSuggestionId,

            String suggestedTitle,

            String description,

            AiProviderMetadata metadata

    ) {
    }

    private record AnalysisPayload(

            PurchaseSuggestionAnalysisOutput output,

            List<Map<String, Object>> categories,

            List<Map<String, Object>> duplicates

    ) {
    }
}
