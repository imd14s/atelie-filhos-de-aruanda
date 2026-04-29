package com.atelie.ecommerce.infrastructure.persistence.crm;

import java.time.LocalDateTime;
import java.util.UUID;

import lombok.Data;

import jakarta.persistence.*;

@Entity
@Table(name = "customer_messages")
@Data
public class CustomerMessageEntity {

@Id
@Column(name = "id")
private UUID messageId;

	@Column(nullable = false)
	private String title;

	@Column(nullable = false)
	private String email;

	@Column(nullable = false)
	private String subject;

	@Column(nullable = false, columnDefinition = "TEXT")
	private String message;

	@Column(columnDefinition = "TEXT")
	private String reply;

	@Column(name = "created_at", nullable = false)
	private LocalDateTime createdAt;

	@Column(name = "replied_at")
	private LocalDateTime repliedAt;

	private boolean replied;

@PrePersist
 	protected void onCreate() {
 		if (messageId == null)
 			messageId = UUID.randomUUID();
 		if (createdAt == null)
 			createdAt = LocalDateTime.now();
 	}

 	public void setId(UUID id) {
 		this.messageId = id;
 	}
 }
