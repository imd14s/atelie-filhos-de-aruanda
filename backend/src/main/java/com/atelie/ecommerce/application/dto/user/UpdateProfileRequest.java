package com.atelie.ecommerce.application.dto.user;

import java.time.LocalDate;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;



@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateProfileRequest {
    private String name;
    
    @jakarta.validation.constraints.Pattern(regexp = "^\\+?[1-9]\\d{9,14}$|^$", message = "Telefone deve conter apenas números (e opcionalmente +), entre 10 e 15 dígitos")
    private String cellphone;

    private String document;
    private String documentType;
    private LocalDate birthDate;
    private String gender;
}
