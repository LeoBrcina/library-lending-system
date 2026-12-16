package hr.algebra.librarylendingsystem.security;

import hr.algebra.librarylendingsystem.domain.AppUser;
import hr.algebra.librarylendingsystem.repository.AppUserRepository;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.List;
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

        List<SimpleGrantedAuthority> authorities = appUser.getRoles()
                .stream()
                .map(role -> new SimpleGrantedAuthority(
                        "ROLE_" + role.getName()
                ))
                .toList();

        return new LibraryUserPrincipal(
                appUser.getEmail(),
                appUser.getPasswordHash(),
                appUser.isEnabled(),
                authorities
        );
    }
}
