package com.atelie.ecommerce.domain.auth.model;

import java.time.LocalDateTime;
import java.util.UUID;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class User {
	private UUID userId;

	public UUID getId() {
		return userId;
	}

	public void setId(UUID id) {
		this.userId = id;
	}
	private String name;
	private String email;
	private String password;
	private Role role;
	private Boolean emailVerified;
	private String verificationCode;
	private String resetPasswordToken;
	private LocalDateTime resetPasswordExpiresAt;
	private LocalDateTime createdAt;
	private Boolean active;
	private LocalDateTime updatedAt;
	private String photoUrl;
	private String googleId;
	private String mpCustomerId;
	private LocalDateTime verificationSentAt;

	// Campos para controle de tentativas de código de verificação (Fase 2)
	private Integer verificationCodeAttempts;
	private LocalDateTime verificationCodeLockedUntil;

	// Campos para controle de tentativas de login (brute force protection)
	private Integer loginAttempts;
	private LocalDateTime loginLockedUntil;

	private String cellphone;
	private String document; // Novo Campo
	private String documentType; // Novo Campo (CPF/CNPJ)
	private java.time.LocalDate birthDate;
	private String gender;
	private Boolean subscribedNewsletter;

	// Explicitly NO getPhone here
}
