package com.cartify.configuration;

import com.cartify.repositories.AccountRepository;
import com.cartify.security.JwtTokens;
import com.cartify.security.SensitiveRateLimit;
import java.time.Clock;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.web.authentication.AnonymousAuthenticationFilter;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import java.util.UUID;
import org.springframework.context.annotation.*;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {
    @Bean PasswordEncoder passwordEncoder() { return new BCryptPasswordEncoder(); }

    @Bean
    SecurityFilterChain web(HttpSecurity http, JwtTokens tokens, AccountRepository accounts, @Value("${cartify.auth-limit:20}") int authLimit) throws Exception {
        return http.csrf(csrf -> csrf.disable())
                .addFilterBefore(new SensitiveRateLimit(Clock.systemUTC(), authLimit), AnonymousAuthenticationFilter.class)
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .headers(h -> h.contentSecurityPolicy(c -> c.policyDirectives(
                        "default-src 'self'; script-src 'self' 'unsafe-inline' https://checkout.razorpay.com; connect-src 'self' https://api.razorpay.com https://checkout.razorpay.com; frame-src https://api.razorpay.com https://checkout.razorpay.com; style-src 'self' 'unsafe-inline' https://fonts.googleapis.com; "
                        + "font-src 'self' https://fonts.gstatic.com; img-src 'self' https: http: data:; object-src 'none'; base-uri 'none'")))
                .authorizeHttpRequests(a -> a
                        .requestMatchers(HttpMethod.POST, "/api/auth/register", "/api/auth/login", "/api/payments/webhook").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/health", "/api/categories",
                                "/api/payments/options", "/api/products", "/api/products/{id}", "/api/reviews/product/{id}").permitAll()
                        .requestMatchers("/api/**").authenticated()
                        .anyRequest().permitAll())
                .exceptionHandling(e -> e.authenticationEntryPoint((req, res, ex) -> write(res, 401, "Authentication required"))
                        .accessDeniedHandler((req, res, ex) -> write(res, 403, "Access denied")))
                .oauth2ResourceServer(o -> o.authenticationEntryPoint((req, res, ex) -> write(res, 401, "Invalid or expired token"))
                        .jwt(j -> j.decoder(tokens.decoder()).jwtAuthenticationConverter(jwt -> {
                            UUID id;
                            try {
                                id = UUID.fromString(jwt.getSubject());
                            } catch (IllegalArgumentException | NullPointerException error) {
                                throw new OAuth2AuthenticationException("invalid_token");
                            }
                            var account = accounts.findById(id)
                                    .orElseThrow(() -> new OAuth2AuthenticationException("invalid_token"));
                            return UsernamePasswordAuthenticationToken.authenticated(id, null,
                                    List.of(new SimpleGrantedAuthority(account.role.equals("admin") ? "ROLE_ADMIN" : "ROLE_CUSTOMER")));
                        })))
                .build();
    }

    private static void write(HttpServletResponse response, int status, String message) throws IOException {
        response.setStatus(status);
        response.setContentType("application/json");
        response.getWriter().write("{\"message\":\"" + message + "\"}");
    }
}
