package com.atelie.ecommerce.infrastructure.service;

import java.util.Collections;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.atelie.ecommerce.domain.auth.dto.GoogleUserInfo;
import com.google.api.client.googleapis.auth.oauth2.GoogleIdToken;
import com.google.api.client.googleapis.auth.oauth2.GoogleIdTokenVerifier;
import com.google.api.client.http.javanet.NetHttpTransport;
import com.google.api.client.json.JsonFactory;
import com.google.api.client.json.gson.GsonFactory;

import lombok.extern.slf4j.Slf4j;

@Service
@Slf4j
public class GoogleAuthService {

    private final GoogleIdTokenVerifier verifier;
    private final String clientId;

    public GoogleAuthService(
            @Value("${app.security.google.client-id}") String clientId) {
        this.clientId = clientId;
        log.info("[GoogleAuthService] Initializing with Client ID: {}...", 
            (clientId != null && clientId.length() > 10) ? clientId.substring(0, 10) : "NULL");
        NetHttpTransport transport = new NetHttpTransport();
        JsonFactory jsonFactory = GsonFactory.getDefaultInstance();
        this.verifier = new GoogleIdTokenVerifier.Builder(transport, jsonFactory)
                .setAudience(Collections.singletonList(clientId))
                .build();
    }

    public GoogleUserInfo validateIdToken(String idTokenString) {
        if (clientId == null || clientId.isBlank()) {
            log.error("[GoogleAuthService] GOOGLE_CLIENT_ID is EMPTY or NULL!");
            throw new IllegalStateException("Google OAuth is not properly configured. Please set GOOGLE_CLIENT_ID.");
        }

        try {
            // Log do formato do token (sem expor o segredo)
            if (idTokenString != null && idTokenString.contains(".")) {
                log.debug("[GoogleAuthService] Received token starting with: {}... (length: {})", 
                    idTokenString.substring(0, 15), idTokenString.length());
            } else {
                log.warn("[GoogleAuthService] Received malformed token (no dots found)");
            }

            GoogleIdToken idToken = verifier.verify(idTokenString);
            if (idToken == null) {
                log.warn("[GoogleAuthService] Verifier returned NULL for token. This usually means mismatch in audience (Client ID) or expired token.");
                throw new IllegalArgumentException("Invalid Google ID token.");
            }
            
            // ... resto do código igual ...
            GoogleIdToken.Payload payload = idToken.getPayload();
            // ... (mantendo o resto conforme original)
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
            log.error("[GoogleAuthService] Exception during token verification: {} - Type: {}", 
                e.getMessage(), e.getClass().getName());
            throw new IllegalArgumentException("Failed to validate Google ID token.", e);
        }
    }
}
