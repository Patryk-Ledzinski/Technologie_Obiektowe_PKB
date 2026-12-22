package pl.edu.agh.pkb.web;

import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import pl.edu.agh.pkb.repository.UserRepository;
import pl.edu.agh.pkb.security.AuthService;
import pl.edu.agh.pkb.security.AuthenticatedUser;

import java.util.Comparator;
import java.util.List;

/**
 * Authentication and user-switching endpoints used by the web dashboard.
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final UserRepository userRepository;

    public AuthController(AuthService authService, UserRepository userRepository) {
        this.authService = authService;
        this.userRepository = userRepository;
    }

    @GetMapping("/me")
    public SessionResponse me() {
        return authService.getCurrentUser()
                .map(user -> new SessionResponse(true, user))
                .orElse(new SessionResponse(false, null));
    }

    @GetMapping("/users")
    @Transactional(readOnly = true)
    public List<UserAccountOption> users() {
        return userRepository.findAll().stream()
                .sorted(Comparator.comparing(u -> u.getUsername()))
                .map(u -> new UserAccountOption(
                        u.getUsername(),
                        u.getRole().getName(),
                        u.getProvider() != null ? u.getProvider().getId() : null,
                        u.getProvider() != null ? u.getProvider().getName() : null))
                .toList();
    }

    @PostMapping("/login")
    public SessionResponse login(@RequestBody LoginRequest request) {
        AuthenticatedUser user = authService.login(request.username(), request.password());
        return new SessionResponse(true, user);
    }

    @PostMapping("/switch")
    public SessionResponse switchUser(@RequestBody SwitchUserRequest request) {
        AuthenticatedUser user = authService.switchUser(request.username());
        return new SessionResponse(true, user);
    }

    @PostMapping("/logout")
    public SessionResponse logout() {
        authService.logout();
        return new SessionResponse(false, null);
    }

    public record LoginRequest(String username, String password) {}
    public record SwitchUserRequest(String username) {}
    public record SessionResponse(boolean authenticated, AuthenticatedUser user) {}
    public record UserAccountOption(String username, String roleName, Long providerId, String providerName) {}
}
