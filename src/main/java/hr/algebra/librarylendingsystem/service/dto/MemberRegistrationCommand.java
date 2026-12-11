package hr.algebra.librarylendingsystem.service.dto;

public record MemberRegistrationCommand(
        String firstName,
        String lastName,
        String email,
        String password,
        String confirmPassword
) {
}
