package com.atelie.ecommerce.domain.marketing.model;

import java.time.LocalDateTime;
import java.util.UUID;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EmailTemplate {
 private UUID id;
	private String title;
	private String subject;
	private String content;
	private UUID signatureId;
	private AutomationType automationType;
	private String automationDescription;
	private boolean active;
	private LocalDateTime createdAt;
	private LocalDateTime updatedAt;

    

}
