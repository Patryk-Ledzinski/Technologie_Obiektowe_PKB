package pl.edu.agh.pkb.security;

import pl.edu.agh.pkb.model.auth.Permission;

import java.util.Set;

/**
 * Immutable snapshot of the logged-in user taken at login/switch time.
 * Holding a snapshot (instead of a JPA entity) avoids lazy-loading problems
 * outside of a transaction.
 */
public record AuthenticatedUser(
        Long id,
        String username,
        String roleName,
        Set<Permission> permissions,
        Long providerId,
        String providerName) {

    public AuthenticatedUser {
        permissions = Set.copyOf(permissions);
    }

    public boolean isProviderAccount() {
        return providerId != null;
    }
}
