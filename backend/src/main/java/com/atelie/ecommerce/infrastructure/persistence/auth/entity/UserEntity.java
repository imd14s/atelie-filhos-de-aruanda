package com.atelie.ecommerce.infrastructure.persistence.auth.entity;


import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;
import jakarta.persistence.*;
import lombok.*;
@Entity
@Table(name = "users")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserEntity {

    @Id
    @Column(name = "id")
    private UUID userId;

    @Column(nullable = false)
    private String name;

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
    // Necessário para AuthService e AdminBootstrap funcionarem sem refatoração
    // profunda
    public UserEntity(String name, String email, String password, String role) {
        this.name = name;
        this.email = email;
        this.password = password;
        this.role = role;
        this.emailVerified = "ADMIN".equals(role); // Admin já nasce verificado
        this.active = true;
        this.subscribedNewsletter = false;
    }

    @PrePersist
    protected void onCreate() {
        if (userId == null)
            userId = UUID.randomUUID();
        if (createdAt == null)
            createdAt = LocalDateTime.now();
        if (updatedAt == null)
            updatedAt = LocalDateTime.now();
        if (role == null)
            role = "CUSTOMER"; // Default agora é CUSTOMER
        if (active == null)
            active = false; // Default inactive until verified
        if (emailVerified == null)
            emailVerified = false;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    // Explicit getters/setters for build compatibility
    public UUID getId() {
        return userId;
    }

    public void setId(UUID id) {
        this.userId = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public Boolean getEmailVerified() {
        return emailVerified;
    }

    public void setEmailVerified(Boolean emailVerified) {
        this.emailVerified = emailVerified;
    }

    public String getVerificationCode() {
        return verificationCode;
    }

    public void setVerificationCode(String verificationCode) {
        this.verificationCode = verificationCode;
    }

    public String getResetPasswordToken() {
        return resetPasswordToken;
    }

    public void setResetPasswordToken(String resetPasswordToken) {
        this.resetPasswordToken = resetPasswordToken;
    }

    public LocalDateTime getResetPasswordExpiresAt() {
        return resetPasswordExpiresAt;
    }

    public void setResetPasswordExpiresAt(LocalDateTime resetPasswordExpiresAt) {
        this.resetPasswordExpiresAt = resetPasswordExpiresAt;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public Boolean getActive() {
        return active;
    }

    public void setActive(Boolean active) {
        this.active = active;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    public Boolean getSubscribedNewsletter() {
        return subscribedNewsletter;
    }

    public void setSubscribedNewsletter(Boolean subscribedNewsletter) {
        this.subscribedNewsletter = subscribedNewsletter;
    }

    public String getPhotoUrl() {
        return photoUrl;
    }

    public void setPhotoUrl(String photoUrl) {
        this.photoUrl = photoUrl;
    }

    public String getGoogleId() {
        return googleId;
    }

    public void setGoogleId(String googleId) {
        this.googleId = googleId;
    }

    public LocalDateTime getVerificationSentAt() {
        return verificationSentAt;
    }

    public void setVerificationSentAt(LocalDateTime verificationSentAt) {
        this.verificationSentAt = verificationSentAt;
    }

    public Integer getVerificationCodeAttempts() {
        return verificationCodeAttempts;
    }

    public void setVerificationCodeAttempts(Integer verificationCodeAttempts) {
        this.verificationCodeAttempts = verificationCodeAttempts;
    }

    public LocalDateTime getVerificationCodeLockedUntil() {
        return verificationCodeLockedUntil;
    }

    public void setVerificationCodeLockedUntil(LocalDateTime verificationCodeLockedUntil) {
        this.verificationCodeLockedUntil = verificationCodeLockedUntil;
    }



    public String getCellphone() {
        return cellphone;
    }

    public void setCellphone(String cellphone) {
        this.cellphone = cellphone;
    }

    public String getDocument() {
        return document;
    }

    public void setDocument(String document) {
        this.document = document;
    }

    public String getDocumentType() {
        return documentType;
    }

    public void setDocumentType(String documentType) {
        this.documentType = documentType;
    }

    public LocalDate getBirthDate() {
        return birthDate;
    }

    public void setBirthDate(LocalDate birthDate) {
        this.birthDate = birthDate;
    }

    public String getGender() {
        return gender;
    }

    public void setGender(String gender) {
        this.gender = gender;
    }
}
