package com.atelie.ecommerce.application.dto.affiliate;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;



/**
 * DTO para criação administrativa de um novo criador.
 * Envolve a criação do usuário e do perfil de criador simultaneamente.
 */
public record AffiliateCreateRequest(
    @NotBlank String name,
    @NotBlank @Email String email,
    String document,
    @NotBlank String code,
    @NotNull BigDecimal commissionRate,
    String bankCode,
    String bankAgency,
    String bankAccount,
    String bankAccountType,
    String pixKey
) {}
