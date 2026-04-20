package com.atelie.ecommerce.application.service.subscription;

import com.atelie.ecommerce.domain.payment.model.TransactionResult;
import com.atelie.ecommerce.domain.payment.port.PaymentGatewayPort;
import com.atelie.ecommerce.infrastructure.persistence.subscription.entity.SubscriptionEntity;
import com.atelie.ecommerce.infrastructure.persistence.subscription.repository.JpaSubscriptionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("DDT: Subscription Renewal - All Mercado Pago Status")
class SubscriptionRenewalDDTTest {

    @Mock
    private JpaSubscriptionRepository subscriptionRepository;

    @Mock
    private PaymentGatewayPort paymentGateway;

    @Mock
    private UserSubscriptionService subscriptionService;

    @InjectMocks
    private SubscriptionRenewalService renewalService;

    private SubscriptionEntity validSubscription;

    @BeforeEach
    void setUp() {
        validSubscription = SubscriptionEntity.builder()
                .id(UUID.randomUUID())
                .status("ACTIVE")
                .frequency("MONTHLY")
                .totalPrice(new BigDecimal("99.90"))
                .mercadoPagoSubscriptionId("mp-sub-123")
                .nextBillingAt(LocalDateTime.now().plusDays(1))
                .build();
    }

    @DisplayName("[RN11] Documentação: Status do Mercado Pago não tratados explicitamente")
    @ParameterizedTest
    @MethodSource("mpStatusList")
    void unhandledMpStatus_Documentation(String status) {
        System.out.println("=== STATUS DO MERCADO PAGO A VERIFICAR ===");
        System.out.println("Status: " + status);
        System.out.println("O service atual trata apenas: APPROVED, FAILED");
        System.out.println("Faltam handlers para: pending, in_process, cancelled, paused");
        System.out.println("=============================================");
        assertNotNull(status);
    }

    static Stream<String> mpStatusList() {
        return Stream.of(
                "pending",
                "in_process",
                "approved",
                "cancelled",
                "paused",
                "waiting_payment",
                "authorized",
                "expired"
        );
    }

    @Test
    @DisplayName("[RN01] Renovar assinatura com sucesso")
    void renewalSuccess() {
        when(subscriptionRepository.findAll()).thenReturn(java.util.List.of(validSubscription));
        when(subscriptionRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(paymentGateway.chargeSubscription(anyString(), any())).thenReturn(
                TransactionResult.builder()
                        .status("approved")
                        .error(false)
                        .externalId("payment-123")
                        .build()
        );

        renewalService.processRenewals();

        verify(paymentGateway).chargeSubscription(eq("mp-sub-123"), any());
        verify(subscriptionRepository, atLeastOnce()).save(any(SubscriptionEntity.class));
    }

    @Test
    @DisplayName("[RN02] Pagamento falhou - card_declined")
    void renewalPaymentFailed() {
        when(subscriptionRepository.findAll()).thenReturn(java.util.List.of(validSubscription));
        when(subscriptionRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(paymentGateway.chargeSubscription(anyString(), any())).thenReturn(
                TransactionResult.builder()
                        .status("declined")
                        .error(true)
                        .errorMessage("card_declined")
                        .build()
        );

        renewalService.processRenewals();

        verify(subscriptionRepository, atLeastOnce()).save(any(SubscriptionEntity.class));
    }

    @Test
    @DisplayName("[CN01] Cancelamento ao fim do período")
    void cancelAtPeriodEnd() {
        when(subscriptionRepository.findById(validSubscription.getId())).thenReturn(Optional.of(validSubscription));
        when(subscriptionRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        renewalService.cancelAtPeriodEnd(validSubscription.getId());

        verify(subscriptionRepository).save(validSubscription);
    }

    @Test
    @DisplayName("[CN02] Cancelamento imediato")
    void cancelImmediate() {
        when(subscriptionRepository.findById(validSubscription.getId())).thenReturn(Optional.of(validSubscription));
        when(subscriptionRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        renewalService.processImmediateCancellation(validSubscription.getId());

        verify(paymentGateway).cancelSubscription("mp-sub-123");
        assertEquals("CANCELLED", validSubscription.getStatus());
    }
}