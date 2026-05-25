package com.atelie.ecommerce.application.dto.user;

import java.time.LocalDate;
import java.util.UUID;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import com.fasterxml.jackson.annotation.JsonProperty;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class UserProfileResponse {

@JsonProperty("id")
private UUID id;

@JsonProperty("name")
private String title;
	private String email;
	private String role;
	private String photoUrl;
	private String googleId;
	private Boolean emailVerified;
	private String cellphone;
	private String document;
	private String documentType;
	private LocalDate birthDate;
	private String gender;
	private Boolean subscribedNewsletter;
}
