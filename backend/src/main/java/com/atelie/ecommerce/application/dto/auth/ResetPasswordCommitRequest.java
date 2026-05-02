package com.atelie.ecommerce.application.dto.auth;

import jakarta.validation.constraints.NotBlank;

import com.atelie.ecommerce.application.validator.PasswordMatches;
import com.atelie.ecommerce.application.validator.ValidPassword;

@PasswordMatches(message = "As senhas não coincidem", passwordField = "newPassword", confirmPasswordField = "confirmPassword")
public class ResetPasswordCommitRequest {

	@NotBlank(message = "Token é obrigatório.")
	private String token;

	@NotBlank(message = "{auth.password.new.required}")
	@ValidPassword(minLength = 6, requireDigit = true)
	private String newPassword;

	@NotBlank(message = "{auth.password.confirm.required}")
	private String confirmPassword;

	public ResetPasswordCommitRequest() {
	}

	public ResetPasswordCommitRequest(String token, String newPassword, String confirmPassword) {
		this.token = token;
		this.newPassword = newPassword;
		this.confirmPassword = confirmPassword;
	}

	public String getToken() {
		return token;
	}

	public void setToken(String token) {
		this.token = token;
	}

	public String getNewPassword() {
		return newPassword;
	}

	public void setNewPassword(String newPassword) {
		this.newPassword = newPassword;
	}

	public String getConfirmPassword() {
		return confirmPassword;
	}

	public void setConfirmPassword(String confirmPassword) {
		this.confirmPassword = confirmPassword;
	}
}
