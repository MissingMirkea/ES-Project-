package ro.foodwise.config;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;
import ro.foodwise.model.AppUser;
import ro.foodwise.repository.AppUserRepository;

@Configuration
@ConditionalOnProperty(name="foodwise.demo.enabled", havingValue="true")
public class DemoUsers {
    @Bean CommandLineRunner demoAccounts(AppUserRepository users, PasswordEncoder encoder) {
        return args -> {
            for (AppUser.Role role : AppUser.Role.values()) {
                String email = switch (role) {
                    case ADMIN -> "admin@foodwise.ro";
                    case SHOP_MANAGER -> "manager@foodwise.ro";
                    case CLIENT -> "client@foodwise.ro";
                };
                if (users.findByEmail(email).isEmpty()) {
                    AppUser user = new AppUser(role.name(), email, role);
                    user.setPasswordHash(encoder.encode("FoodWise2026!"));
                    users.save(user);
                }
            }
        };
    }
}
