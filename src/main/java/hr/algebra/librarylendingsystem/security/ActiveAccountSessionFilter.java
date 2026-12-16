package hr.algebra.librarylendingsystem.security;

import hr.algebra.librarylendingsystem.repository.AppUserRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

public final class ActiveAccountSessionFilter
        extends OncePerRequestFilter {

    private final ObjectProvider<AppUserRepository> appUserRepository;
    private final SecurityContextLogoutHandler logoutHandler =
            new SecurityContextLogoutHandler();

    public ActiveAccountSessionFilter(
            ObjectProvider<AppUserRepository> appUserRepository
    ) {
        this.appUserRepository = appUserRepository;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {

        Authentication authentication = SecurityContextHolder
                .getContext()
                .getAuthentication();

        if (authentication != null
                && authentication.isAuthenticated()
                && authentication.getPrincipal()
                instanceof LibraryUserPrincipal principal) {

            boolean enabled = appUserRepository.getObject()
                    .existsByEmailIgnoreCaseAndEnabledTrue(
                            principal.getUsername()
                    );

            if (!enabled) {
                logoutHandler.logout(
                        request,
                        response,
                        authentication
                );

                response.sendRedirect(
                        request.getContextPath() + "/login?error"
                );

                return;
            }
        }

        filterChain.doFilter(request, response);
    }
}
