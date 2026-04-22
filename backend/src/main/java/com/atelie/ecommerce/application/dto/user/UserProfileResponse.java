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
private UUID identifier;

@JsonProperty("name")
private String name;
	private String email;
	private String role;
	private String photoUrl;
	private String googleId;
	private Boolean emailVerified;
	private String cellphone;
	private LocalDate birthDate;
	private String gender;
	private Boolean subscribedNewsletter;
}
