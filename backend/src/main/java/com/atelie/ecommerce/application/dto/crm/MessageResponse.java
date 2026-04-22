package com.atelie.ecommerce.application.dto.crm;

import java.time.LocalDateTime;

import lombok.Builder;
import lombok.Data;

import com.fasterxml.jackson.annotation.JsonProperty;

@Data
@Builder
public class MessageResponse {

@JsonProperty("id")
private String identifier;
	private String name;
	private String email;
	private String subject;
	private String message;
	private String reply;
	private LocalDateTime createdAt;
	private LocalDateTime repliedAt;
	private boolean replied;
}
