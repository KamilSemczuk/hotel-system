package com.example.backend_spring.config;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;

import java.io.IOException;

// Logowanie HTTP Basic: każde żądanie niesie nagłówek "Authorization: Basic base64(login:hasło)", bez sesji.
// Gość (bez logowania) przegląda pokoje i rezerwuje; panel recepcji wymaga konta.
@Configuration
public class SecurityConfig {

    public static final String RECEPTION = "RECEPTION";
    public static final String MANAGER = "MANAGER";

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                .csrf(csrf -> csrf.disable())
                .cors(Customizer.withDefaults())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/error").permitAll()
                        // Strona gościa
                        .requestMatchers(HttpMethod.GET, "/api/rooms/**", "/api/categories/**", "/api/amenities/**").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/reservations").permitAll()
                        // Panel recepcji
                        .requestMatchers("/api/reservations/**").hasAnyRole(RECEPTION, MANAGER)
                        // Tylko manager: raporty finansowe i zmiany w pokojach/kategoriach/udogodnieniach
                        .requestMatchers("/api/admin/**").hasRole(MANAGER)
                        .requestMatchers("/api/rooms/**", "/api/categories/**", "/api/amenities/**").hasRole(MANAGER)
                        .anyRequest().authenticated())
                .httpBasic(basic -> basic.authenticationEntryPoint((req, res, e) ->
                        writeError(res, HttpServletResponse.SC_UNAUTHORIZED, "Wymagane logowanie")))
                .exceptionHandling(ex -> ex.accessDeniedHandler((req, res, e) ->
                        writeError(res, HttpServletResponse.SC_FORBIDDEN, "Brak uprawnień do tej operacji")));
        return http.build();
    }

    // Konta w pamięci (hasło "haslo123", przechowywane jako hash BCrypt)
    @Bean
    public UserDetailsService users(PasswordEncoder encoder) {
        String hash = encoder.encode("haslo123");
        return new InMemoryUserDetailsManager(
                User.withUsername("recepcja").password(hash).roles(RECEPTION).build(),
                User.withUsername("manager").password(hash).roles(MANAGER).build());
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    // Ten sam format co GlobalExceptionHandler: {"error": "..."}.
    // Bez nagłówka WWW-Authenticate, więc przeglądarka nie pokazuje własnego okienka logowania.
    private static void writeError(HttpServletResponse res, int status, String message) throws IOException {
        res.setStatus(status);
        res.setContentType("application/json");
        res.setCharacterEncoding("UTF-8");
        res.getWriter().write("{\"error\":\"" + message + "\"}");
    }
}
