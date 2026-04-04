package com.atelie.ecommerce.domain.auth.dto;

public record AuthLoginRequest(
    String email,
    String password
) {}