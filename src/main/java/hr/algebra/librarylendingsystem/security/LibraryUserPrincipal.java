package hr.algebra.librarylendingsystem.security;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.User;

import java.util.Collection;

public final class LibraryUserPrincipal extends User {

    private static final long serialVersionUID = 1L;

    public LibraryUserPrincipal(
            String username,
            String password,
            boolean enabled,
            Collection<? extends GrantedAuthority> authorities
    ) {
        super(
                username,
                password,
                enabled,
                true,
                true,
                true,
                authorities
        );
    }
}
