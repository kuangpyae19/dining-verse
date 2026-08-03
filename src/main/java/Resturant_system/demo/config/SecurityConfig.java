package Resturant_system.demo.config;

import Resturant_system.demo.security.CustomUserDetailsService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;

import java.util.List;

@Configuration
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public AuthenticationManager authenticationManager(
            CustomUserDetailsService userDetailsService,
            PasswordEncoder passwordEncoder
    ) {
        DaoAuthenticationProvider provider =
                new DaoAuthenticationProvider(userDetailsService);

        provider.setPasswordEncoder(passwordEncoder);

        return new ProviderManager(List.of(provider));
    }

    @Bean
    public SecurityContextRepository securityContextRepository() {
        return new HttpSessionSecurityContextRepository();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            SecurityContextRepository securityContextRepository
    ) throws Exception {

        http
                // Simplifies the first school-project version.
                // Re-enable CSRF protection before production deployment.
                .csrf(csrf -> csrf.disable())

                .securityContext(context ->
                        context.securityContextRepository(
                                securityContextRepository
                        )
                )

                .authorizeHttpRequests(authorize -> authorize

                        // Public login files
                        .requestMatchers(
                                "/",
                                "/health",
                                "/index.html",
                                "/style.css",
                                "/script.js",
                                "/background.svg",
                                "/dashboard.css",
                                "/favicon.ico",
                                "/error",
                                "/api/auth/login"
                        ).permitAll()

                        // Role-protected pages
                        .requestMatchers("/waiter.html")
                        .hasRole("WAITER")

                        .requestMatchers("/cashier.html")
                        .hasRole("CASHIER")

                        .requestMatchers("/kitchen.html")
                        .hasRole("KITCHEN")

                        .requestMatchers("/manager.html")
                        .hasRole("MANAGER")

                        .requestMatchers("/api/auth/logout")
                        .authenticated()

                        .requestMatchers("/api/waiter/**")
                        .hasRole("WAITER")

                        .requestMatchers("/api/kitchen/**")
                        .hasRole("KITCHEN")

                        .requestMatchers("/api/cashier/**")
                        .hasRole("CASHIER")

                        .requestMatchers("/api/manager/**")
                        .hasRole("MANAGER")

                        .requestMatchers("/api/cashier/reservations/**", "/api/cashier/tables/**")
                        .hasRole("CASHIER")

                        .requestMatchers("/api/waiter/reservations/**", "/api/waiter/tables/**")
                        .hasRole("WAITER")

                        // All other requests require login
                        .anyRequest()
                        .authenticated()
                )

                // We are using our own JSON login endpoint.
                .formLogin(form -> form.disable())
                .httpBasic(basic -> basic.disable())
                .logout(logout -> logout.disable());

        return http.build();
    }
}
