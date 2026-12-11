package hr.algebra.librarylendingsystem.web;

import hr.algebra.librarylendingsystem.service.MemberRegistrationService;
import hr.algebra.librarylendingsystem.service.dto.MemberRegistrationCommand;
import hr.algebra.librarylendingsystem.service.exception.DuplicateEmailException;
import hr.algebra.librarylendingsystem.web.form.MemberRegistrationForm;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/register")
public class MemberRegistrationController {

    private final MemberRegistrationService registrationService;

    public MemberRegistrationController(
            MemberRegistrationService registrationService
    ) {
        this.registrationService = registrationService;
    }

    @GetMapping
    public String showRegistrationForm(Model model) {
        model.addAttribute(
                "registrationForm",
                new MemberRegistrationForm()
        );

        return "auth/register";
    }

    @PostMapping
    public String register(
            @Valid @ModelAttribute("registrationForm")
            MemberRegistrationForm form,
            BindingResult bindingResult
    ) {
        if (form.getPassword() != null
                && form.getConfirmPassword() != null
                && !form.getPassword().equals(form.getConfirmPassword())) {
            bindingResult.rejectValue(
                    "confirmPassword",
                    "registration.passwordMismatch",
                    "Passwords do not match."
            );
        }

        if (bindingResult.hasErrors()) {
            return "auth/register";
        }

        MemberRegistrationCommand command =
                new MemberRegistrationCommand(
                        form.getFirstName(),
                        form.getLastName(),
                        form.getEmail(),
                        form.getPassword(),
                        form.getConfirmPassword()
                );

        try {
            registrationService.register(command);
        } catch (DuplicateEmailException exception) {
            bindingResult.rejectValue(
                    "email",
                    "registration.duplicateEmail",
                    exception.getMessage()
            );

            return "auth/register";
        } catch (IllegalArgumentException exception) {
            bindingResult.reject(
                    "registration.invalid",
                    exception.getMessage()
            );

            return "auth/register";
        }

        return "redirect:/login?registered";
    }
}
