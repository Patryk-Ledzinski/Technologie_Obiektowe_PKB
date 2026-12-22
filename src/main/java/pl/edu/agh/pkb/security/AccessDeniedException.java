package pl.edu.agh.pkb.security;

/** Thrown when the current user lacks the permission needed for an operation. */
public class AccessDeniedException extends RuntimeException {

    public AccessDeniedException(String message) {
        super(message);
    }
}
