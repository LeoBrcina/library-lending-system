package hr.algebra.librarylendingsystem.web;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import java.security.Principal;

@ControllerAdvice
public class HeaderAccountAdvice {

    @ModelAttribute("signedInEmail")
    public String signedInEmail(Principal principal) {
        return principal == null ? null : principal.getName();
    }

    @ModelAttribute("canManageCatalog")
    public boolean canManageCatalog(Principal principal) {
        if (!(principal instanceof Authentication authentication)
                || !authentication.isAuthenticated()) {
            return false;
        }

        return authentication.getAuthorities().stream()
                .anyMatch(authority ->
                        "ROLE_LIBRARIAN".equals(authority.getAuthority())
                                || "ROLE_ADMIN".equals(authority.getAuthority())
                );
    }
}
