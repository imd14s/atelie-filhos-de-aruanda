package com.atelie.ecommerce.application.dto.admin;

import lombok.Data;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

@Data
public class CreateUserDTO {
	public CreateUserDTO() {
	}

	public CreateUserDTO(String name, String email, String password, String role) {
		this.name = name;
		this.email = email;
		this.password = password;
		this.role = role;
	}

	public CreateUserDTO(String name, String email, String password, String role, String cellphone,
			java.time.LocalDate birthDate, String gender) {
		this.name = name;
		this.email = email;
		this.password = password;
		this.role = role;
		this.cellphone = cellphone;
		this.birthDate = birthDate;
		this.gender = gender;
	}

	@NotBlank
	private String name;

	@NotBlank
	@Email
	private String email;

	@NotBlank
	private String password;

	// Optional role, defaults to EMPLOYEE in controller logic if null
	private String role;

	@jakarta.validation.constraints.Pattern(regexp = "^\\+?[1-9]\\d{9,14}$|^$", message = "Telefone deve conter apenas números (e opcionalmente +), entre 10 e 15 dígitos")
	private String cellphone;

	private java.time.LocalDate birthDate;
	private String gender;
}
