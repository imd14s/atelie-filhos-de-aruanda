package com.atelie.ecommerce.domain.payment.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class PaymentProviderDDTTest {

    @ParameterizedTest(name = "Deve criar configuração de {0} corretamente")
    @MethodSource("providePaymentConfigs")
    @DisplayName("DDT: Validação de Integridade de Records de Pagamento")
    void shouldCreatePaymentConfigCorrectly(String scenario, String publicKey, String accessToken, boolean sandbox) {
        PaymentConfig config = new PaymentConfig(publicKey, accessToken, "wh_123", sandbox);
        
        assertAll(
            () -> assertEquals(publicKey, config.publicKey()),
            () -> assertEquals(accessToken, config.accessToken()),
            () -> assertEquals(sandbox, config.sandbox()),
            () -> assertEquals("wh_123", config.webhookSecret())
        );
    }

    private static Stream<Arguments> providePaymentConfigs() {
        return Stream.of(
            Arguments.of("Produção MP", "APP_USR-123", "TEST-456", false),
            Arguments.of("Sandbox MP", "TEST-789", "TEST-000", true),
            Arguments.of("Configuração Mínima", null, null, true)
        );
    }

    @ParameterizedTest(name = "Deve criar configuração de parcelamento: {0}")
    @MethodSource("provideInstallmentConfigs")
    void shouldCreateInstallmentConfigCorrectly(String scenario, int max, int free, boolean active) {
        InstallmentConfig config = new InstallmentConfig(active, max, free, java.math.BigDecimal.valueOf(5), java.math.BigDecimal.ZERO);
        
        assertAll(
            () -> assertEquals(active, config.enabled()),
            () -> assertEquals(max, config.maxInstallments()),
            () -> assertEquals(free, config.freeInstallments())
        );
    }

    private static Stream<Arguments> provideInstallmentConfigs() {
        return Stream.of(
            Arguments.of("Sem Juros 12x", 12, 12, true),
            Arguments.of("Com Juros após 3x", 10, 3, true),
            Arguments.of("Desativado", 1, 0, false)
        );
    }
}
