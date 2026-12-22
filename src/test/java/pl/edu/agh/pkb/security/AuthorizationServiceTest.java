package pl.edu.agh.pkb.security;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import pl.edu.agh.pkb.model.auth.Permission;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class AuthorizationServiceTest {

    private CurrentUserContext context;
    private AuthorizationService authorization;

    @BeforeEach
    void setUp() {
        context = new CurrentUserContext();
        authorization = new AuthorizationService(context);
    }

    private static AuthenticatedUser user(String name, Permission... permissions) {
        return new AuthenticatedUser(1L, name, "ROLE", Set.of(permissions), null, null);
    }

    @Test
    void requireFailsWhenNobodyIsLoggedIn() {
        assertThrows(NotAuthenticatedException.class,
                () -> authorization.require(Permission.VIEW_ALL_ORDERS));
        assertThrows(NotAuthenticatedException.class, authorization::requireAuthenticated);
        assertFalse(authorization.hasPermission(Permission.VIEW_ALL_ORDERS));
    }

    @Test
    void requireReturnsTheUserWhenPermissionIsGranted() {
        AuthenticatedUser office = user("biuro", Permission.VIEW_ALL_ORDERS, Permission.EDIT_ALL_ORDERS);
        context.set(office);

        assertSame(office, authorization.require(Permission.EDIT_ALL_ORDERS));
        assertTrue(authorization.hasPermission(Permission.VIEW_ALL_ORDERS));
    }

    @Test
    void requireDeniesMissingPermissionAndNamesIt() {
        context.set(user("ksiegowosc", Permission.VIEW_ALL_ORDERS));

        AccessDeniedException e = assertThrows(AccessDeniedException.class,
                () -> authorization.require(Permission.EDIT_ALL_ORDERS));

        assertTrue(e.getMessage().contains("EDIT_ALL_ORDERS"));
        assertTrue(e.getMessage().contains("ksiegowosc"));
    }

    @Test
    void adminPermissionImpliesEveryPermission() {
        context.set(user("admin", Permission.ADMIN_FULL_ACCESS));

        for (Permission permission : Permission.values()) {
            assertTrue(authorization.hasPermission(permission), permission.name());
            assertDoesNotThrow(() -> authorization.require(permission));
        }
    }

    @Test
    void clearingTheContextLogsTheUserOut() {
        context.set(user("biuro", Permission.VIEW_ALL_ORDERS));
        context.clear();

        assertThrows(NotAuthenticatedException.class,
                () -> authorization.require(Permission.VIEW_ALL_ORDERS));
    }
}
