package com.atelie.ecommerce.infrastructure.persistence.auth.entity;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

import jakarta.persistence.*;

@Entity
@Table(name = "users")
public class UserEntity {
	
	public static class UserEntityBuilder {
		private UUID id;
		private String name;
		private String email;
		private String password;
		private String role;
		private Boolean emailVerified;
		private String verificationCode;
		private String resetPasswordToken;
		private LocalDateTime resetPasswordExpiresAt;
		private LocalDateTime createdAt;
		private Boolean active;
		private LocalDateTime updatedAt;
		private String mpCustomerId;
		private Boolean subscribedNewsletter;
		private String photoUrl;
		private String googleId;
		private LocalDateTime verificationSentAt;
		private Integer verificationCodeAttempts;
		private LocalDateTime verificationCodeLockedUntil;
		private Integer loginAttempts;
		private LocalDateTime loginLockedUntil;
		private String cellphone;
		private String document;
		private String documentType;
		private LocalDate birthDate;
		private String gender;

		public UserEntityBuilder id(UUID id) { this.id = id; return this; }
		public UserEntityBuilder name(String name) { this.name = name; return this; }
		public UserEntityBuilder title(String title) { this.name = title; return this; }
		public UserEntityBuilder email(String email) { this.email = email; return this; }
		public UserEntityBuilder password(String password) { this.password = password; return this; }
		public UserEntityBuilder role(String role) { this.role = role; return this; }
		public UserEntityBuilder emailVerified(Boolean emailVerified) { this.emailVerified = emailVerified; return this; }
		public UserEntityBuilder verificationCode(String verificationCode) { this.verificationCode = verificationCode; return this; }
		public UserEntityBuilder resetPasswordToken(String resetPasswordToken) { this.resetPasswordToken = resetPasswordToken; return this; }
		public UserEntityBuilder resetPasswordExpiresAt(LocalDateTime resetPasswordExpiresAt) { this.resetPasswordExpiresAt = resetPasswordExpiresAt; return this; }
		public UserEntityBuilder createdAt(LocalDateTime createdAt) { this.createdAt = createdAt; return this; }
		public UserEntityBuilder active(Boolean active) { this.active = active; return this; }
		public UserEntityBuilder updatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; return this; }
		public UserEntityBuilder mpCustomerId(String mpCustomerId) { this.mpCustomerId = mpCustomerId; return this; }
		public UserEntityBuilder subscribedNewsletter(Boolean subscribedNewsletter) { this.subscribedNewsletter = subscribedNewsletter; return this; }
		public UserEntityBuilder photoUrl(String photoUrl) { this.photoUrl = photoUrl; return this; }
		public UserEntityBuilder googleId(String googleId) { this.googleId = googleId; return this; }
		public UserEntityBuilder verificationSentAt(LocalDateTime verificationSentAt) { this.verificationSentAt = verificationSentAt; return this; }
		public UserEntityBuilder verificationCodeAttempts(Integer verificationCodeAttempts) { this.verificationCodeAttempts = verificationCodeAttempts; return this; }
		public UserEntityBuilder verificationCodeLockedUntil(LocalDateTime verificationCodeLockedUntil) { this.verificationCodeLockedUntil = verificationCodeLockedUntil; return this; }
		public UserEntityBuilder loginAttempts(Integer loginAttempts) { this.loginAttempts = loginAttempts; return this; }
		public UserEntityBuilder loginLockedUntil(LocalDateTime loginLockedUntil) { this.loginLockedUntil = loginLockedUntil; return this; }
		public UserEntityBuilder cellphone(String cellphone) { this.cellphone = cellphone; return this; }
		public UserEntityBuilder document(String document) { this.document = document; return this; }
		public UserEntityBuilder documentType(String documentType) { this.documentType = documentType; return this; }
		public UserEntityBuilder birthDate(LocalDate birthDate) { this.birthDate = birthDate; return this; }
		public UserEntityBuilder gender(String gender) { this.gender = gender; return this; }

