package com.atelie.ecommerce.application.dto.auth;

import jakarta.validation.constraints.NotBlank;

import com.atelie.ecommerce.application.validator.PasswordMatches;
import com.atelie.ecommerce.application.validator.ValidPassword;

@PasswordMatches(passwordField = "newPassword", confirmPasswordField = "confirmPassword", message = "As senhas não coincidem")
public class ChangePasswordRequest {

	public ChangePasswordRequest() {}

	public ChangePasswordRequest(String currentPassword, String newPassword, String confirmPassword) {
		this.currentPassword = currentPassword;
		this.newPassword = newPassword;
		this.confirmPassword = confirmPassword;
	}

	@NotBlank(message = "{auth.password.current.required}")
	private String currentPassword;

	@NotBlank(message = "{auth.password.new.required}")
	@ValidPassword(minLength = 6)
	private String newPassword;

	@NotBlank(message = "{auth.password.confirm.required}")
	private String confirmPassword;

	public String getCurrentPassword() {
		return currentPassword;
	}

	public void setCurrentPassword(String currentPassword) {
		this.currentPassword = currentPassword;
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
