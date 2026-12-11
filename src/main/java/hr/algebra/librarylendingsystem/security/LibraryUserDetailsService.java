package hr.algebra.librarylendingsystem.security;

import hr.algebra.librarylendingsystem.domain.AppUser;
import hr.algebra.librarylendingsystem.repository.AppUserRepository;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.Locale;

@Service
public class LibraryUserDetailsService implements UserDetailsService {

    private final AppUserRepository appUserRepository;

    public LibraryUserDetailsService(
            AppUserRepository appUserRepository
    ) {
        this.appUserRepository = appUserRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String username)
            throws UsernameNotFoundException {

        if (username == null || username.isBlank()) {
            throw new UsernameNotFoundException(
                    "Invalid username or password."
            );
        }

        String normalizedEmail = username.trim()
                .toLowerCase(Locale.ROOT);

        AppUser appUser = appUserRepository
                .findWithRolesByEmailIgnoreCase(normalizedEmail)
                .orElseThrow(() -> new UsernameNotFoundException(
                        "Invalid username or password."
                ));

        if (appUser.getRoles().isEmpty()) {
            throw new UsernameNotFoundException(
                    "Invalid username or password."
            );
        }

        String[] authorities = appUser.getRoles()
                .stream()
                .map(role -> "ROLE_" + role.getName())
                .toArray(String[]::new);

        return User.withUsername(appUser.getEmail())
                .password(appUser.getPasswordHash())
                .authorities(authorities)
                .disabled(!appUser.isEnabled())
                .build();
    }
}
