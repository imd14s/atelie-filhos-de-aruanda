package com.atelie.ecommerce.application.dto.auth;

import java.time.LocalDate;

import lombok.Data;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import com.atelie.ecommerce.application.validator.ValidPassword;
import com.atelie.ecommerce.application.validator.ValidPhoneBR;

@Data
public class RegisterRequest {

@NotBlank(message = "{auth.name.required}")
@Size(min = 2, max = 100, message = "{auth.name.size}")
private String name;

public String getTitle() { return name; }
public void setTitle(String title) { this.name = title; }

@NotBlank(message = "{auth.email.required}")
	@Email(message = "{auth.email.invalid}")
	private String email;

	@NotBlank(message = "{auth.password.required}")
	@ValidPassword(minLength = 6, requireDigit = true)
	private String password;

	@ValidPhoneBR
	private String cellphone;

	private LocalDate birthDate;
	private String gender;

	/**
	 * Role do novo usuário: USER ou ADMIN. Só outro admin pode definir ADMIN. Se
	 * omitido, default USER.
	 */
	private String role;

    

}
