package com.atelie.ecommerce.api.admin.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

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

    public CreateUserDTO(String name, String email, String password, String role, String cellphone, java.time.LocalDate birthDate, String gender) {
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

