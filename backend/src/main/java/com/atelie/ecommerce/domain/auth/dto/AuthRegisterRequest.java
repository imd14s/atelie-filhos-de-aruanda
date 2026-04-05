package com.atelie.ecommerce.domain.auth.dto;

public record AuthRegisterRequest(
    String name,
    String email,
    String password,
    String cellphone
) {}