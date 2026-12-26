package edu.cit.camoro.peertayo.auth.security;

import edu.cit.camoro.peertayo.auth.oauth2.GoogleOAuth2Service;
import edu.cit.camoro.peertayo.auth.token.AuthResponse;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.security.web.authentication.SimpleUrlAuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
@RequiredArgsConstructor
public class OAuth2LoginSuccessHandler extends SimpleUrlAuthenticationSuccessHandler {

    private final GoogleOAuth2Service googleOAuth2Service;
    private final GoogleCallbackUrl callbackUrl;

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
            Authentication authentication) throws IOException, ServletException {
        Object principal = authentication.getPrincipal();
        if (!(principal instanceof OAuth2User oAuth2User)) {
            response.sendRedirect(callbackUrl.withError("Google sign-in didn't finish. Please try again."));
            return;
        }

        try {
            AuthResponse authResponse = googleOAuth2Service.authenticate(oAuth2User);
            response.sendRedirect(callbackUrl.withToken(authResponse.getToken()));
        } catch (IllegalArgumentException ex) {
            response.sendRedirect(callbackUrl.withError(ex.getMessage()));
        }
    }
}
