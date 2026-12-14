package com.example.moviebooking;

import java.util.Locale;
import java.nio.charset.StandardCharsets;
import org.springframework.context.annotation.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.*;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import jakarta.servlet.DispatcherType;

@Configuration
class SecurityConfig {
    static String normalize(String email) { return email.strip().toLowerCase(Locale.ROOT); }

    @Bean
    BCryptPasswordEncoder encoder() { return new BCryptPasswordEncoder(); }

    @Bean
    UserDetailsService users(Accounts accounts, BCryptPasswordEncoder encoder,
            @Value("${ADMIN_EMAIL:}") String email, @Value("${ADMIN_PASSWORD:}") String password) {
        String admin = normalize(email);
        if ((!admin.isEmpty() || !password.isEmpty()) &&
            (!admin.matches("[^@\\s]+@[^@\\s]+") || password.isBlank() || password.length()<12 ||
                password.getBytes(StandardCharsets.UTF_8).length>72 || accounts.existsById(admin))) {
            throw new IllegalArgumentException("Use a dedicated admin email and a 12–72 byte admin password.");
        }
        String hash = admin.isEmpty() ? null : encoder.encode(password);
        return input -> {
            String id = normalize(input);
            if (hash != null && admin.equals(id)) {
                return User.withUsername(id).password(hash).roles("ADMIN").build();
            }
            Account account = accounts.findById(id).orElseThrow(() -> new UsernameNotFoundException("Unknown account"));
            return User.withUsername(id).password(account.passwordHash).roles("USER").build();
        };
    }

    @Bean
    SecurityFilterChain security(HttpSecurity http) throws Exception {
        http.authorizeHttpRequests(auth -> auth
            .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
            .requestMatchers(HttpMethod.GET, "/api/auth/session", "/api/movies", "/api/movies/*",
                "/api/shows","/api/shows/*/seats","/api/theatres").permitAll()
            .requestMatchers(HttpMethod.POST, "/api/auth/register","/api/auth/verify").anonymous()
            .requestMatchers("/api/bookings","/api/bookings/**").hasRole("USER")
            .requestMatchers("/api/**").hasRole("ADMIN")
            .anyRequest().permitAll())
            .requestCache(c -> c.disable())
            .exceptionHandling(e -> e.authenticationEntryPoint((req,res,ex)->res.setStatus(401)))
            .formLogin(f -> f.loginProcessingUrl("/api/auth/login").usernameParameter("email")
                .successHandler((req,res,auth)->{req.getSession().removeAttribute("pending");res.setStatus(204);})
                .failureHandler((req,res,ex)->res.setStatus(401)).permitAll())
            .logout(l -> l.logoutUrl("/api/auth/logout").invalidateHttpSession(true)
                .deleteCookies("JSESSIONID").logoutSuccessHandler((req,res,auth)->res.setStatus(204)));
        return http.build();
    }
}
