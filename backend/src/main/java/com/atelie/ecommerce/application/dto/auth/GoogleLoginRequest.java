package com.atelie.ecommerce.application.dto.auth;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;



/**
 * Payload enviado pelo frontend (Google Identity Services
 * via @react-oauth/google).
 * O backend utiliza o idToken para validar a identidade do usuário via OIDC.
 */
public class GoogleLoginRequest {

    /** 
     * JWT ID Token do Google (OIDC) 
     * Este token contém as informações do usuário assinadas digitalmente pelo Google.
     */
    @NotBlank(message = "Google ID token is required.")
    @JsonProperty("idToken")
    private String idToken;

    public GoogleLoginRequest() {
    }

    public GoogleLoginRequest(String idToken) {
        this.idToken = idToken;
    }

    public String getIdToken() {
        return idToken;
    }

    public void setIdToken(String idToken) {
        this.idToken = idToken;
    }

    @Override
    public String toString() {
        return "GoogleLoginRequest{hasIdToken=" + (idToken != null && !idToken.isBlank()) + "}";
    }
}

