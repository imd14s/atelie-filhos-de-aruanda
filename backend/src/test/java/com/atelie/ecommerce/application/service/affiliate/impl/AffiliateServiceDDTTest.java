package com.atelie.ecommerce.application.service.affiliate.impl;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import com.atelie.ecommerce.application.dto.affiliate.AffiliateCreateRequest;
import com.atelie.ecommerce.application.service.auth.PasswordResetService;
import com.atelie.ecommerce.domain.affiliate.exception.AffiliateAlreadyExistsException;
import com.atelie.ecommerce.domain.affiliate.exception.AffiliateInvalidStatusException;
import com.atelie.ecommerce.domain.affiliate.exception.AffiliateNotFoundException;
import com.atelie.ecommerce.domain.affiliate.exception.AffiliateStatusNotAllowedException;
import com.atelie.ecommerce.domain.affiliate.model.Affiliate;
import com.atelie.ecommerce.domain.affiliate.model.AffiliateStatus;
import com.atelie.ecommerce.domain.affiliate.repository.AffiliateRepository;
import com.atelie.ecommerce.domain.auth.UserRepository;
import com.atelie.ecommerce.domain.auth.model.User;

/** DDT Tests for AffiliateService. */
class AffiliateServiceDDTTest {

    @Mock
    private AffiliateRepository affiliateRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordResetService passwordResetService;

    @InjectMocks
    private AffiliateServiceImpl affiliateService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Nested
    @DisplayName("Criação de Afiliado")
    class CreateAffiliate {

        @ParameterizedTest
        @MethodSource("provideCreateScenarios")
        @DisplayName("[DDT] {0}")
        void createAffiliateDDT(String description, Affiliate affiliate, boolean userExists, boolean codeExists, 
                               Class<? extends Throwable> expectedException) {
            // Arrange
            when(affiliateRepository.existsByUserId(any())).thenReturn(userExists);
            when(affiliateRepository.existsByCode(any())).thenReturn(codeExists);
            when(affiliateRepository.save(any(Affiliate.class))).thenAnswer(i -> i.getArguments()[0]);

            // Act & Assert
            if (expectedException != null) {
                assertThrows(expectedException, () -> affiliateService.create(affiliate));
            } else {
                Affiliate result = affiliateService.create(affiliate);
                assertNotNull(result);
                assertEquals(AffiliateStatus.PENDING, result.getStatus());
                if (affiliate.getCode() == null) {
                    assertNotNull(result.getCode());
                }
            }
        }

        static Stream<Arguments> provideCreateScenarios() {
            UUID userId = UUID.randomUUID();
            return Stream.of(
                Arguments.of("T01 [CF]: Criação válida com todos os dados", 
                    Affiliate.builder().userId(userId).name("Test").email("test@atelie.com").code("TEST123").commissionRate(new BigDecimal("10.00")).build(), false, false, null),
                Arguments.of("T02 [ER]: Usuário já é afiliado", 
                    Affiliate.builder().userId(userId).name("Test").build(), true, false, AffiliateAlreadyExistsException.class),
                Arguments.of("T03 [ER]: Código de afiliado já existe", 
                    Affiliate.builder().userId(userId).name("Test").code("EXISTING").build(), false, true, AffiliateAlreadyExistsException.class),
                Arguments.of("T04 [ER]: Taxa de comissão inválida (acima de 50%)", 
                    Affiliate.builder().userId(userId).name("Test").commissionRate(new BigDecimal("60.00")).build(), false, false, AffiliateInvalidStatusException.class),
                Arguments.of("T05 [BC]: Criação sem código deve gerar um", 
                    Affiliate.builder().userId(userId).name("Test User").email("test@atelie.com").build(), false, false, null)
            );
        }
    }

    @Nested
    @DisplayName("Gestão de Status (Aprovação, Rejeição, Suspensão)")
    class StatusManagement {

        @Test
        @DisplayName("[CF] T06: Aprovar afiliado pendente")
        void approveAffiliate() {
            UUID affiliateId = UUID.randomUUID();
            Affiliate affiliate = Affiliate.builder().id(affiliateId).status(AffiliateStatus.PENDING).build();
            when(affiliateRepository.findById(affiliateId)).thenReturn(Optional.of(affiliate));
            when(affiliateRepository.save(any(Affiliate.class))).thenReturn(affiliate);

            Affiliate result = affiliateService.approve(affiliateId, new BigDecimal("15.00"));

            assertEquals(AffiliateStatus.APPROVED, result.getStatus());
            assertEquals(new BigDecimal("15.00"), result.getCommissionRate());
            assertNotNull(result.getApprovedAt());
        }

