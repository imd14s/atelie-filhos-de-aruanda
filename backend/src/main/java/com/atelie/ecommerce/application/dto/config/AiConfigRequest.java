package com.atelie.ecommerce.application.dto.config;

import java.util.UUID;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.NotBlank;

import com.fasterxml.jackson.annotation.JsonProperty;

/** DTO para criação ou atualização de configurações de IA. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AiConfigRequest {
@JsonProperty("id")
private UUID identifier;

@NotBlank(message = "O nome da IA é obrigatório")
	private String nomeIa;

	private String prePrompt;
}
