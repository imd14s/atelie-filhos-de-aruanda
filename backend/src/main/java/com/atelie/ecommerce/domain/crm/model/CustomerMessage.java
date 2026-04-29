package com.atelie.ecommerce.domain.crm.model;

import java.time.LocalDateTime;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class CustomerMessage {
 	private String messageId;
 	private String title;
 	private String email;
 	private String subject;
 	private String message;
 	private String reply;
 	private LocalDateTime createdAt;
 	private LocalDateTime repliedAt;
 	private boolean replied;

 	// Compatibility getters/setters for legacy code
 	public String getId() {
 		return this.messageId;
 	}

 	public void setId(String identifier) {
 		this.messageId = identifier;
 	}

 	public static CustomerMessageBuilder builder() {
 		return new CustomerMessageBuilder();
 	}

 	public static class CustomerMessageBuilder {
 		public CustomerMessageBuilder id(String id) {
 			this.messageId = id;
 			return this;
 		}
 	}
 }
