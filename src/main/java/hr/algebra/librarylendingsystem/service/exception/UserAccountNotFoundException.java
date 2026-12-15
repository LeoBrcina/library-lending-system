package hr.algebra.librarylendingsystem.service.exception;

public class UserAccountNotFoundException extends RuntimeException {

    public UserAccountNotFoundException(Long userId) {
        super("User account not found: " + userId);
    }
}
