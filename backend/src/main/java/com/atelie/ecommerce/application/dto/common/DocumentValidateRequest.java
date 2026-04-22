package com.atelie.ecommerce.application.dto.common;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class DocumentValidateRequest {

	@NotBlank(message = "Documento é obrigatório")
	private String document;

	@NotNull(message = "Tipo de documento é obrigatório")
	private String documentType;
}
