package pl.edu.agh.pkb.security;

/** Thrown when an operation requires a logged-in user but nobody is logged in. */
public class NotAuthenticatedException extends RuntimeException {

    public NotAuthenticatedException(String message) {
        super(message);
    }
}