		public UserEntity build() {
			UserEntity user = new UserEntity();
			user.setId(id);
			user.setName(name);
			user.setEmail(email);
			user.setPassword(password);
			user.setRole(role);
			user.setEmailVerified(emailVerified);
			user.setVerificationCode(verificationCode);
			user.setResetPasswordToken(resetPasswordToken);
			user.setResetPasswordExpiresAt(resetPasswordExpiresAt);
			user.setCreatedAt(createdAt);
			user.setActive(active);
			user.setUpdatedAt(updatedAt);
			user.setMpCustomerId(mpCustomerId);
			user.setSubscribedNewsletter(subscribedNewsletter);
			user.setPhotoUrl(photoUrl);
			user.setGoogleId(googleId);
			user.setVerificationSentAt(verificationSentAt);
			user.setVerificationCodeAttempts(verificationCodeAttempts);
			user.setVerificationCodeLockedUntil(verificationCodeLockedUntil);
			user.setLoginAttempts(loginAttempts);
			user.setLoginLockedUntil(loginLockedUntil);
			user.setCellphone(cellphone);
			user.setDocument(document);
			user.setDocumentType(documentType);
			user.setBirthDate(birthDate);
			user.setGender(gender);
			return user;
		}
	}

	public static UserEntityBuilder builder() {
		return new UserEntityBuilder();
	}

	public String getTitle() {
		return getName();
	}

	public void setTitle(String title) {
		setName(title);
	}

	@Id
	@Column(name = "id")
	private UUID id;

	@Column(nullable = false)
	private String name;

	@Column(nullable = false, unique = true)
	private String email;

	@Column(nullable = false)
	private String password;

	@Column(nullable = false)
	private String role; // ADMIN, EMPLOYEE, CUSTOMER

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

	public UserEntity() {}

	@PreUpdate
	protected void onUpdate() {
		updatedAt = LocalDateTime.now();
	}

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }
    public Boolean getEmailVerified() { return emailVerified; }
    public void setEmailVerified(Boolean emailVerified) { this.emailVerified = emailVerified; }
    public String getVerificationCode() { return verificationCode; }
    public void setVerificationCode(String verificationCode) { this.verificationCode = verificationCode; }
    public String getResetPasswordToken() { return resetPasswordToken; }
    public void setResetPasswordToken(String resetPasswordToken) { this.resetPasswordToken = resetPasswordToken; }
    public LocalDateTime getResetPasswordExpiresAt() { return resetPasswordExpiresAt; }
    public void setResetPasswordExpiresAt(LocalDateTime resetPasswordExpiresAt) { this.resetPasswordExpiresAt = resetPasswordExpiresAt; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public Boolean getActive() { return active; }
    public void setActive(Boolean active) { this.active = active; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
    public String getMpCustomerId() { return mpCustomerId; }
    public void setMpCustomerId(String mpCustomerId) { this.mpCustomerId = mpCustomerId; }
    public Boolean getSubscribedNewsletter() { return subscribedNewsletter; }
    public void setSubscribedNewsletter(Boolean subscribedNewsletter) { this.subscribedNewsletter = subscribedNewsletter; }
    public String getPhotoUrl() { return photoUrl; }
    public void setPhotoUrl(String photoUrl) { this.photoUrl = photoUrl; }
    public String getGoogleId() { return googleId; }
    public void setGoogleId(String googleId) { this.googleId = googleId; }
    public LocalDateTime getVerificationSentAt() { return verificationSentAt; }
    public void setVerificationSentAt(LocalDateTime verificationSentAt) { this.verificationSentAt = verificationSentAt; }
    public Integer getVerificationCodeAttempts() { return verificationCodeAttempts; }
    public void setVerificationCodeAttempts(Integer verificationCodeAttempts) { this.verificationCodeAttempts = verificationCodeAttempts; }
    public LocalDateTime getVerificationCodeLockedUntil() { return verificationCodeLockedUntil; }
    public void setVerificationCodeLockedUntil(LocalDateTime verificationCodeLockedUntil) { this.verificationCodeLockedUntil = verificationCodeLockedUntil; }
    public Integer getLoginAttempts() { return loginAttempts; }
    public void setLoginAttempts(Integer loginAttempts) { this.loginAttempts = loginAttempts; }
    public LocalDateTime getLoginLockedUntil() { return loginLockedUntil; }
    public void setLoginLockedUntil(LocalDateTime loginLockedUntil) { this.loginLockedUntil = loginLockedUntil; }
    public String getCellphone() { return cellphone; }
    public void setCellphone(String cellphone) { this.cellphone = cellphone; }
    public String getDocument() { return document; }
    public void setDocument(String document) { this.document = document; }
    public String getDocumentType() { return documentType; }
    public void setDocumentType(String documentType) { this.documentType = documentType; }
    public LocalDate getBirthDate() { return birthDate; }
    public void setBirthDate(LocalDate birthDate) { this.birthDate = birthDate; }
    public String getGender() { return gender; }
    public void setGender(String gender) { this.gender = gender; }
}
