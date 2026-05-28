package com.atelie.ecommerce.application.dto.auth;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class VerifyPasswordRequest {
	@NotBlank(message = "{auth.email.required}")
	@Email(message = "{auth.email.invalid}")
	private String email;

	@NotBlank(message = "Código é obrigatório")
	private String code;
}
