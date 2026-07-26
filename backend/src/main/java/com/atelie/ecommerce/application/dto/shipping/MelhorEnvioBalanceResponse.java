package com.atelie.ecommerce.application.dto.shipping;

import java.math.BigDecimal;

public record MelhorEnvioBalanceResponse(BigDecimal balance, String currency) {
}
