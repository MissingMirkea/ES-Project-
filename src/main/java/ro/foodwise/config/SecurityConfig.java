package ro.foodwise.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.*;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import ro.foodwise.repository.AppUserRepository;

@Configuration
public class SecurityConfig {
    @Bean PasswordEncoder passwordEncoder() { return new BCryptPasswordEncoder(); }

    @Bean UserDetailsService users(AppUserRepository users) {
        return email -> users.findByEmail(email)
                .filter(user -> user.getPasswordHash() != null)
                .map(user -> User.withUsername(user.getEmail()).password(user.getPasswordHash())
                        .roles(user.getRole().name()).build())
                .orElseThrow(() -> new UsernameNotFoundException("Unknown account"));
    }

    @Bean SecurityFilterChain security(HttpSecurity http) throws Exception {
        // CSRF also protects JSON writes. API clients first obtain a token from /api/session.
        return http.authorizeHttpRequests(auth -> auth
                .requestMatchers("/", "/compare", "/planner", "/bags/**", "/style.css", "/rescue.css", "/rescue.js", "/images/**", "/login", "/error").permitAll()
                .requestMatchers(HttpMethod.POST, "/basket").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/products/**", "/api/offers/**", "/api/rescue/offers/**", "/api/stores", "/api/basket").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/rescue/offers").hasAnyRole("ADMIN", "SHOP_MANAGER")
                .requestMatchers("/api/products/**").hasRole("ADMIN")
                .requestMatchers("/api/offers/**", "/manage").hasAnyRole("ADMIN", "SHOP_MANAGER")
                .requestMatchers("/api/database/**").hasRole("ADMIN")
                .anyRequest().authenticated())
                .formLogin(login -> login.loginPage("/login").defaultSuccessUrl("/", false).permitAll())
                .httpBasic(Customizer.withDefaults())
                .logout(logout -> logout.logoutSuccessUrl("/"))
                .build();
    }
}
