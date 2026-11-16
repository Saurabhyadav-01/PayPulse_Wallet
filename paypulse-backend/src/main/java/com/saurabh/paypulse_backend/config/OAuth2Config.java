package com.saurabh.paypulse_backend.config;

import com.saurabh.paypulse_backend.security.OAuth2SuccessHandler;
import org.springframework.context.annotation.*;
import org.springframework.core.annotation.Order;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@Profile({"google", "github"})
public class OAuth2Config {
    @Bean
    @Order(1)
    SecurityFilterChain providers(HttpSecurity http, OAuth2SuccessHandler handler) throws Exception {
        return http.securityMatcher("/oauth2/**", "/login/oauth2/**")
                .authorizeHttpRequests(a -> a.anyRequest().permitAll())
                .oauth2Login(login -> login.successHandler(handler)
                        .failureHandler((req, res, error) -> {
                            var session = req.getSession(false);
                            if (session != null) session.invalidate();
                            res.setStatus(401);
                        }))
                .build();
    }
}
