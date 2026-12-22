package pl.edu.agh.pkb.security;

import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Holds the user that is currently working with the application. The project is a
 * single-session application, so one application-wide holder is enough; it is what
 * makes "switching user" possible without a web session.
 */
@Component
public class CurrentUserContext {

    private final AtomicReference<AuthenticatedUser> current = new AtomicReference<>();

    public Optional<AuthenticatedUser> get() {
        return Optional.ofNullable(current.get());
    }

    public void set(AuthenticatedUser user) {
        current.set(user);
    }

    public void clear() {
        current.set(null);
    }
}
