package pl.edu.agh.pkb.security;

import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import pl.edu.agh.pkb.model.auth.Permission;
import pl.edu.agh.pkb.model.auth.Role;
import pl.edu.agh.pkb.model.auth.User;
import pl.edu.agh.pkb.model.catalog.ServiceProvider;
import pl.edu.agh.pkb.repository.RoleRepository;
import pl.edu.agh.pkb.repository.ServiceProviderRepository;
import pl.edu.agh.pkb.repository.UserRepository;

import java.util.Set;

/**
 * Creates the default roles and demo accounts when the role table is empty.
 * Runs after {@code SampleDataConfiguration} (which creates the providers).
 */
@Component
@Order(2)
public class SecuritySeedRunner implements CommandLineRunner {

    public static final String ROLE_OFFICE = "OFFICE";
    public static final String ROLE_ACCOUNTING = "ACCOUNTING";
    public static final String ROLE_PROVIDER = "PROVIDER";
    public static final String ROLE_ADMIN = "ADMIN";

    /** Demo password shared by all seeded accounts (demo data only). */
    public static final String DEMO_PASSWORD = "demo123";

    private final RoleRepository roleRepository;
    private final UserRepository userRepository;
    private final ServiceProviderRepository providerRepository;

    public SecuritySeedRunner(
            RoleRepository roleRepository,
            UserRepository userRepository,
            ServiceProviderRepository providerRepository) {
        this.roleRepository = roleRepository;
        this.userRepository = userRepository;
        this.providerRepository = providerRepository;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (roleRepository.count() > 0) {
            return;
        }

        Role office = roleRepository.save(new Role(ROLE_OFFICE,
                Set.of(Permission.VIEW_ALL_ORDERS, Permission.EDIT_ALL_ORDERS)));
        Role accounting = roleRepository.save(new Role(ROLE_ACCOUNTING,
                Set.of(Permission.VIEW_ALL_ORDERS, Permission.MANAGE_PAYMENTS)));
        Role provider = roleRepository.save(new Role(ROLE_PROVIDER,
                Set.of(Permission.VIEW_PROVIDER_ORDERS)));
        Role admin = roleRepository.save(new Role(ROLE_ADMIN,
                Set.of(Permission.ADMIN_FULL_ACCESS)));

        createUser("biuro", office, null);
        createUser("ksiegowosc", accounting, null);
        createUser("admin", admin, null);

        createProviderUser("hotel", provider, "Hotel/Statek");
        createProviderUser("restauracja", provider, "Restauracja");
        createProviderUser("lokalne", provider, "Lokalne firmy");
    }

    private void createProviderUser(String username, Role role, String providerName) {
        providerRepository.findByNameIgnoreCase(providerName)
                .ifPresent(provider -> createUser(username, role, provider));
    }

    private void createUser(String username, Role role, ServiceProvider provider) {
        userRepository.save(new User(username, PasswordHasher.hash(DEMO_PASSWORD), role, provider));
    }
}