        @Test
        @DisplayName("[CF] T07: Rejeitar afiliado pendente")
        void rejectAffiliate() {
            UUID affiliateId = UUID.randomUUID();
            Affiliate affiliate = Affiliate.builder().id(affiliateId).status(AffiliateStatus.PENDING).build();
            when(affiliateRepository.findById(affiliateId)).thenReturn(Optional.of(affiliate));
            when(affiliateRepository.save(any(Affiliate.class))).thenReturn(affiliate);

            Affiliate result = affiliateService.reject(affiliateId, "Reason");

            assertEquals(AffiliateStatus.REJECTED, result.getStatus());
            assertEquals("Reason", result.getRejectionReason());
            assertNotNull(result.getRejectedAt());
        }

        @Test
        @DisplayName("[CF] T08: Suspender e Reativar afiliado")
        void suspendAndReinstate() {
            UUID affiliateId = UUID.randomUUID();
            Affiliate affiliate = Affiliate.builder().id(affiliateId).status(AffiliateStatus.APPROVED).build();
            when(affiliateRepository.findById(affiliateId)).thenReturn(Optional.of(affiliate));
            when(affiliateRepository.save(any(Affiliate.class))).thenAnswer(i -> i.getArguments()[0]);

            // Suspend
            Affiliate suspended = affiliateService.suspend(affiliateId, "Violation");
            assertEquals(AffiliateStatus.SUSPENDED, suspended.getStatus());

            // Reinstate
            Affiliate reinstated = affiliateService.reinstate(affiliateId);
            assertEquals(AffiliateStatus.APPROVED, reinstated.getStatus());
            assertNull(reinstated.getSuspendedAt());
        }
    }

    @Nested
    @DisplayName("Validação de Acesso")
    class AccessValidation {

        @ParameterizedTest
        @MethodSource("provideAccessScenarios")
        @DisplayName("[DDT] {0}")
        void validateAccessDDT(String description, AffiliateStatus status, String operation, Class<? extends Throwable> expectedException) {
            if (expectedException != null) {
                assertThrows(expectedException, () -> affiliateService.validateAccess(status, operation));
            } else {
                assertDoesNotThrow(() -> affiliateService.validateAccess(status, operation));
            }
        }

        static Stream<Arguments> provideAccessScenarios() {
            return Stream.of(
                Arguments.of("T09 [ER]: Status nulo deve lançar NotFound", null, "profile", AffiliateNotFoundException.class),
                Arguments.of("T10 [ER]: Rejeitado não acessa nada", AffiliateStatus.REJECTED, "profile", AffiliateStatusNotAllowedException.class),
                Arguments.of("T11 [CF]: Aprovado acessa métricas", AffiliateStatus.APPROVED, "metrics", null),
                Arguments.of("T12 [ER]: Pendente não acessa métricas", AffiliateStatus.PENDING, "metrics", AffiliateStatusNotAllowedException.class),
                Arguments.of("T13 [CF]: Pendente acessa suporte", AffiliateStatus.PENDING, "support", null),
                Arguments.of("T14 [ER]: Suspenso não acessa perfil", AffiliateStatus.SUSPENDED, "profile", AffiliateStatusNotAllowedException.class),
                Arguments.of("T15 [CF]: Suspenso acessa suporte", AffiliateStatus.SUSPENDED, "support", null)
            );
        }
    }

    @Nested
    @DisplayName("Criação Completa (Admin)")
    class CreateFullAffiliate {

        @Test
        @DisplayName("[CF] T16: Criar afiliado completo para novo usuário")
        void createFullAffiliate_NewUser() {
            AffiliateCreateRequest request = new AffiliateCreateRequest(
                "New User", "new@atelie.com", "12345678901", "NEWAFF",
                new BigDecimal("10.00"), "001", "1234", "56789", "CHECKING", "pix@key");

            when(userRepository.findByEmail(any())).thenReturn(Optional.empty());
            when(userRepository.save(any(User.class))).thenAnswer(i -> i.getArguments()[0]);
            when(affiliateRepository.save(any(Affiliate.class))).thenAnswer(i -> i.getArguments()[0]);

            Affiliate result = affiliateService.createFullAffiliate(request);

            assertNotNull(result);
            assertEquals(AffiliateStatus.APPROVED, result.getStatus());
            assertEquals("NEWAFF", result.getCode());
            verify(userRepository).save(any(User.class));
            verify(passwordResetService).requestAffiliateInvite(eq("new@atelie.com"), anyString());
        }
    }
}
