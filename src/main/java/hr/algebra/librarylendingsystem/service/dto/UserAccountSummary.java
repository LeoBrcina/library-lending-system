package hr.algebra.librarylendingsystem.service.dto;

import java.util.List;

public record UserAccountSummary(
        Long id,
        String email,
        String firstName,
        String lastName,
        boolean enabled,
        List<String> roles
) {
}
