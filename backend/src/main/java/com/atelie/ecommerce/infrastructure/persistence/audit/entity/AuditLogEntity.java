package com.atelie.ecommerce.infrastructure.persistence.audit.entity;

import java.time.Instant;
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
import jakarta.persistence.Table;

import com.atelie.ecommerce.domain.audit.model.AuditAction;
import com.atelie.ecommerce.domain.audit.model.AuditResource;

@Entity
@Table(name = "audit_logs")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AuditLogEntity {

@Id
@GeneratedValue(strategy = GenerationType.UUID)
@Column(name = "id")
private UUID logId;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false)
	private AuditAction action;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false)
	private AuditResource resource;

	@Column(name = "resource_id")
	private String resourceId;

	@Column(columnDefinition = "TEXT")
	private String details;

	@Column(name = "performed_by_user_id")
	private String performedByUserId;

	@Column(name = "performed_by_user_name")
	private String performedByUserName;

	@Column(name = "performed_by_user_email")
	private String performedByUserEmail;

	@Column(name = "performed_by_user_phone")
	private String performedByUserPhone;

	@Column(nullable = false)
	private Instant timestamp;

	@Column(name = "tenant_id")
	private String tenantId;

	@PrePersist
	protected void onCreate() {
		if (timestamp == null) {
			timestamp = Instant.now();
		}
	}
}
