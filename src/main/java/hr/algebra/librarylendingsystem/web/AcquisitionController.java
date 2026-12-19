package hr.algebra.librarylendingsystem.web;

import hr.algebra.librarylendingsystem.domain.AiProcessingStatus;
import hr.algebra.librarylendingsystem.service.PurchaseSuggestionService;
import hr.algebra.librarylendingsystem.service.ai.PurchaseSuggestionAnalysisHistoryService;
import hr.algebra.librarylendingsystem.service.ai.PurchaseSuggestionAnalysisService;
import hr.algebra.librarylendingsystem.service.dto.PurchaseSuggestionAnalysisHistoryItem;
import hr.algebra.librarylendingsystem.service.dto.PurchaseSuggestionAnalysisResult;
import hr.algebra.librarylendingsystem.service.dto.PurchaseSuggestionReviewDetails;
import hr.algebra.librarylendingsystem.service.exception.InvalidPurchaseSuggestionException;
import hr.algebra.librarylendingsystem.service.exception.PurchaseSuggestionAnalysisConflictException;
import hr.algebra.librarylendingsystem.service.exception.PurchaseSuggestionNotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
@RequestMapping("/staff/acquisitions")
public class AcquisitionController {

    private static final Logger LOGGER =
            LoggerFactory.getLogger(AcquisitionController.class);

    private final PurchaseSuggestionService purchaseSuggestionService;
    private final PurchaseSuggestionAnalysisService analysisService;
    private final PurchaseSuggestionAnalysisHistoryService historyService;

    public AcquisitionController(
            PurchaseSuggestionService purchaseSuggestionService,
            PurchaseSuggestionAnalysisService analysisService,
            PurchaseSuggestionAnalysisHistoryService historyService
    ) {
        this.purchaseSuggestionService = purchaseSuggestionService;
        this.analysisService = analysisService;
        this.historyService = historyService;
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
            Model model
    ) {
        try {
            PurchaseSuggestionReviewDetails suggestion =
                    purchaseSuggestionService.findReviewDetails(id);

            model.addAttribute("suggestion", suggestion);

            loadAnalysisHistory(id, model);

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

        model.addAttribute(
                "activeNavigation",
                "staff-acquisitions"
        );

        return "staff/acquisitions/details";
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

    private void loadAnalysisHistory(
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
    }
}