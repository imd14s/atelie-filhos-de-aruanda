package com.atelie.ecommerce.infrastructure.persistence.marketing.entity;

import java.time.LocalDateTime;
import java.util.UUID;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import com.atelie.ecommerce.domain.marketing.model.AutomationType;

@Entity
@Table(name = "email_templates")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@lombok.EqualsAndHashCode(exclude = {"createdAt", "updatedAt"})
public class EmailTemplateEntity {

@Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id")
    private UUID id;

	@Column(name = "slug", unique = true, length = 100)
	private String slug;

	@Column(name = "name", nullable = false)
	private String name;

	@Column(nullable = false)
	private String subject;

	@Column(nullable = false, columnDefinition = "TEXT")
	private String content;

	@Column(name = "preheader", length = 200)
	private String preheader;

	@Column(name = "signature_id")
	private UUID signatureId;

	@Enumerated(EnumType.STRING)
	@Column(name = "automation_type")
	private AutomationType automationType;

	@Column(name = "automation_description")
	private String automationDescription;

	@Column(name = "is_active")
	private boolean active;

	@Column(name = "created_at", nullable = false)
	private LocalDateTime createdAt;

	@Column(name = "updated_at")
	private LocalDateTime updatedAt;

	@PrePersist
	protected void onCreate() {
		createdAt = LocalDateTime.now();
		updatedAt = LocalDateTime.now();
	}

	@PreUpdate
	protected void onUpdate() {
		updatedAt = LocalDateTime.now();
	}

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
public String getSlug() { return slug; }
public void setSlug(String slug) { this.slug = slug; }
public String getName() { return name; }
public void setName(String name) { this.name = name; }
public String getTitle() { return getName(); }
public void setTitle(String title) { setName(title); }
public String getSubject() { return subject; }
    public void setSubject(String subject) { this.subject = subject; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public UUID getSignatureId() { return signatureId; }
    public void setSignatureId(UUID signatureId) { this.signatureId = signatureId; }
    public AutomationType getAutomationType() { return automationType; }
    public void setAutomationType(AutomationType automationType) { this.automationType = automationType; }
    public String getAutomationDescription() { return automationDescription; }
    public void setAutomationDescription(String automationDescription) { this.automationDescription = automationDescription; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
