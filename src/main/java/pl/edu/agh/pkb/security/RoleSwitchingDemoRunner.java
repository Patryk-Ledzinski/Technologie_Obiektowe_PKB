package pl.edu.agh.pkb.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import pl.edu.agh.pkb.presentation.ContractSummaryView;

import java.util.List;
import java.util.function.Supplier;

/**
 * Console demonstration of M2 roles: logs in as the office, accounting and provider
 * accounts and shows what each of them may and may not do. Read-only: it does not
 * modify any data.
 */
@Component
@Order(4)
public class RoleSwitchingDemoRunner implements CommandLineRunner {

    private final AuthService authService;
    private final SecuredOrderService orders;
    private final boolean enabled;

    public RoleSwitchingDemoRunner(
            AuthService authService,
            SecuredOrderService orders,
            @Value("${pkb.security.demo.enabled:true}") boolean enabled) {
        this.authService = authService;
        this.orders = orders;
        this.enabled = enabled;
    }

    @Override
    public void run(String... args) {
        if (!enabled) {
            return;
        }

        System.out.println("=== DEMONSTRACJA RÓL I UPRAWNIEŃ (M2) ===");

        authService.login("biuro", SecuritySeedRunner.DEMO_PASSWORD);
        announce();
        attempt("podgląd wszystkich zamówień", () -> countOrders(orders.viewAllOrders()));
        attempt("edycja zamówienia (anulowanie nieistniejącej umowy id=-1)", () -> {
            try {
                orders.cancelOrder(-1L);
            } catch (java.util.NoSuchElementException e) {
                return "dozwolone (umowa nie istnieje, ale uprawnienie jest)";
            }
            return "wykonano";
        });

        authService.switchUser("ksiegowosc");
        announce();
        attempt("podgląd wszystkich zamówień", () -> countOrders(orders.viewAllOrders()));
        attempt("widok księgowości", () -> orders.viewAccountingSummaries().size() + " umów w rozliczeniu");
        attempt("edycja zamówienia (anulowanie umowy id=1)", () -> {
            orders.cancelOrder(1L);
            return "wykonano";
        });

        for (String providerUser : List.of("hotel", "lokalne")) {
            authService.switchUser(providerUser);
            announce();
            attempt("własne zamówienia dostawcy", () -> "\n" + orders.renderMyProviderReport().stripTrailing());
            attempt("podgląd wszystkich zamówień klientów", () -> countOrders(orders.viewAllOrders()));
        }

        authService.logout();
        attempt("operacja bez zalogowanego użytkownika", () -> countOrders(orders.viewAllOrders()));
        System.out.println("=== KONIEC DEMONSTRACJI RÓL ===\n");
    }

    private void announce() {
        AuthenticatedUser user = authService.getCurrentUser().orElseThrow();
        System.out.println("\n>> Zalogowany: " + user.username() + " (rola: " + user.roleName()
                + (user.providerName() != null ? ", dostawca: " + user.providerName() : "") + ")");
    }

    private void attempt(String action, Supplier<String> operation) {
        try {
            System.out.println("   [OK]     " + action + " -> " + operation.get());
        } catch (AccessDeniedException | NotAuthenticatedException e) {
            System.out.println("   [ODMOWA] " + action + " -> " + e.getMessage());
        }
    }

    private static String countOrders(List<ContractSummaryView> views) {
        return views.size() + " umów";
    }
}
