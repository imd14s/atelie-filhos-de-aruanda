package com.atelie.ecommerce.application.dto.admin;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;



@Data
@NoArgsConstructor
@AllArgsConstructor
public class AdminUserUpdateRequest {
    private String name;
    private String email;
    private String role;
    private Boolean active;
    private java.time.LocalDate birthDate;
    private String gender;
    
    @jakarta.validation.constraints.Pattern(regexp = "^\\+?[1-9]\\d{9,14}$|^$", message = "Telefone deve conter apenas números (e opcionalmente +), entre 10 e 15 dígitos")
    private String cellphone;
}
