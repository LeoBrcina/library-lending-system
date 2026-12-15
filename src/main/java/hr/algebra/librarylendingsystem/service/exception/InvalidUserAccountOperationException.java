package hr.algebra.librarylendingsystem.service.exception;

public class InvalidUserAccountOperationException extends RuntimeException {

    public InvalidUserAccountOperationException(String message) {
        super(message);
    }
}
