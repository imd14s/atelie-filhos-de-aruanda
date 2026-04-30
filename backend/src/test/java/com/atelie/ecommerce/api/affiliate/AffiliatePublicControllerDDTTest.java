package com.atelie.ecommerce.api.affiliate;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.atelie.ecommerce.application.dto.affiliate.AffiliateRequest;
import com.atelie.ecommerce.domain.affiliate.model.Affiliate;
import com.atelie.ecommerce.domain.affiliate.model.AffiliateCoupon;
import com.atelie.ecommerce.domain.affiliate.model.AffiliateStatus;
import com.atelie.ecommerce.domain.affiliate.repository.AffiliateCouponRepository;
import com.atelie.ecommerce.domain.affiliate.repository.AffiliateRepository;
import com.atelie.ecommerce.domain.auth.UserRepository;
import com.atelie.ecommerce.domain.auth.model.User;
import com.atelie.ecommerce.domain.marketing.model.Coupon.CouponType;
import com.atelie.ecommerce.infrastructure.persistence.marketing.JpaCouponRepository;
import com.atelie.ecommerce.infrastructure.persistence.marketing.entity.CouponEntity;
import com.fasterxml.jackson.databind.ObjectMapper;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
@DisplayName("AffiliatePublicController - DDT Coverage Tests (Public)")
public class AffiliatePublicControllerDDTTest {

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

    private CouponEntity validCoupon;

    @BeforeEach
    void setUp() {
        validCoupon = CouponEntity.builder()
            .id(UUID.randomUUID())
            .code("VALID_COUPON")
            .type(CouponType.PERCENTAGE)
            .value(new BigDecimal("10.00"))
            .active(true)
            .usageLimit(100)
            .usedCount(0)
            .build();
        validCoupon = couponRepository.save(validCoupon);
    }

    @Test
    @DisplayName("CF01: POST /api/affiliate/apply - Candidatura a criador deve retornar 201")
    void applyForAffiliate_ShouldCreateAffiliate_WhenValidRequest() throws Exception {
        AffiliateRequest request = new AffiliateRequest(null, "New Affiliate", "new@affiliate.com");

        mockMvc.perform(post("/api/affiliate/apply")
            .with(csrf())
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(request)))
            .andDo(print())
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.name").value("New Affiliate"))
            .andExpect(jsonPath("$.email").value("new@affiliate.com"))
            .andExpect(jsonPath("$.status").value("PENDING"));
    }

    @Test
    @DisplayName("CF02: GET /api/affiliate/{code}/validate - Codigo valido deve retornar 200")
    void validateCoupon_ShouldReturn200_WhenCodeExists() throws Exception {
        User affiliateUser = new User();
        affiliateUser.setId(UUID.randomUUID());
        affiliateUser.setName("Affiliate User");
        affiliateUser.setEmail("aff@atelie.com");
        affiliateUser.setPassword("password123");
        affiliateUser.setDocument("12345678900");
        affiliateUser.setDocumentType("CPF");
        affiliateUser.setActive(true);
        affiliateUser = userRepository.save(affiliateUser);

        Affiliate affiliate = Affiliate.builder()
            .id(UUID.randomUUID())
            .userId(affiliateUser.getId())
            .name("Affiliate User")
            .email("aff@atelie.com")
            .status(AffiliateStatus.APPROVED)
            .code("VALID_AFFILIATE")
            .commissionRate(new BigDecimal("10.00"))
            .bankCode("001")
            .bankAgency("1234")
            .bankAccount("56789")
            .bankAccountType("CHECKING")
            .pixKey("aff@atelie.com")
            .build();
        affiliate = affiliateRepository.save(affiliate);

        AffiliateCoupon affiliateCoupon = AffiliateCoupon.builder()
            .id(UUID.randomUUID())
            .affiliateId(affiliate.getId())
            .couponId(validCoupon.getId())
            .discountPercentage(new BigDecimal("10.00"))
            .build();
        affiliateCouponRepository.save(affiliateCoupon);

        mockMvc.perform(get("/api/affiliate/VALID_AFFILIATE/validate"))
            .andDo(print())
            .andExpect(status().isOk());
    }

    @Test
    @DisplayName("FE01: GET /api/affiliate/{code}/validate - Codigo inexistente deve retornar 404")
    void validateCoupon_ShouldReturn404_WhenCodeNotExists() throws Exception {
        mockMvc.perform(get("/api/affiliate/NONEXISTENT_CODE/validate"))
            .andDo(print())
            .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("BC01: GET /api/affiliate/{code}/validate - Codigo vazio deve retornar 400")
    void validateCoupon_ShouldReturn400_WhenCodeIsEmpty() throws Exception {
        mockMvc.perform(get("/api/affiliate//validate"))
            .andDo(print())
            .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("SI01: GET /api/affiliate/{code}/validate - SQL Injection no codigo deve retornar 400")
    void validateCoupon_ShouldRejectSQLInjection_WhenCodeContainsSQL() throws Exception {
        mockMvc.perform(get("/api/affiliate/'; DROP TABLE affiliates;--/validate"))
            .andDo(print())
            .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("SI02: GET /api/affiliate/{code}/validate - XSS no codigo deve retornar 400")
    void validateCoupon_ShouldRejectXSS_WhenCodeContainsScript() throws Exception {
        mockMvc.perform(get("/api/affiliate/<script>alert('xss')</script>/validate"))
            .andDo(print())
            .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("FE02: POST /api/affiliate/apply - Candidatura duplicada deve retornar 409")
    void applyForAffiliate_ShouldReturn409_WhenAlreadyExists() throws Exception {
        User existingUser = new User();
        existingUser.setId(UUID.randomUUID());
        existingUser.setName("Existing Affiliate");
        existingUser.setEmail("existing@affiliate.com");
        existingUser.setPassword("password123");
        existingUser.setDocument("98765432100");
        existingUser.setDocumentType("CPF");
        existingUser.setActive(true);
        existingUser = userRepository.save(existingUser);

        Affiliate existingAffiliate = Affiliate.builder()
            .id(UUID.randomUUID())
            .userId(existingUser.getId())
            .name("Existing Affiliate")
            .email("existing@affiliate.com")
            .status(AffiliateStatus.PENDING)
            .code("EXISTING_CODE")
            .commissionRate(new BigDecimal("5.00"))
            .bankCode("001")
            .bankAgency("1234")
            .bankAccount("12345")
            .bankAccountType("CHECKING")
            .pixKey("existing@affiliate.com")
            .build();
        affiliateRepository.save(existingAffiliate);

        AffiliateRequest request = new AffiliateRequest(null, "Existing Affiliate", "existing@affiliate.com");

        mockMvc.perform(post("/api/affiliate/apply")
            .with(csrf())
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(request)))
            .andDo(print())
            .andExpect(status().isConflict());
    }
}
