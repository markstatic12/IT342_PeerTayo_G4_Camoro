package edu.cit.camoro.peertayo.auth.security;

import edu.cit.camoro.peertayo.auth.oauth2.GoogleOAuth2Service;
import edu.cit.camoro.peertayo.auth.token.AuthResponse;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.security.web.authentication.SimpleUrlAuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;
import org.springframework.web.util.UriComponentsBuilder;

@Component
@RequiredArgsConstructor
public class OAuth2LoginSuccessHandler extends SimpleUrlAuthenticationSuccessHandler {

    private final GoogleOAuth2Service googleOAuth2Service;

    @Value("${app.frontend.url}")
    private String frontendUrl;

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
            Authentication authentication) throws IOException, ServletException {
        Object principal = authentication.getPrincipal();
        if (!(principal instanceof OAuth2User oAuth2User)) {
            response.sendRedirect(callbackUrl("error", "oauth2_principal_invalid"));
            return;
        }

        try {
            AuthResponse authResponse = googleOAuth2Service.authenticate(oAuth2User);
            response.sendRedirect(callbackUrl("token", authResponse.getToken()));
        } catch (IllegalArgumentException ex) {
            response.sendRedirect(callbackUrl("error", ex.getMessage()));
        }
    }

    private String callbackUrl(String queryParam, String value) {
        return UriComponentsBuilder
                .fromUriString(normalizedFrontendUrl())
                .path("/auth/callback")
                .queryParam(queryParam, value)
                .build()
                .encode()
                .toUriString();
    }

    private String normalizedFrontendUrl() {
        return frontendUrl.replaceAll("/+$", "");
    }
}
