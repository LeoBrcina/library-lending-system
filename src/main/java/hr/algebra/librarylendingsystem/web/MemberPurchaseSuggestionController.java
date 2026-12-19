package hr.algebra.librarylendingsystem.web;

import hr.algebra.librarylendingsystem.service.PurchaseSuggestionService;
import hr.algebra.librarylendingsystem.service.dto.PurchaseSuggestionCommand;
import hr.algebra.librarylendingsystem.service.exception.InvalidPurchaseSuggestionException;
import hr.algebra.librarylendingsystem.web.form.PurchaseSuggestionForm;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/member/purchase-suggestions")
public class MemberPurchaseSuggestionController {

    private static final String VIEW =
            "member/purchase-suggestions";

    private final PurchaseSuggestionService purchaseSuggestionService;

    public MemberPurchaseSuggestionController(
            PurchaseSuggestionService purchaseSuggestionService
    ) {
        this.purchaseSuggestionService = purchaseSuggestionService;
    }

    @GetMapping
    public String showSuggestions(Model model) {
        model.addAttribute(
                "suggestionForm",
                new PurchaseSuggestionForm()
        );

        return renderPage(model);
    }

    @PostMapping
    public String submitSuggestion(
            @Valid @ModelAttribute("suggestionForm")
            PurchaseSuggestionForm form,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes
    ) {
        if (bindingResult.hasErrors()) {
            return renderPage(model);
        }

        PurchaseSuggestionCommand command =
                new PurchaseSuggestionCommand(
                        form.getSuggestedTitle(),
                        form.getDescription()
                );

        try {
            purchaseSuggestionService.submit(command);
        } catch (InvalidPurchaseSuggestionException exception) {
            bindingResult.reject(
                    "purchaseSuggestion.invalid",
                    exception.getMessage()
            );

            return renderPage(model);
        }

        redirectAttributes.addFlashAttribute(
                "successMessage",
                "Your purchase suggestion was submitted successfully."
        );

        return "redirect:/member/purchase-suggestions";
    }

    private String renderPage(Model model) {
        model.addAttribute(
                "suggestions",
                purchaseSuggestionService.findMySuggestions()
        );

        model.addAttribute(
                "activeNavigation",
                "member-purchase-suggestions"
        );

        return VIEW;
    }
}