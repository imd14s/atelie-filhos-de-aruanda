package com.atelie.ecommerce.application.dto.auth;

import java.time.LocalDate;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import com.atelie.ecommerce.application.validator.ValidPassword;
import com.atelie.ecommerce.application.validator.ValidPhoneBR;

import lombok.Data;




@Data
public class RegisterRequest {

    @NotBlank(message = "{auth.name.required}")
    @Size(min = 2, max = 100, message = "{auth.name.size}")
    private String name;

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

    // Explicit getters/setters for build compatibility
    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public String getCellphone() {
        return cellphone;
    }

    public void setCellphone(String cellphone) {
        this.cellphone = cellphone;
    }

    public java.time.LocalDate getBirthDate() {
        return birthDate;
    }

    public void setBirthDate(java.time.LocalDate birthDate) {
        this.birthDate = birthDate;
    }

    public String getGender() {
        return gender;
    }

    public void setGender(String gender) {
        this.gender = gender;
    }
}
