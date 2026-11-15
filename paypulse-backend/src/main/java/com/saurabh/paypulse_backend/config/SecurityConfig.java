package com.saurabh.paypulse_backend.config;

import com.saurabh.paypulse_backend.repository.MerchantKeyRepository;
import com.saurabh.paypulse_backend.security.*;

import jakarta.servlet.DispatcherType;

import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.crypto.password.PasswordEncoder;

import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;

import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AnonymousAuthenticationFilter;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;

import org.springframework.web.cors.*;

@Configuration
public class SecurityConfig {

    @Bean
    AuthenticationManager authenticationManager(
            CustomUserDetailsService users,
            PasswordEncoder encoder) {

        var provider = new DaoAuthenticationProvider(users);
        provider.setPasswordEncoder(encoder);

        return new ProviderManager(provider);
    }

    @Bean
    UrlBasedCorsConfigurationSource corsConfigurationSource(
            @Value("${paypulse.frontend-origin}") String origin) {

        var cors = new CorsConfiguration();

        cors.setAllowedOrigins(List.of(origin));

        cors.setAllowedMethods(List.of(
                "GET",
                "POST",
                "PUT",
                "PATCH",
                "DELETE",
                "OPTIONS"
        ));

        cors.setAllowedHeaders(List.of(
                "Authorization",
                "Content-Type",
                "X-CSRF-TOKEN",
                "Idempotency-Key",
                "Accept"
        ));

        cors.setAllowCredentials(true);

        var source = new UrlBasedCorsConfigurationSource();

        source.registerCorsConfiguration("/api/v1/**", cors);

        return source;
    }

    private HttpSecurity stateless(HttpSecurity http) {

        return http
                .requestCache(c -> c.disable())
                .sessionManagement(c -> c.sessionCreationPolicy(
                        SessionCreationPolicy.STATELESS))
                .formLogin(c -> c.disable())
                .httpBasic(c -> c.disable())
                .logout(c -> c.disable());
    }

    // Merchant server-to-server authentication

    @Bean
    @Order(2)
    SecurityFilterChain merchantApi(
            HttpSecurity http,
            MerchantKeyRepository keys) throws Exception {

        return stateless(
                http.securityMatcher(
                        "/api/v1/orders",
                        "/api/v1/orders/**",
                        "/api/v1/payments/**",
                        "/api/v1/refunds/**"
                ))

                .csrf(c -> c.disable())

                .addFilterBefore(
                        new MerchantKeyFilter(keys),
                        AnonymousAuthenticationFilter.class
                )

                .authorizeHttpRequests(a -> a
                        .anyRequest()
                        .hasAuthority("MERCHANT_KEY")
                )

                .build();
    }

    // Browser authentication and refresh token cookies

    @Bean
    @Order(3)
    SecurityFilterChain browserAuth(
            HttpSecurity http,
            UrlBasedCorsConfigurationSource cors,
            @Value("${paypulse.cookie-secure}") boolean secure)
            throws Exception {

        var csrf = new CookieCsrfTokenRepository();

        csrf.setHeaderName("X-CSRF-TOKEN");
        csrf.setCookieName("PP_CSRF");

        csrf.setCookieCustomizer(c -> c
                .path("/api/v1/auth")
                .secure(secure)
                .httpOnly(true)
                .sameSite("Lax")
        );

        return stateless(
                http.securityMatcher(
                        "/api/v1/auth/csrf",
                        "/api/v1/auth/login",
                        "/api/v1/auth/refresh",
                        "/api/v1/auth/logout"
                ))

                .cors(c -> c.configurationSource(cors))

                .csrf(c -> c.csrfTokenRepository(csrf))

                .exceptionHandling(ex -> ex
                        .accessDeniedHandler(
                                (req, res, denied) -> res.setStatus(403)
                        )
                )

                .authorizeHttpRequests(a -> a
                        .anyRequest()
                        .permitAll()
                )

                .build();
    }

    // JWT-based user API authentication

    @Bean
    @Order(4)
    SecurityFilterChain api(
            HttpSecurity http,
            JwtService jwt,
            SessionLookup sessions,
            UrlBasedCorsConfigurationSource cors)
            throws Exception {

        return stateless(http)

                .cors(c -> c.configurationSource(cors))

                .csrf(c -> c.disable())

                .exceptionHandling(ex -> ex

                        .accessDeniedHandler(
                                (req, res, denied) ->
                                        res.setStatus(403)
                        )

                        .authenticationEntryPoint(
                                (req, res, failure) -> {
                                    res.setHeader(
                                            "WWW-Authenticate",
                                            "Bearer"
                                    );

                                    res.setStatus(401);
                                }
                        )
                )

                .addFilterBefore(
                        new JwtAuthenticationFilter(jwt, sessions),
                        UsernamePasswordAuthenticationFilter.class
                )

                .authorizeHttpRequests(a -> a

                        .dispatcherTypeMatchers(DispatcherType.ERROR)
                        .permitAll()

                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/v1/auth/register",
                                "/api/v1/accounts/register"
                        )
                        .permitAll()

                        .requestMatchers(
                                HttpMethod.GET,
                                "/swagger-ui.html",
                                "/swagger-ui/**",
                                "/v3/api-docs",
                                "/v3/api-docs/**",
                                "/v3/api-docs.yaml",
                                "/actuator/health"
                        )
                        .permitAll()

                        .requestMatchers("/api/v1/admin/**")
                        .hasRole("ADMIN")

                        .requestMatchers("/api/v1/merchant/**")
                        .hasRole("MERCHANT")

                        .requestMatchers("/api/v1/**")
                        .hasRole("CUSTOMER")

                        .anyRequest()
                        .denyAll()
                )

                .build();
    }
}