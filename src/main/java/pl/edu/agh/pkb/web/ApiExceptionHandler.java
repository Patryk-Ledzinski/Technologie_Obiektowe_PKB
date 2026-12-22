package pl.edu.agh.pkb.web;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import pl.edu.agh.pkb.csv.CsvException;
import pl.edu.agh.pkb.security.AccessDeniedException;
import pl.edu.agh.pkb.security.NotAuthenticatedException;

import java.util.Map;
import java.util.NoSuchElementException;

/**
 * Translates domain and security exceptions into clean JSON HTTP responses for the web UI.
 */
@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(NotAuthenticatedException.class)
    public ResponseEntity<Map<String, String>> handleNotAuthenticated(NotAuthenticatedException e) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(Map.of("error", e.getMessage()));
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<Map<String, String>> handleAccessDenied(AccessDeniedException e) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(Map.of("error", e.getMessage()));
    }

    @ExceptionHandler(NoSuchElementException.class)
    public ResponseEntity<Map<String, String>> handleNotFound(NoSuchElementException e) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(Map.of("error", e.getMessage() != null ? e.getMessage() : "Not found"));
    }

    @ExceptionHandler({IllegalArgumentException.class, IllegalStateException.class, CsvException.class})
    public ResponseEntity<Map<String, String>> handleBadRequest(RuntimeException e) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(Map.of("error", e.getMessage() != null ? e.getMessage() : "Bad request"));
    }
}
