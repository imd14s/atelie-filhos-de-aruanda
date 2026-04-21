package com.atelie.ecommerce.application.dto.auth;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;



@Data
@NoArgsConstructor
@AllArgsConstructor
public class VerifyCodeResponse {
    private boolean valid;
    private String message;
    private String token;
}