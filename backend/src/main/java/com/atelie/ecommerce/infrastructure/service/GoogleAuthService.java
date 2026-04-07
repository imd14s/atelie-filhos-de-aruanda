package com.atelie.ecommerce.infrastructure.service;

import com.atelie.ecommerce.domain.auth.dto.GoogleUserInfo;
import com.google.api.client.googleapis.auth.oauth2.GoogleIdToken;
import com.google.api.client.googleapis.auth.oauth2.GoogleIdTokenVerifier;
import com.google.api.client.http.javanet.NetHttpTransport;
import com.google.api.client.json.JsonFactory;
import com.google.api.client.json.gson.GsonFactory;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.Collections;

@Service
@Slf4j
public class GoogleAuthService {

    private final GoogleIdTokenVerifier verifier;
    private final String clientId;

    public GoogleAuthService(
            @Value("${app.security.google.client-id:}") String clientId) {
        this.clientId = clientId;
        NetHttpTransport transport = new NetHttpTransport();
        JsonFactory jsonFactory = GsonFactory.getDefaultInstance();
        this.verifier = new GoogleIdTokenVerifier.Builder(transport, jsonFactory)
                .setAudience(Collections.singletonList(clientId))
                .build();
    }

    public GoogleUserInfo validateIdToken(String idTokenString) {
        if (clientId == null || clientId.isBlank()) {
            log.warn("[GoogleAuthService] GOOGLE_CLIENT_ID not configured. Token validation skipped (development mode).");
            throw new IllegalStateException("Google OAuth is not properly configured. Please set GOOGLE_CLIENT_ID.");
        }

        try {
            GoogleIdToken idToken = verifier.verify(idTokenString);
            if (idToken == null) {
                log.warn("[GoogleAuthService] Invalid Google ID token");
                throw new IllegalArgumentException("Invalid Google ID token.");
            }

            GoogleIdToken.Payload payload = idToken.getPayload();

            String googleId = payload.getSubject();
            String email = payload.getEmail();
            boolean emailVerified = Boolean.TRUE.equals(payload.getEmailVerified());
            String name = (String) payload.get("name");
            String picture = (String) payload.get("picture");

            if (!emailVerified) {
                log.warn("[GoogleAuthService] Google email not verified for googleId={}", googleId);
                throw new IllegalArgumentException("Google email is not verified.");
            }

            log.info("[GoogleAuthService] Google ID token validated successfully for email={}", email);

            return new GoogleUserInfo(googleId, email, name, picture, emailVerified);

        } catch (IllegalArgumentException e) {
            throw e;
        } catch (Exception e) {
            log.error("[GoogleAuthService] Failed to validate Google ID token: {}", e.getMessage());
            throw new IllegalArgumentException("Failed to validate Google ID token.", e);
        }
    }
}
