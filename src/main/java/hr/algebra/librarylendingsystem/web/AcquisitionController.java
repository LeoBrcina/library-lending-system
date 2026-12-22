package hr.algebra.librarylendingsystem.web;

import hr.algebra.librarylendingsystem.domain.AiProcessingStatus;
import hr.algebra.librarylendingsystem.domain.PurchaseSuggestionStatus;
import hr.algebra.librarylendingsystem.service.AcquisitionCategoryQueryService;
import hr.algebra.librarylendingsystem.service.PurchaseSuggestionService;
import hr.algebra.librarylendingsystem.service.ai.PurchaseSuggestionAnalysisHistoryService;
import hr.algebra.librarylendingsystem.service.ai.PurchaseSuggestionAnalysisService;
import hr.algebra.librarylendingsystem.service.dto.PurchaseSuggestionAnalysisHistoryItem;
import hr.algebra.librarylendingsystem.service.dto.PurchaseSuggestionAnalysisResult;
import hr.algebra.librarylendingsystem.service.dto.PurchaseSuggestionReviewDetails;
import hr.algebra.librarylendingsystem.service.exception.InvalidPurchaseSuggestionException;
import hr.algebra.librarylendingsystem.service.exception.PurchaseSuggestionAnalysisConflictException;
import hr.algebra.librarylendingsystem.service.exception.PurchaseSuggestionNotFoundException;
import hr.algebra.librarylendingsystem.service.exception.PurchaseSuggestionReviewConflictException;
import hr.algebra.librarylendingsystem.web.form.PurchaseSuggestionReviewForm;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;
import java.util.Objects;

@Controller
@RequestMapping("/staff/acquisitions")
public class AcquisitionController {

    private static final Logger LOGGER =
            LoggerFactory.getLogger(AcquisitionController.class);

    private static final String DETAILS_VIEW =
            "staff/acquisitions/details";

    private final PurchaseSuggestionService purchaseSuggestionService;
    private final PurchaseSuggestionAnalysisService analysisService;
    private final PurchaseSuggestionAnalysisHistoryService historyService;
    private final AcquisitionCategoryQueryService categoryQueryService;

    public AcquisitionController(
            PurchaseSuggestionService purchaseSuggestionService,
            PurchaseSuggestionAnalysisService analysisService,
            PurchaseSuggestionAnalysisHistoryService historyService,
            AcquisitionCategoryQueryService categoryQueryService
    ) {
        this.purchaseSuggestionService =
                purchaseSuggestionService;

        this.analysisService =
                analysisService;

        this.historyService =
                historyService;

        this.categoryQueryService =
                categoryQueryService;
    }

    @InitBinder("reviewForm")
    public void configureReviewBinding(WebDataBinder binder) {
        binder.setAllowedFields(
                "decision",
                "reviewNotes",
                "reviewedAiResultId",
                "confirmedCategoryCodes",
                "confirmedDuplicateTitleIds"
        );
    }

    @GetMapping
    public String showQueue(Model model) {
        model.addAttribute(
                "suggestions",
                purchaseSuggestionService.findPendingForReview()
        );

        model.addAttribute(
                "activeNavigation",
                "staff-acquisitions"
        );

        return "staff/acquisitions/list";
    }

    @GetMapping("/{id}")
    public String showDetails(
            @PathVariable Long id,
            @RequestParam(required = false) Long analysisId,
            Model model
    ) {
        PurchaseSuggestionReviewDetails suggestion =
                findSuggestion(id);

        List<PurchaseSuggestionAnalysisHistoryItem> history =
                prepareDetailsModel(suggestion, model);

        if (suggestion.status()
                == PurchaseSuggestionStatus.PENDING) {

            List<PurchaseSuggestionAnalysisHistoryItem> completed =
                    completedAnalyses(history);

            PurchaseSuggestionReviewForm form =
                    new PurchaseSuggestionReviewForm();

            PurchaseSuggestionAnalysisHistoryItem selected =
                    selectAnalysis(
                            analysisId,
                            completed
                    );

            if (selected != null) {
                form.setReviewedAiResultId(selected.id());
            }

            model.addAttribute("reviewForm", form);
            model.addAttribute("reviewBasisSelectionRequired", false);

            prepareReviewModel(
                    completed,
                    selected,
                    model
            );
        }

        return DETAILS_VIEW;
    }

