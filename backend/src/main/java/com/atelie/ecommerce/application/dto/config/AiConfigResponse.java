package com.atelie.ecommerce.application.dto.config;

import java.time.LocalDateTime;
import java.util.UUID;

import lombok.Builder;
import lombok.Data;

import com.fasterxml.jackson.annotation.JsonProperty;

@Data
@Builder
public class AiConfigResponse {
@JsonProperty("id")
private UUID identifier;
private String nomeIa;
	private String prePrompt;
	private LocalDateTime createdAt;
	private LocalDateTime updatedAt;
}
