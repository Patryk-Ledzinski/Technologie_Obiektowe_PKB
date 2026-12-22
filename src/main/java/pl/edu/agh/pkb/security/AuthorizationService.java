package pl.edu.agh.pkb.security;

import org.springframework.stereotype.Service;
import pl.edu.agh.pkb.model.auth.Permission;

/**
 * Permission checks against the current user. {@link Permission#ADMIN_FULL_ACCESS}
 * implies every other permission.
 */
@Service
public class AuthorizationService {

    private final CurrentUserContext context;

    public AuthorizationService(CurrentUserContext context) {
        this.context = context;
    }

    public AuthenticatedUser requireAuthenticated() {
        return context.get().orElseThrow(() ->
                new NotAuthenticatedException("No user is logged in"));
    }

    public boolean hasPermission(Permission permission) {
        return context.get().map(user -> hasPermission(user, permission)).orElse(false);
    }

    public AuthenticatedUser require(Permission permission) {
        AuthenticatedUser user = requireAuthenticated();
        if (!hasPermission(user, permission)) {
            throw new AccessDeniedException("User '" + user.username() + "' (role " + user.roleName()
                    + ") has no permission " + permission);
        }
        return user;
    }

    private static boolean hasPermission(AuthenticatedUser user, Permission permission) {
        return user.permissions().contains(Permission.ADMIN_FULL_ACCESS)
                || user.permissions().contains(permission);
    }
}
