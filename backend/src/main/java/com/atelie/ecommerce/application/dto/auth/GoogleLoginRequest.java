package com.atelie.ecommerce.application.dto.auth;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Payload enviado pelo frontend (popup OAuth via @react-oauth/google).
 * O frontend autentica via Google, busca o userInfo e envia os dados
 * para o backend. O accessToken é validado server-side via Google's
 * userinfo endpoint para garantir que os dados não foram forjados.
 */
public class GoogleLoginRequest {

    @JsonProperty("accessToken")
    private String accessToken;

    @JsonProperty("email")
    private String email;

    @JsonProperty("name")
    private String name;

    @JsonProperty("picture")
    private String picture;

    @JsonProperty("googleId")
    private String googleId;

    @JsonProperty("idToken")
    private String idToken;

    public GoogleLoginRequest() {
    }

    public String getAccessToken() {
        return accessToken;
    }

    public void setAccessToken(String accessToken) {
        this.accessToken = accessToken;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getPicture() {
        return picture;
    }

    public void setPicture(String picture) {
        this.picture = picture;
    }

    public String getGoogleId() {
        return googleId;
    }

    public void setGoogleId(String googleId) {
        this.googleId = googleId;
    }

    public String getIdToken() {
        return idToken;
    }

    public void setIdToken(String idToken) {
        this.idToken = idToken;
    }

    @Override
    public String toString() {
        return "GoogleLoginRequest{email='" + email + "', name='" + name + "', googleId='" + googleId + "'}";
    }
}
