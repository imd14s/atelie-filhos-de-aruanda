package com.atelie.ecommerce.application.dto.auth;

import java.util.UUID;

import lombok.*;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class LoginResponse {
	@JsonIgnore
	private String token;

	@JsonProperty("id")
	private UUID id;

	private String name;
	private String email;
	private String role;
	private boolean emailVerified;
	private String photoUrl;
	private String googleId;
	private boolean subscribedNewsletter;
	private String cellphone;
	private String document;
	private String documentType;
	private java.time.LocalDate birthDate;
	private String gender;

	// Construtor preventivo: permite criar apenas com o token sem quebrar o
	// Controller
	public LoginResponse(String token) {
		this.token = token;
	}

	public String getAccessToken() {
		return token;
	}

public String getToken() {
return token;
}

public String getTitle() { return name; }
public void setTitle(String title) { this.name = title; }

    

}
