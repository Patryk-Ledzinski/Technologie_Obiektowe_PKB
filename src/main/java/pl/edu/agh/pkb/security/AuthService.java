package pl.edu.agh.pkb.security;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.edu.agh.pkb.model.auth.User;
import pl.edu.agh.pkb.repository.UserRepository;

import java.util.Optional;

/**
 * Logging in (username + password) and switching between users (username only,
 * intended for demos and for the office administrator) for the current session.
 */
@Service
public class AuthService {

    private final UserRepository userRepository;
    private final CurrentUserContext context;

    public AuthService(UserRepository userRepository, CurrentUserContext context) {
        this.userRepository = userRepository;
        this.context = context;
    }

    @Transactional(readOnly = true)
    public AuthenticatedUser login(String username, String rawPassword) {
        User user = userRepository.findByUsername(username)
                .filter(candidate -> PasswordHasher.matches(rawPassword, candidate.getPasswordHash()))
                .orElseThrow(() -> new NotAuthenticatedException("Invalid username or password"));
        return activate(user);
    }

    /** Changes the active user without a password (user switching). */
    @Transactional(readOnly = true)
    public AuthenticatedUser switchUser(String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new NotAuthenticatedException("Unknown user: " + username));
        return activate(user);
    }

    public void logout() {
        context.clear();
    }

    public Optional<AuthenticatedUser> getCurrentUser() {
        return context.get();
    }

    private AuthenticatedUser activate(User user) {
        AuthenticatedUser snapshot = new AuthenticatedUser(
                user.getId(),
                user.getUsername(),
                user.getRole().getName(),
                user.getRole().getPermissions(),
                user.getProvider() != null ? user.getProvider().getId() : null,
                user.getProvider() != null ? user.getProvider().getName() : null);
        context.set(snapshot);
        return snapshot;
    }
}
