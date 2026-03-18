package com.atelie.ecommerce.api.admin.dto;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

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
    private String cellphone;
}
