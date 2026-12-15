package hr.algebra.librarylendingsystem.web;

import hr.algebra.librarylendingsystem.service.AdminUserService;
import hr.algebra.librarylendingsystem.service.exception.InvalidUserAccountOperationException;
import hr.algebra.librarylendingsystem.service.exception.UserAccountNotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/users")
public class AdminUserManagementController {

    private final AdminUserService adminUserService;

    public AdminUserManagementController(
            AdminUserService adminUserService
    ) {
        this.adminUserService = adminUserService;
    }

    @GetMapping
    public String showUsers(Model model) {
        model.addAttribute(
                "accounts",
                adminUserService.findAllUsers()
        );

        model.addAttribute(
                "activeNavigation",
                "admin-users"
        );

        return "admin/users";
    }

    @PostMapping("/{userId}/enable")
    public String enableAccount(
            @PathVariable Long userId,
            RedirectAttributes redirectAttributes
    ) {
        return updateAccountStatus(
                userId,
                true,
                redirectAttributes
        );
    }

    @PostMapping("/{userId}/disable")
    public String disableAccount(
            @PathVariable Long userId,
            RedirectAttributes redirectAttributes
    ) {
        return updateAccountStatus(
                userId,
                false,
                redirectAttributes
        );
    }

    private String updateAccountStatus(
            Long userId,
            boolean enabled,
            RedirectAttributes redirectAttributes
    ) {
        try {
            adminUserService.setAccountEnabled(
                    userId,
                    enabled
            );
        } catch (UserAccountNotFoundException exception) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "User account not found.",
                    exception
            );
        } catch (InvalidUserAccountOperationException exception) {
            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    exception.getMessage()
            );

            return "redirect:/admin/users";
        }

        redirectAttributes.addFlashAttribute(
                "successMessage",
                enabled
                        ? "Account enabled successfully."
                        : "Account disabled successfully."
        );

        return "redirect:/admin/users";
    }
}
