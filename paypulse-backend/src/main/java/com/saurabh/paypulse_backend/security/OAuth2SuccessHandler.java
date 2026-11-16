package com.saurabh.paypulse_backend.security;

import com.saurabh.paypulse_backend.enums.AuthProvider;
import com.saurabh.paypulse_backend.service.AuthService.IssuedSession;
import com.saurabh.paypulse_backend.service.CookieService;
import com.saurabh.paypulse_backend.service.OAuthService;
import jakarta.servlet.http.*;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientService;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.util.Arrays;

@Component
@Profile({"google", "github"})
@RequiredArgsConstructor
public class OAuth2SuccessHandler implements AuthenticationSuccessHandler {
    private final OAuthService service;
    private final OAuth2AuthorizedClientService clients;
    private final CookieService cookies;
    private final ObjectMapper json;

    @Value("${paypulse.oauth-success-url:}")
    private String successUrl;

    private record GitHubEmail(String email, boolean primary, boolean verified, String visibility) {}

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
                                        Authentication authentication) throws IOException {
        var token = (OAuth2AuthenticationToken) authentication;
        response.setHeader("Cache-Control", "no-store");
        try {
            Object result = signIn(token);
            if (result instanceof IssuedSession session) {
                var access = cookies.attach(response, session);
                if (!successUrl.isBlank()) {
                    // This URL comes only from server configuration. Never put tokens in it.
                    response.sendRedirect(successUrl);
                    return;
                }
                result = access;
            }
            // Existing email with a new provider returns a one-time link proof, never a session.
            response.setContentType("application/json");
            response.getOutputStream().write(json.writeValueAsBytes(result));
        } catch (RuntimeException ex) {
            response.setStatus(401);
        } finally {
            var httpSession = request.getSession(false);
            if (httpSession != null) httpSession.invalidate();
            clients.removeAuthorizedClient(token.getAuthorizedClientRegistrationId(), token.getName());
        }
    }

    private Object signIn(OAuth2AuthenticationToken token) {
        String provider = token.getAuthorizedClientRegistrationId();
        var user = token.getPrincipal();
        if ("google".equals(provider) && Boolean.TRUE.equals(user.getAttribute("email_verified"))) {
            return service.signIn(AuthProvider.GOOGLE, user.getAttribute("sub"), user.getAttribute("email"));
        }
        if (!"github".equals(provider)) throw new IllegalArgumentException("Invalid provider");
        OAuth2AuthorizedClient client = clients.loadAuthorizedClient(provider, token.getName());
        var addresses = RestClient.create().get()
                .uri("https://api.github.com/user/emails")
                .headers(h -> h.setBearerAuth(client.getAccessToken().getTokenValue()))
                .retrieve()
                .body(GitHubEmail[].class);
        if (addresses == null) throw new IllegalArgumentException("No email");
        String email = Arrays.stream(addresses)
                .filter(e -> e.primary() && e.verified())
                .findFirst().orElseThrow().email();
        return service.signIn(AuthProvider.GITHUB, token.getName(), email);
    }
}
