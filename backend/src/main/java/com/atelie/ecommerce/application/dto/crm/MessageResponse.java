package com.atelie.ecommerce.application.dto.crm;

import java.time.LocalDateTime;
import java.util.UUID;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class MessageResponse {

	private UUID id;
	private String title;
	private String email;
	private String subject;
	private String message;
	private String reply;
	private LocalDateTime createdAt;
	private LocalDateTime repliedAt;
	private boolean replied;
}
