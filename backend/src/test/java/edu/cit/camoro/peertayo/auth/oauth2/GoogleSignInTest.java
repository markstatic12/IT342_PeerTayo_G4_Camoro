package edu.cit.camoro.peertayo.auth.oauth2;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DisplayName("Google sign-in")
class GoogleSignInTest {

    @Autowired MockMvc mockMvc;

    @Test
    @DisplayName("behind a proxy, Google gets the https return address")
    void httpsReturnAddress() throws Exception {
        mockMvc.perform(get("/oauth2/authorization/google")
                        .header("X-Forwarded-Proto", "https")
                        .header("X-Forwarded-Host", "peertayo.example.com"))
                .andExpect(status().is3xxRedirection())
                .andExpect(header().string("Location",
                        containsString("redirect_uri=https://peertayo.example.com/login/oauth2/code/google")));
    }

    @Test
    @DisplayName("cancelling returns to the website with a message")
    void cancelReturnsToWebsite() throws Exception {
        String location = failWith("access_denied");
        org.junit.jupiter.api.Assertions.assertEquals(
                "http://localhost:5173/auth/callback?error=You cancelled signing in with Google.", location);
    }

    @Test
    @DisplayName("any other failure returns to the website too")
    void failureReturnsToWebsite() throws Exception {
        String location = failWith("server_error");
        org.junit.jupiter.api.Assertions.assertEquals(
                "http://localhost:5173/auth/callback?error=Google sign-in didn't finish. Please try again.", location);
    }

    @Test
    @DisplayName("a made-up token from the app is refused, not a server error")
    void badAppToken() throws Exception {
        mockMvc.perform(post("/api/v1/auth/google")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"idToken\":\"abc\"}"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.error.code").value("AUTH-005"))
                .andExpect(jsonPath("$.error.message", startsWith("Google sign-in didn't work")));
    }

    /** Starts sign-in, then comes back from Google with an error. Returns where the person ends up. */
    private String failWith(String error) throws Exception {
        MockHttpSession session = new MockHttpSession();
        String toGoogle = mockMvc.perform(get("/oauth2/authorization/google").session(session))
                .andReturn().getResponse().getRedirectedUrl();
        String state = URLDecoder.decode(UriComponentsBuilder.fromUriString(toGoogle).build()
                .getQueryParams().getFirst("state"), StandardCharsets.UTF_8);
        String back = mockMvc.perform(get("/login/oauth2/code/google").session(session)
                        .param("error", error).param("state", state))
                .andExpect(status().is3xxRedirection())
                .andReturn().getResponse().getRedirectedUrl();
        return URLDecoder.decode(back, StandardCharsets.UTF_8);
    }
}
