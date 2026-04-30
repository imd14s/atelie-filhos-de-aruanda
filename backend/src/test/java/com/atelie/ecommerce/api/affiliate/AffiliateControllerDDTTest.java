package com.atelie.ecommerce.api.affiliate;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.atelie.ecommerce.application.dto.affiliate.AffiliateSupportMessageRequest;
import com.atelie.ecommerce.application.security.UserPrincipal;
import com.atelie.ecommerce.domain.affiliate.model.Affiliate;
import com.atelie.ecommerce.domain.affiliate.model.AffiliateCoupon;
import com.atelie.ecommerce.domain.affiliate.model.AffiliateStatus;
import com.atelie.ecommerce.domain.affiliate.repository.AffiliateCouponRepository;
import com.atelie.ecommerce.domain.affiliate.repository.AffiliateRepository;
import com.atelie.ecommerce.domain.auth.UserRepository;
import com.atelie.ecommerce.domain.auth.model.Role;
import com.atelie.ecommerce.domain.auth.model.User;
import com.atelie.ecommerce.domain.marketing.model.Coupon.CouponType;
import com.atelie.ecommerce.infrastructure.persistence.marketing.JpaCouponRepository;
import com.atelie.ecommerce.infrastructure.persistence.marketing.entity.CouponEntity;
import com.fasterxml.jackson.databind.ObjectMapper;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
@DisplayName("AffiliateController - DDT Coverage Tests (Dashboard)")
public class AffiliateControllerDDTTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private AffiliateRepository affiliateRepository;

    @Autowired
    private AffiliateCouponRepository affiliateCouponRepository;

    @Autowired
    private JpaCouponRepository couponRepository;

    private User affiliateUser;
    private CouponEntity marketingCoupon;

    @BeforeEach
    void setUp() {
        affiliateUser = new User();
        affiliateUser.setId(UUID.randomUUID());
        affiliateUser.setName("Affiliate User");
        affiliateUser.setEmail("affiliate@atelie.com");
        affiliateUser.setPassword("password123");
        affiliateUser.setDocument("12345678901");
        affiliateUser.setDocumentType("CPF");
        affiliateUser.setRole(Role.CUSTOMER);
        affiliateUser.setActive(true);
        affiliateUser.setRole(Role.CUSTOMER);
        affiliateUser = userRepository.save(affiliateUser);

        marketingCoupon = CouponEntity.builder()
            .id(UUID.randomUUID())
            .code("AFF_COUPON_TEST")
            .type(CouponType.PERCENTAGE)
            .value(new BigDecimal("5.00"))
            .active(true)
            .usageLimit(100)
            .usedCount(0)
            .build();
        marketingCoupon = couponRepository.save(marketingCoupon);

        Affiliate affiliate = Affiliate.builder()
            .id(UUID.randomUUID())
            .userId(affiliateUser.getId())
            .name(affiliateUser.getTitle())
            .email(affiliateUser.getEmail())
            .status(AffiliateStatus.APPROVED)
            .code("APPROVED_CODE")
            .commissionRate(new BigDecimal("10.00"))
            .bankCode("001")
            .bankAgency("1234")
            .bankAccount("56789")
            .bankAccountType("CHECKING")
            .pixKey("affiliate@atelie.com")
            .build();
        affiliate = affiliateRepository.save(affiliate);

        AffiliateCoupon affiliateCoupon = AffiliateCoupon.builder()
            .id(UUID.randomUUID())
            .affiliateId(affiliate.getId())
            .couponId(marketingCoupon.getId())
            .discountPercentage(new BigDecimal("10.00"))
            .build();
        affiliateCouponRepository.save(affiliateCoupon);
    }

    private void mockAuthentication(User authenticatedUser, String roleName) {
        UserPrincipal principal = new UserPrincipal(authenticatedUser.getId().toString(), authenticatedUser.getTitle(), authenticatedUser.getEmail(), 
            authenticatedUser.getPassword(), authenticatedUser.getPhotoUrl(), true, 
            List.of(new SimpleGrantedAuthority(roleName.toUpperCase())), false, 
            authenticatedUser.getCellphone(), authenticatedUser.getDocument(), authenticatedUser.getDocumentType(), authenticatedUser.getBirthDate(), authenticatedUser.getGender());
        
        Authentication auth = new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities());
        SecurityContextHolder.getContext().setAuthentication(auth);
    }

    @Test
    @WithMockUser(username = "affiliate@atelie.com", roles = "CUSTOMER")
    @DisplayName("CF01: GET /api/affiliate/profile - Perfil do criador autenticado deve retornar 200")
    void getProfile_ShouldReturnAffiliateProfile_WhenUserIsAffiliate() throws Exception {
        mockAuthentication(affiliateUser, "CUSTOMER");
        mockMvc.perform(get("/api/affiliate/profile"))
            .andDo(print())
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.name").value(affiliateUser.getTitle()))
            .andExpect(jsonPath("$.email").value(affiliateUser.getEmail()))
            .andExpect(jsonPath("$.status").value("APPROVED"))
            .andExpect(jsonPath("$.code").value("APPROVED_CODE"));
    }

    @Test
    @WithMockUser(username = "affiliate@atelie.com", roles = "CUSTOMER")
    @DisplayName("CF02: GET /api/affiliate/metrics - Metricas do criador deve retornar 200")
    void getMetrics_ShouldReturnAffiliateMetrics_WhenUserIsAffiliate() throws Exception {
        mockAuthentication(affiliateUser, "CUSTOMER");
        mockMvc.perform(get("/api/affiliate/metrics"))
            .andDo(print())
            .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(username = "affiliate@atelie.com", roles = "CUSTOMER")
    @DisplayName("CF03: GET /api/affiliate/commissions - Comissoes do criador devem retornar 200")
    void getCommissions_ShouldReturnCommissions_WhenUserIsAffiliate() throws Exception {
        mockAuthentication(affiliateUser, "CUSTOMER");
        mockMvc.perform(get("/api/affiliate/commissions"))
            .andDo(print())
            .andExpect(status().isOk())
            .andExpect(jsonPath("$").isArray());
    }

    @Test
    @WithMockUser(username = "affiliate@atelie.com", roles = "CUSTOMER")
    @DisplayName("CF04: GET /api/affiliate/coupon - Cupom do criador deve retornar 200")
    void getCoupon_ShouldReturnAffiliateCoupon_WhenUserIsAffiliate() throws Exception {
        mockAuthentication(affiliateUser, "CUSTOMER");
        mockMvc.perform(get("/api/affiliate/coupon"))
            .andDo(print())
            .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(username = "affiliate@atelie.com", roles = "CUSTOMER")
    @DisplayName("CF05: POST /api/affiliate/support/message - Enviar mensagem de suporte deve retornar 202")
    void sendMessage_ShouldAcceptSupportMessage_WhenUserIsAffiliate() throws Exception {
        mockAuthentication(affiliateUser, "CUSTOMER");
        AffiliateSupportMessageRequest request = new AffiliateSupportMessageRequest(null, "Test message content");

        mockMvc.perform(post("/api/affiliate/support/message")
            .with(csrf())
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(request)))
            .andDo(print())
            .andExpect(status().isAccepted());
    }

    @Test
    @DisplayName("SA01: GET /api/affiliate/profile - Usuario nao autenticado deve retorna 401 ou 403")
    void getProfile_ShouldReturn401_WhenUserNotAuthenticated() throws Exception {
        mockMvc.perform(get("/api/affiliate/profile"))
            .andDo(print())
            .andExpect(status().is4xxClientError());
    }

    @Test
    @WithMockUser(username = "customer@atelie.com", roles = "CUSTOMER")
    @DisplayName("SA02: GET /api/affiliate/profile - CUSTOMER tenta acessar rota de criador deve retornar 403")
    void getProfile_ShouldReturn403_WhenUserIsCustomer() throws Exception {
        User customerUser = new User();
        customerUser.setId(UUID.randomUUID());
        customerUser.setName("Customer Only");
        customerUser.setEmail("customer@atelie.com");
        customerUser.setPassword("password123");
        customerUser.setRole(Role.CUSTOMER);
        customerUser.setActive(true);
        customerUser.setDocument("98765432109");
        customerUser.setDocumentType("CPF");
        customerUser = userRepository.save(customerUser);

        mockAuthentication(customerUser, "CUSTOMER");
        mockMvc.perform(get("/api/affiliate/profile"))
            .andDo(print())
            .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "suspended@atelie.com", roles = "AFFILIATE")
    @DisplayName("FE01: GET /api/affiliate/profile - Criador com status SUSPENDED tenta acessar deve retornar 403")
    void getProfile_ShouldReturn403_WhenAffiliateIsSuspended() throws Exception {
        User suspendedUser = new User();
        suspendedUser.setId(UUID.randomUUID());
        suspendedUser.setName("Suspended User");
        suspendedUser.setEmail("suspended@atelie.com");
        suspendedUser.setPassword("password123");
        suspendedUser.setDocument("11122233344");
        suspendedUser.setDocumentType("CPF");
        suspendedUser.setRole(Role.CUSTOMER);
        suspendedUser.setActive(true);
        suspendedUser.setRole(Role.CUSTOMER);
        suspendedUser = userRepository.save(suspendedUser);

        Affiliate suspendedAff = Affiliate.builder()
            .id(UUID.randomUUID())
            .userId(suspendedUser.getId())
            .name("Suspended Affiliate")
            .email("suspended@atelie.com")
            .status(AffiliateStatus.SUSPENDED)
            .code("SUSPENDED_AFF")
            .commissionRate(new BigDecimal("5.00"))
            .bankCode("001")
            .bankAgency("1234")
            .bankAccount("99999")
            .bankAccountType("CHECKING")
            .pixKey("suspended@atelie.com")
            .build();
        affiliateRepository.save(suspendedAff);

        mockAuthentication(suspendedUser, "CUSTOMER");
        mockMvc.perform(get("/api/affiliate/profile"))
            .andDo(print())
            .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "pending@atelie.com", roles = "AFFILIATE")
    @DisplayName("FE02: GET /api/affiliate/metrics - Criador com status PENDING tenta acessar metricas deve retornar 403")
    void getMetrics_ShouldReturn403_WhenAffiliateIsPending() throws Exception {
        User pendingUser = new User();
        pendingUser.setId(UUID.randomUUID());
        pendingUser.setName("Pending User");
        pendingUser.setEmail("pending@atelie.com");
        pendingUser.setPassword("password123");
        pendingUser.setDocument("44455566677");
        pendingUser.setDocumentType("CPF");
        pendingUser.setRole(Role.CUSTOMER);
        pendingUser.setActive(true);
        pendingUser.setRole(Role.CUSTOMER);
        pendingUser = userRepository.save(pendingUser);

        Affiliate pendingAff = Affiliate.builder()
            .id(UUID.randomUUID())
            .userId(pendingUser.getId())
            .name("Pending Affiliate User")
            .email("pending@atelie.com")
            .status(AffiliateStatus.PENDING)
            .code("PENDING_USER_CODE")
            .commissionRate(new BigDecimal("5.00"))
            .bankCode("001")
            .bankAgency("1234")
            .bankAccount("88888")
            .bankAccountType("CHECKING")
            .pixKey("pending@atelie.com")
            .build();
        affiliateRepository.save(pendingAff);

        mockAuthentication(pendingUser, "CUSTOMER");
        mockMvc.perform(get("/api/affiliate/metrics"))
            .andDo(print())
            .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "affiliate@atelie.com", roles = "CUSTOMER")
    @DisplayName("SI01: POST /api/affiliate/support/message - XSS no campo de mensagem deve ser rejeitado com 422")
    void sendMessage_ShouldRejectXSSInMessage_WhenContainsScript() throws Exception {
        mockAuthentication(affiliateUser, "CUSTOMER");
        AffiliateSupportMessageRequest request = new AffiliateSupportMessageRequest(null, "<script>alert('XSS')</script>");

        mockMvc.perform(post("/api/affiliate/support/message")
            .with(csrf())
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(request)))
            .andDo(print())
            .andExpect(status().isUnprocessableEntity());
    }
}
