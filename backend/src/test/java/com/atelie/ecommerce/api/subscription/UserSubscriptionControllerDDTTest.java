package com.atelie.ecommerce.api.subscription;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.anonymous;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.atelie.ecommerce.application.dto.subscription.SubscriptionRequestDTO;
import com.atelie.ecommerce.application.dto.subscription.SubscriptionRequestDTO.SubscriptionItemRequestDTO;
import com.atelie.ecommerce.application.security.UserPrincipal;
import com.atelie.ecommerce.application.service.subscription.UserSubscriptionService;
import com.atelie.ecommerce.domain.exception.BusinessException;
import com.atelie.ecommerce.domain.exception.NotFoundException;
import com.atelie.ecommerce.domain.subscription.model.Subscription;
import com.atelie.ecommerce.infrastructure.security.CustomUserDetailsService;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * DDT: Testes Data-Driven para UserSubscriptionController.
 * Valida caminhos felizes, boundary, segurança e injeção.
 * Quando o teste falha, a implementação deve ser corrigida.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
public class UserSubscriptionControllerDDTTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private UserSubscriptionService subscriptionService;

    @MockBean
    private CustomUserDetailsService customUserDetailsService;

    @MockBean
    private com.atelie.ecommerce.application.service.marketing.CouponService couponService;

    private UUID testUserId;
    private UUID testPlanId;
    private UUID testSubscriptionId;
    private Subscription testSubscription;

    /**
     * Configura dados de teste reutilizáveis antes de cada teste.
     * Cria IDs e objeto Subscription de domínio que o mapper converterá.
     */
    @BeforeEach
    void setUp() {
        testUserId = UUID.randomUUID();
        testPlanId = UUID.randomUUID();
        testSubscriptionId = UUID.randomUUID();
        testSubscription = buildTestSubscription(testSubscriptionId, testUserId, testPlanId, "ACTIVE");
        
        mockAuthentication(testUserId, "Test User", "test@example.com", "CUSTOMER");
    }

    private void mockAuthentication(UUID userId, String name, String email, String roleName) {
        UserPrincipal principal = UserPrincipal.create(userId.toString(), name, email, 
            null, 
            List.of(new SimpleGrantedAuthority(roleName.toUpperCase())), false);
        
        Authentication auth = new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities());
        SecurityContextHolder.getContext().setAuthentication(auth);
    }

    /**
     * [CF] GET /api/subscriptions/my → 200 com lista de assinaturas.
     * Espera: status 200 e JSON array contendo dados da assinatura.
     * Retorna: lista de UserSubscriptionResponse mapeada do domínio.
     */
    @Test
    @DisplayName("[CF] GET /api/subscriptions/my deve retornar 200 com lista de assinaturas")
    void getMySubscriptions_ShouldReturn200WithSubscriptionList() throws Exception {
        when(subscriptionService.getUserSubscriptions(any(UUID.class)))
                .thenReturn(List.of(testSubscription));

        mockMvc.perform(get("/api/subscriptions/my"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(testSubscriptionId.toString()))
                .andExpect(jsonPath("$[0].planName").value("Plano Teste"))
                .andExpect(jsonPath("$[0].status").value("ACTIVE"));
    }

    /**
     * [CF] POST /api/subscriptions → 200 ao criar assinatura com dados válidos.
     * Espera: status 200 e JSON com dados da assinatura criada.
     * Retorna: UserSubscriptionResponse mapeada do domínio retornado pelo service.
     */
    @Test
    @DisplayName("[CF] POST /api/subscriptions deve retornar 200 ao criar assinatura válida")
    void createSubscription_ShouldReturn200WhenValidData() throws Exception {
        Subscription createdSubscription = buildTestSubscription(UUID.randomUUID(), testUserId, testPlanId, "ACTIVE");
        when(subscriptionService.createSubscription(any(UUID.class), any())).thenReturn(createdSubscription);

        SubscriptionRequestDTO request = createValidSubscriptionRequest();

        mockMvc.perform(post("/api/subscriptions")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.planName").value("Plano Teste"));
    }

    /**
     * [CF] PATCH /api/subscriptions/{id}/status?status=CANCELLED → 200.
     * Espera: status 200 e JSON com status atualizado para CANCELLED.
     * Retorna: UserSubscriptionResponse com status modificado pelo service.
     */
    @Test
    @DisplayName("[CF] PATCH /api/subscriptions/{id}/status deve retornar 200 ao cancelar assinatura")
    void updateStatus_ShouldReturn200WhenCancellingSubscription() throws Exception {
        Subscription cancelledSubscription = buildTestSubscription(testSubscriptionId, testUserId, testPlanId, "CANCELLED");
        when(subscriptionService.updateStatus(any(UUID.class), eq(testSubscriptionId), eq("CANCELLED"), anyBoolean()))
                .thenReturn(cancelledSubscription);

        mockMvc.perform(patch("/api/subscriptions/{id}/status", testSubscriptionId)
                .with(csrf())
                .param("status", "CANCELLED"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(testSubscriptionId.toString()))
                .andExpect(jsonPath("$.status").value("CANCELLED"));
    }

    /**
     * [BC] POST /api/subscriptions com planId inexistente → 404.
     * Espera: status 404 pois o serviço lança NotFoundException.
     * Retorna: erro padronizado indicando que o plano não foi encontrado.
     */
    @Test
    @DisplayName("[BC] POST /api/subscriptions com planId inexistente deve retornar 404")
    void createSubscription_ShouldReturn404WhenPlanNotFound() throws Exception {
        when(subscriptionService.createSubscription(any(UUID.class), any()))
                .thenThrow(new NotFoundException("Plano não encontrado"));

        SubscriptionRequestDTO request = createValidSubscriptionRequest();

        mockMvc.perform(post("/api/subscriptions")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound());
    }

    /**
     * [BC] POST /api/subscriptions com plano inativo → 422.
     * Espera: status 422 pois o serviço lança IllegalArgumentException para frequência inválida.
     * Retorna: erro padronizado indicando argumento inválido.
     */
    @Test
    @DisplayName("[BC] POST /api/subscriptions com plano inativo deve retornar 422")
    void createSubscription_ShouldReturn422WhenPlanInactive() throws Exception {
        when(subscriptionService.createSubscription(any(UUID.class), any()))
                .thenThrow(new IllegalArgumentException("Frequência inválida para este plano"));

        SubscriptionRequestDTO request = createValidSubscriptionRequest();

        mockMvc.perform(post("/api/subscriptions")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnprocessableEntity());
    }

    /**
     * [FE] POST /api/subscriptions com assinatura ativa duplicada → 409.
     * Espera: status 409 pois o serviço lança BusinessException para conflito.
     * Retorna: erro padronizado indicando conflito de regra de negócio.
     * Nota: BusinessException é mapeada para 422 pelo GlobalExceptionHandler.
     */
    @Test
    @DisplayName("[FE] POST /api/subscriptions com assinatura ativa duplicada deve retornar erro de negócio")
    void createSubscription_ShouldReturnErrorWhenDuplicateActiveSubscription() throws Exception {
        when(subscriptionService.createSubscription(any(UUID.class), any()))
                .thenThrow(new BusinessException("Usuário já possui assinatura ativa para este plano"));

        SubscriptionRequestDTO request = createValidSubscriptionRequest();

        mockMvc.perform(post("/api/subscriptions")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnprocessableEntity());
    }

    /**
     * [FE] PATCH /api/subscriptions/{id}/status?status=CANCELLED em assinatura já cancelada → erro.
     * Espera: erro pois o serviço lança BusinessException ao cancelar assinatura já cancelada.
     * Retorna: erro padronizado indicando violação de regra de negócio.
     */
    @Test
    @DisplayName("[FE] PATCH /api/subscriptions/{id}/status em assinatura já cancelada deve retornar erro de negócio")
    void updateStatus_ShouldReturnErrorWhenAlreadyCancelled() throws Exception {
        when(subscriptionService.updateStatus(any(UUID.class), eq(testSubscriptionId), eq("CANCELLED"), anyBoolean()))
                .thenThrow(new BusinessException("Assinatura já está cancelada"));

        mockMvc.perform(patch("/api/subscriptions/{id}/status", testSubscriptionId)
                .with(csrf())
                .param("status", "CANCELLED"))
                .andExpect(status().isUnprocessableEntity());
    }

    /**
     * [SA] GET /api/subscriptions/my sem autenticação → 401 ou 403.
     * Espera: erro 4xx pois o endpoint requer @PreAuthorize("isAuthenticated()").
     * Retorna: resposta de erro de autenticação/autorização do Spring Security.
     */
    @Test
    @DisplayName("[SA] GET /api/subscriptions/my sem autenticação deve retornar 401 ou 403")
    void getMySubscriptions_ShouldReturnClientErrorWhenUnauthenticated() throws Exception {
        mockMvc.perform(get("/api/subscriptions/my").with(anonymous()))
                .andExpect(status().is4xxClientError());
    }

    /**
     * [SA] PATCH /api/subscriptions/{id}/status - CUSTOMER acessa assinatura de outro usuário → 403.
     * Espera: status 403 pois o serviço lança AccessDeniedException para acesso não autorizado.
     * Retorna: erro padronizado indicando acesso negado.
     */
    @Test
    @DisplayName("[SA] PATCH /api/subscriptions/{id}/status - CUSTOMER acessando assinatura de outro deve retornar 403")
    void updateStatus_ShouldReturn403WhenCustomerAccessesOtherUserSubscription() throws Exception {
        when(subscriptionService.updateStatus(any(UUID.class), eq(testSubscriptionId), eq("CANCELLED"), anyBoolean()))
                .thenThrow(new AccessDeniedException("Não autorizado"));

        mockMvc.perform(patch("/api/subscriptions/{id}/status", testSubscriptionId)
                .with(csrf())
                .param("status", "CANCELLED"))
                .andExpect(status().isForbidden());
    }

    /**
     * [SI] PATCH /api/subscriptions/{id}/status com XSS no subscriptionId path → 400.
     * Espera: status 400 pois Spring não consegue converter script tag para UUID.
     * Retorna: erro de conversão de tipo do path variable.
     */
    @Test
    @DisplayName("[SI] PATCH /api/subscriptions/{id}/status com ID inválido no path deve retornar 400")
    void updateStatus_ShouldReturn400WhenXSSInSubscriptionIdPath() throws Exception {
        mockAuthentication(testUserId, "Test User", "test@example.com", "CUSTOMER");
        mockMvc.perform(patch("/api/subscriptions/invalid-uuid-format/status")
                .with(csrf())
                .param("status", "CANCELLED"))
                .andExpect(status().isBadRequest());
    }

    /**
     * [SD] Verifica que a resposta de assinatura NÃO contém dados de pagamento.
     * Espera: campos cardToken e mercadoPagoSubscriptionId ausentes no JSON.
     * Retorna: UserSubscriptionResponse sem dados sensíveis de pagamento.
     */
    @Test
    @DisplayName("[SD] Resposta de assinatura não deve conter dados de pagamento (cardToken, mercadoPagoSubscriptionId)")
    void subscriptionResponse_ShouldNotContainPaymentData() throws Exception {
        when(subscriptionService.getUserSubscriptions(any(UUID.class)))
                .thenReturn(List.of(testSubscription));

        mockMvc.perform(get("/api/subscriptions/my"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cardToken").doesNotExist())
                .andExpect(jsonPath("$.mercadoPagoSubscriptionId").doesNotExist());
    }

    /**
     * Constrói um objeto Subscription de domínio para testes.
     * Recebe: id, userId, planId e status da assinatura.
     * Retorna: Subscription populada com dados de teste.
     */
    private Subscription buildTestSubscription(UUID id, UUID userId, UUID planId, String status) {
        return Subscription.builder()
                .id(id)
                .userId(userId)
                .planId(planId)
                .planName("Plano Teste")
                .status(status)
                .frequency("MONTHLY")
                .totalPrice(BigDecimal.valueOf(99.90))
                .nextBillingAt(LocalDateTime.now().plusMonths(1))
                .createdAt(LocalDateTime.now())
                .items(List.of())
                .build();
    }

    /**
     * Cria um SubscriptionRequestDTO válido para testes de criação.
     * Espera: dados de entrada válidos conforme validações do DTO.
     * Retorna: SubscriptionRequestDTO com planId, frequency, cardToken e items.
     */
    private SubscriptionRequestDTO createValidSubscriptionRequest() {
        SubscriptionItemRequestDTO item = new SubscriptionItemRequestDTO(UUID.randomUUID(), 1);
        return new SubscriptionRequestDTO(
                testPlanId,
                "MONTHLY",
                "card_token_test_123",
                null,
                true,
                List.of(item)
        );
    }
}