    @PostMapping("/{id}/review")
    public String reviewSuggestion(
            @PathVariable Long id,
            @Valid @ModelAttribute("reviewForm")
            PurchaseSuggestionReviewForm form,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes
    ) {
        if (id == null || id <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Purchase suggestion ID must be positive."
            );
        }

        if (form.getDecision()
                == PurchaseSuggestionStatus.PENDING) {

            bindingResult.rejectValue(
                    "decision",
                    "purchaseSuggestion.review.decision.invalid",
                    "Select APPROVED or REJECTED."
            );
        }

        if (bindingResult.hasErrors()) {
            return renderReviewErrors(id, form, bindingResult, model);
        }

        try {
            purchaseSuggestionService.review(
                    id,
                    form.toCommand()
            );

        } catch (InvalidPurchaseSuggestionException exception) {

            bindingResult.reject(
                    "purchaseSuggestion.review.invalid",
                    exception.getMessage()
            );

            return renderReviewErrors(id, form, bindingResult, model);

        } catch (PurchaseSuggestionReviewConflictException exception) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    exception.getMessage()
            );

            return "redirect:/staff/acquisitions/" + id;

        } catch (PurchaseSuggestionNotFoundException exception) {

            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Purchase suggestion not found.",
                    exception
            );
        }

        redirectAttributes.addFlashAttribute(
                "successMessage",
                "Purchase suggestion reviewed successfully."
        );

        return "redirect:/staff/acquisitions/" + id;
    }

    @PostMapping("/{id}/analyze")
    public String analyzeSuggestion(
            @PathVariable Long id,
            RedirectAttributes redirectAttributes
    ) {
        try {
            PurchaseSuggestionAnalysisResult result =
                    analysisService.analyze(id);

            if (result.processingStatus()
                    == AiProcessingStatus.COMPLETED) {

                redirectAttributes.addFlashAttribute(
                        "successMessage",
                        "AI analysis completed successfully."
                );

            } else if (result.processingStatus()
                    == AiProcessingStatus.FAILED) {

                redirectAttributes.addFlashAttribute(
                        "errorMessage",
                        "AI analysis failed. You may retry or continue with a manual review."
                );

            } else {
                redirectAttributes.addFlashAttribute(
                        "infoMessage",
                        "AI analysis is still being processed."
                );
            }

        } catch (PurchaseSuggestionAnalysisConflictException exception) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    exception.getMessage()
            );

        } catch (PurchaseSuggestionNotFoundException exception) {

            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Purchase suggestion not found.",
                    exception
            );

        } catch (InvalidPurchaseSuggestionException exception) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    exception.getMessage(),
                    exception
            );
        }

        return "redirect:/staff/acquisitions/" + id;
    }

    private String renderReviewErrors(
            Long id,
            PurchaseSuggestionReviewForm form,
            BindingResult bindingResult,
            Model model
    ) {
        PurchaseSuggestionReviewDetails suggestion =
                findSuggestion(id);

        List<PurchaseSuggestionAnalysisHistoryItem> history =
                prepareDetailsModel(suggestion, model);

        if (suggestion.status()
                != PurchaseSuggestionStatus.PENDING) {

            model.addAttribute(
                    "errorMessage",
                    "This suggestion has already been reviewed."
            );

            return DETAILS_VIEW;
        }

        List<PurchaseSuggestionAnalysisHistoryItem> completed =
                completedAnalyses(history);

        PurchaseSuggestionAnalysisHistoryItem selected =
                completed.stream()
                        .filter(attempt ->
                                Objects.equals(
                                        attempt.id(),
                                        form.getReviewedAiResultId()
                                )
                        )
                        .findFirst()
                        .orElse(null);

        boolean reviewBasisSelectionRequired =
                bindingResult.hasFieldErrors("reviewedAiResultId")
                        || (form.getReviewedAiResultId() != null
                        && selected == null);

        model.addAttribute(
                "reviewBasisSelectionRequired",
                reviewBasisSelectionRequired
        );

        prepareReviewModel(
                completed,
                reviewBasisSelectionRequired ? null : selected,
                model
        );

        return DETAILS_VIEW;
    }

    private PurchaseSuggestionReviewDetails findSuggestion(
            Long id
    ) {
        try {
            return purchaseSuggestionService
                    .findReviewDetails(id);

        } catch (PurchaseSuggestionNotFoundException exception) {

            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Purchase suggestion not found.",
                    exception
            );

        } catch (InvalidPurchaseSuggestionException exception) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    exception.getMessage(),
                    exception
            );
        }
    }

    private List<PurchaseSuggestionAnalysisHistoryItem>
    prepareDetailsModel(
            PurchaseSuggestionReviewDetails suggestion,
            Model model
    ) {
        model.addAttribute(
                "suggestion",
                suggestion
        );

        model.addAttribute(
                "activeNavigation",
                "staff-acquisitions"
        );

        try {
            return loadAnalysisHistory(
                    suggestion.id(),
                    model
            );

        } catch (PurchaseSuggestionNotFoundException exception) {

            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Purchase suggestion not found.",
                    exception
            );

        } catch (InvalidPurchaseSuggestionException exception) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    exception.getMessage(),
                    exception
            );
        }
    }

    private void prepareReviewModel(
            List<PurchaseSuggestionAnalysisHistoryItem> completed,
            PurchaseSuggestionAnalysisHistoryItem selected,
            Model model
    ) {
        model.addAttribute(
                "completedAnalyses",
                completed
        );

        model.addAttribute(
                "selectedReviewAnalysis",
                selected
        );

        model.addAttribute(
                "reviewCategoryOptions",
                categoryQueryService.findAll()
        );

        model.addAttribute(
                "recommendedCategoryCodes",
                selected == null
                        ? List.of()
                        : selected.suggestedCategories()
                        .stream()
                        .map(
                                PurchaseSuggestionAnalysisHistoryItem
                                        .CategoryRecommendation::code
                        )
                        .toList()
        );
    }

    private List<PurchaseSuggestionAnalysisHistoryItem>
    completedAnalyses(
            List<PurchaseSuggestionAnalysisHistoryItem> history
    ) {
        return history.stream()
                .filter(attempt ->
                        attempt.processingStatus()
                                == AiProcessingStatus.COMPLETED
                )
                .toList();
    }

    private PurchaseSuggestionAnalysisHistoryItem selectAnalysis(
            Long analysisId,
            List<PurchaseSuggestionAnalysisHistoryItem> completed
    ) {
        if (analysisId == null) {
            return completed.isEmpty()
                    ? null
                    : completed.getFirst();
        }

        if (analysisId == 0L) {
            return null;
        }

        return completed.stream()
                .filter(attempt ->
                        analysisId.equals(attempt.id())
                )
                .findFirst()
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.BAD_REQUEST,
                                "The selected completed analysis is unavailable."
                        )
                );
    }

    private List<PurchaseSuggestionAnalysisHistoryItem>
    loadAnalysisHistory(
            Long suggestionId,
            Model model
    ) {
        List<PurchaseSuggestionAnalysisHistoryItem> history;

        model.addAttribute(
                "analysisHistoryUnavailable",
                false
        );

        try {
            history = historyService.findHistory(suggestionId);

        } catch (IllegalStateException exception) {

            LOGGER.warn(
                    "Unable to display AI history for purchase suggestion {} ({}).",
                    suggestionId,
                    exception.getClass().getSimpleName()
            );

            model.addAttribute(
                    "analysisHistoryUnavailable",
                    true
            );

            history = List.of();
        }

        model.addAttribute(
                "analysisHistory",
                history
        );

        model.addAttribute(
                "latestAnalysis",
                history.isEmpty()
                        ? null
                        : history.getFirst()
        );

        return history;
    }
}