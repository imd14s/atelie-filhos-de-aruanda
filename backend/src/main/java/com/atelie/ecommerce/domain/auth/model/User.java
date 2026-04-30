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
	
	public String getTitle() {
		return getName();
	}

	public void setTitle(String title) {
		setName(title);
	}
	private UUID id;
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

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
    public Role getRole() { return role; }
    public void setRole(Role role) { this.role = role; }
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
    public String getPhotoUrl() { return photoUrl; }
    public void setPhotoUrl(String photoUrl) { this.photoUrl = photoUrl; }
    public String getGoogleId() { return googleId; }
    public void setGoogleId(String googleId) { this.googleId = googleId; }
    public String getMpCustomerId() { return mpCustomerId; }
    public void setMpCustomerId(String mpCustomerId) { this.mpCustomerId = mpCustomerId; }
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
    public java.time.LocalDate getBirthDate() { return birthDate; }
    public void setBirthDate(java.time.LocalDate birthDate) { this.birthDate = birthDate; }
    public String getGender() { return gender; }
    public void setGender(String gender) { this.gender = gender; }
    public Boolean getSubscribedNewsletter() { return subscribedNewsletter; }
    public void setSubscribedNewsletter(Boolean subscribedNewsletter) { this.subscribedNewsletter = subscribedNewsletter; }

    public static class UserBuilder {
        private UUID id;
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
        private Integer verificationCodeAttempts;
        private LocalDateTime verificationCodeLockedUntil;
        private Integer loginAttempts;
        private LocalDateTime loginLockedUntil;
        private String cellphone;
        private String document;
        private String documentType;
        private java.time.LocalDate birthDate;
        private String gender;
        private Boolean subscribedNewsletter;

        public UserBuilder id(UUID id) { this.id = id; return this; }
        public UserBuilder name(String name) { this.name = name; return this; }
        public UserBuilder title(String title) { this.name = title; return this; }
        public UserBuilder email(String email) { this.email = email; return this; }
        public UserBuilder password(String password) { this.password = password; return this; }
        public UserBuilder role(Role role) { this.role = role; return this; }
        public UserBuilder emailVerified(Boolean emailVerified) { this.emailVerified = emailVerified; return this; }
        public UserBuilder verificationCode(String verificationCode) { this.verificationCode = verificationCode; return this; }
        public UserBuilder resetPasswordToken(String resetPasswordToken) { this.resetPasswordToken = resetPasswordToken; return this; }
        public UserBuilder resetPasswordExpiresAt(LocalDateTime resetPasswordExpiresAt) { this.resetPasswordExpiresAt = resetPasswordExpiresAt; return this; }
        public UserBuilder createdAt(LocalDateTime createdAt) { this.createdAt = createdAt; return this; }
        public UserBuilder active(Boolean active) { this.active = active; return this; }
        public UserBuilder updatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; return this; }
        public UserBuilder photoUrl(String photoUrl) { this.photoUrl = photoUrl; return this; }
        public UserBuilder googleId(String googleId) { this.googleId = googleId; return this; }
        public UserBuilder mpCustomerId(String mpCustomerId) { this.mpCustomerId = mpCustomerId; return this; }
        public UserBuilder verificationSentAt(LocalDateTime verificationSentAt) { this.verificationSentAt = verificationSentAt; return this; }
        public UserBuilder verificationCodeAttempts(Integer verificationCodeAttempts) { this.verificationCodeAttempts = verificationCodeAttempts; return this; }
        public UserBuilder verificationCodeLockedUntil(LocalDateTime verificationCodeLockedUntil) { this.verificationCodeLockedUntil = verificationCodeLockedUntil; return this; }
        public UserBuilder loginAttempts(Integer loginAttempts) { this.loginAttempts = loginAttempts; return this; }
        public UserBuilder loginLockedUntil(LocalDateTime loginLockedUntil) { this.loginLockedUntil = loginLockedUntil; return this; }
        public UserBuilder cellphone(String cellphone) { this.cellphone = cellphone; return this; }
        public UserBuilder document(String document) { this.document = document; return this; }
        public UserBuilder documentType(String documentType) { this.documentType = documentType; return this; }
        public UserBuilder birthDate(java.time.LocalDate birthDate) { this.birthDate = birthDate; return this; }
        public UserBuilder gender(String gender) { this.gender = gender; return this; }
        public UserBuilder subscribedNewsletter(Boolean subscribedNewsletter) { this.subscribedNewsletter = subscribedNewsletter; return this; }

        public User build() {
            User user = new User();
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
            user.setPhotoUrl(photoUrl);
            user.setGoogleId(googleId);
            user.setMpCustomerId(mpCustomerId);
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
            user.setSubscribedNewsletter(subscribedNewsletter);
            return user;
        }
    }

    public static UserBuilder builder() {
        return new UserBuilder();
    }
}
