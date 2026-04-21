package com.atelie.ecommerce.application.dto.auth;

import com.atelie.ecommerce.application.validator.PasswordMatches;
import com.atelie.ecommerce.application.validator.ValidPassword;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;



@Data
@NoArgsConstructor
@AllArgsConstructor
@PasswordMatches(message = "As senhas não coincidem", passwordField = "newPassword", confirmPasswordField = "confirmPassword")
public class ResetPasswordCommitRequest {
    @NotBlank(message = "Token é obrigatório.")
    private String token;

    @NotBlank(message = "{auth.password.new.required}")
    @ValidPassword(minLength = 6, requireDigit = true)
    private String newPassword;

    @NotBlank(message = "{auth.password.confirm.required}")
    private String confirmPassword;
}
