package edu.cit.camoro.peertayo.auth.oauth2;

import com.google.api.client.googleapis.auth.oauth2.GoogleIdToken;
import com.google.api.client.googleapis.auth.oauth2.GoogleIdTokenVerifier;
import com.google.api.client.http.javanet.NetHttpTransport;
import com.google.api.client.json.gson.GsonFactory;
import edu.cit.camoro.peertayo.auth.entity.ERole;
import edu.cit.camoro.peertayo.auth.entity.Role;
import edu.cit.camoro.peertayo.auth.entity.User;
import edu.cit.camoro.peertayo.auth.repository.RoleRepository;
import edu.cit.camoro.peertayo.auth.repository.UserRepository;
import edu.cit.camoro.peertayo.auth.shared.AuthResponseBuilder;
import edu.cit.camoro.peertayo.auth.token.AuthResponse;
import edu.cit.camoro.peertayo.shared.exception.BusinessRuleException;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.security.GeneralSecurityException;
import java.util.Collections;

@Service
@RequiredArgsConstructor
public class GoogleOAuth2Service {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final AuthResponseBuilder authResponseBuilder;

    @Value("${spring.security.oauth2.client.registration.google.client-id}")
    private String googleClientId;

    /**
     * Authenticates a user from a Spring Security OAuth2User (Web Flow).
     */
    @Transactional
    public AuthResponse authenticate(OAuth2User oAuth2User) {
        String email = oAuth2User.getAttribute("email");
        String firstName = oAuth2User.getAttribute("given_name");
        String lastName = oAuth2User.getAttribute("family_name");
        return processAuthentication(email, firstName, lastName);
    }

    /**
     * Authenticates a user from a Google ID Token (Mobile Flow).
     */
    @Transactional
    public AuthResponse authenticateWithIdToken(String idToken) {
        var verifier = new GoogleIdTokenVerifier.Builder(new NetHttpTransport(), new GsonFactory())
                .setAudience(Collections.singletonList(googleClientId))
                .build();

        GoogleIdToken token;
        try {
            token = verifier.verify(idToken);
        } catch (GeneralSecurityException | IllegalArgumentException e) {
            token = null; // not a real Google token
        } catch (IOException e) {
            throw new BusinessRuleException("AUTH-005", "We couldn't reach Google. Please try again.");
        }
        if (token == null) {
            throw new BusinessRuleException("AUTH-005", "Google sign-in didn't work. Please try again.");
        }

        GoogleIdToken.Payload payload = token.getPayload();
        return processAuthentication(
                payload.getEmail(),
                (String) payload.get("given_name"),
                (String) payload.get("family_name"));
    }

    private AuthResponse processAuthentication(String email, String firstName, String lastName) {
        if (email == null) {
            throw new IllegalArgumentException("Email not found in Google attributes");
        }

        User user = userRepository.findByEmail(email).map(existing -> {
            boolean changed = false;
            if (!"GOOGLE".equalsIgnoreCase(existing.getProvider())) {
                existing.setProvider("GOOGLE");
                changed = true;
            }
            if ((existing.getFirstName() == null || existing.getFirstName().isBlank()) && firstName != null) {
                existing.setFirstName(firstName);
                changed = true;
            }
            if ((existing.getLastName() == null || existing.getLastName().isBlank()) && lastName != null) {
                existing.setLastName(lastName);
                changed = true;
            }
            return changed ? userRepository.save(existing) : existing;
        }).orElseGet(() -> {
            Role respondentRole = roleRepository.findByName(ERole.RESPONDENT)
                    .orElseGet(() -> roleRepository.save(new Role(null, ERole.RESPONDENT)));

            User newUser = User.builder()
                    .firstName(firstName != null ? firstName : "")
                    .lastName(lastName != null ? lastName : "")
                    .email(email)
                    .provider("GOOGLE")
                    .build();
            newUser.getRoles().add(respondentRole);
            return userRepository.save(newUser);
        });

        return authResponseBuilder.buildForUser(user);
    }
}
