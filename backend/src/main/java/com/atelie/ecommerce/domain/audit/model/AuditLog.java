package com.atelie.ecommerce.domain.audit.model;

import java.time.LocalDateTime;
import java.util.UUID;

public class AuditLog {
	private UUID id;
	private AuditAction action;
	private AuditResource resource;
	private String resourceId;
	private String details;
	private String performedByUserId;
	private String performedByUserName;
	private String performedByUserEmail;
	private String performedByUserPhone;
	private String tenantId;
	private LocalDateTime timestamp;

	public AuditLog() {
	}

	public static AuditLog builder() {
		return new AuditLog();
	}

	public AuditLog build() {
		return this;
	}

	public UUID getId() {
		return id;
	}

	public AuditLog id(UUID id) {
		this.id = id;
		return this;
	}

	public AuditAction getAction() {
		return action;
	}

	public AuditLog action(AuditAction action) {
		this.action = action;
		return this;
	}

	public AuditResource getResource() {
		return resource;
	}

	public AuditLog resource(AuditResource resource) {
		this.resource = resource;
		return this;
	}

	public String getResourceId() {
		return resourceId;
	}

	public AuditLog resourceId(String resourceId) {
		this.resourceId = resourceId;
		return this;
	}

	public String getDetails() {
		return details;
	}

	public AuditLog details(String details) {
		this.details = details;
		return this;
	}

	public String getPerformedByUserId() {
		return performedByUserId;
	}

	public AuditLog performedByUserId(String performedByUserId) {
		this.performedByUserId = performedByUserId;
		return this;
	}

	public String getPerformedByUserName() {
		return performedByUserName;
	}

	public AuditLog performedByUserName(String performedByUserName) {
		this.performedByUserName = performedByUserName;
		return this;
	}

	public String getPerformedByUserEmail() {
		return performedByUserEmail;
	}

	public AuditLog performedByUserEmail(String performedByUserEmail) {
		this.performedByUserEmail = performedByUserEmail;
		return this;
	}

	public String getPerformedByUserPhone() {
		return performedByUserPhone;
	}

	public AuditLog performedByUserPhone(String performedByUserPhone) {
		this.performedByUserPhone = performedByUserPhone;
		return this;
	}

	public String getTenantId() {
		return tenantId;
	}

	public AuditLog tenantId(String tenantId) {
		this.tenantId = tenantId;
		return this;
	}

	public LocalDateTime getTimestamp() {
		return timestamp;
	}

	public AuditLog timestamp(LocalDateTime timestamp) {
		this.timestamp = timestamp;
		return this;
	}
}
