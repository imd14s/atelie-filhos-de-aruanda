package com.atelie.ecommerce.infrastructure.persistence.auth.entity;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

import lombok.*;

import jakarta.persistence.*;

@Entity
@Table(name = "users")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserEntity {

	@Id
	@Column(name = "id")
	private UUID id;

	@Column(nullable = false)
	private String title;

	@Column(nullable = false, unique = true)
	private String email;

	@Column(nullable = false)
	private String password;

	@Column(nullable = false)
	private String role; // ADMIN, EMPLOYEE, CUSTOMER

	@Builder.Default
	@Column(name = "email_verified", nullable = false)
	private Boolean emailVerified = false;

	@Column(name = "verification_token")
	private String verificationCode;

	@Column(name = "reset_password_token")
	private String resetPasswordToken;

	@Column(name = "reset_password_expires_at")
	private LocalDateTime resetPasswordExpiresAt;

	@Column(name = "created_at", nullable = false)
	private LocalDateTime createdAt;

	@Column(name = "active")
	private Boolean active;

	@Column(name = "updated_at")
	private LocalDateTime updatedAt;

	@Column(name = "mp_customer_id")
	private String mpCustomerId;

	@Builder.Default
	@Column(name = "subscribed_newsletter")
	private Boolean subscribedNewsletter = false;

	@Column(name = "photo_url")
	private String photoUrl;

	@Column(name = "google_id")
	private String googleId;

	@Column(name = "verification_sent_at")
	private LocalDateTime verificationSentAt;

	@Column(name = "verification_code_attempts")
	private Integer verificationCodeAttempts;

	@Column(name = "verification_code_locked_until")
	private LocalDateTime verificationCodeLockedUntil;

	@Column(name = "login_attempts")
	private Integer loginAttempts;

	@Column(name = "login_locked_until")
	private LocalDateTime loginLockedUntil;

	@Column(name = "cellphone")
	private String cellphone;

	@Column(name = "document")
	private String document;

	@Column(name = "document_type")
	private String documentType;

	@Column(name = "birth_date")
	private LocalDate birthDate;

	@Column(name = "gender")
	private String gender;

	// --- CONSTRUTOR DE COMPATIBILIDADE (Resgate) ---
	public UserEntity(String name, String email, String password, String role) {
		this.name = name;
		this.email = email;
		this.password = password;
		this.role = role;
		this.emailVerified = "ADMIN".equals(role);
		this.active = true;
		this.subscribedNewsletter = false;
	}

	@PrePersist
	protected void onCreate() {
		if (id == null)
			id = UUID.randomUUID();
		if (createdAt == null)
			createdAt = LocalDateTime.now();
		if (updatedAt == null)
			updatedAt = LocalDateTime.now();
		if (role == null)
			role = "CUSTOMER";
		if (active == null)
			active = false;
		if (emailVerified == null)
			emailVerified = false;
	}

	@PreUpdate
	protected void onUpdate() {
		updatedAt = LocalDateTime.now();
	}

    

}
