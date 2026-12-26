package edu.cit.camoro.peertayo.auth.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.util.UriComponentsBuilder;

/** The website page people return to after Google, with either a token or a message to show. */
@Component
public class GoogleCallbackUrl {

    @Value("${app.frontend.url}")
    private String frontendUrl;

    public String withToken(String token) {
        return build("token", token);
    }

    public String withError(String message) {
        return build("error", message);
    }

    private String build(String queryParam, String value) {
        return UriComponentsBuilder
                .fromUriString(frontendUrl.replaceAll("/+$", ""))
                .path("/auth/callback")
                .queryParam(queryParam, value)
                .build()
                .encode()
                .toUriString();
    }
}
