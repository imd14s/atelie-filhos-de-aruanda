package com.atelie.ecommerce.api.affiliate;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.atelie.ecommerce.application.dto.affiliate.AffiliateRequest;
import com.atelie.ecommerce.domain.affiliate.model.Affiliate;
import com.atelie.ecommerce.domain.affiliate.model.AffiliateStatus;
import com.atelie.ecommerce.domain.affiliate.repository.AffiliateRepository;
import com.atelie.ecommerce.domain.auth.UserRepository;
import com.atelie.ecommerce.domain.auth.model.Role;
import com.atelie.ecommerce.domain.auth.model.User;
import com.fasterxml.jackson.databind.ObjectMapper;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
@WithMockUser
class AffiliatePublicControllerDDTTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private AffiliateRepository affiliateRepository;

    @Autowired
    private UserRepository userRepository;

    private User customerUser;

    @BeforeEach
    void setUp() {
        customerUser = new User();
        customerUser.setId(UUID.randomUUID());
        customerUser.setName("Public Customer");
        customerUser.setEmail("public" + UUID.randomUUID() + "@customer.com");
        customerUser.setPassword("password123");
        customerUser.setRole(Role.CUSTOMER);
        customerUser = userRepository.save(customerUser);
    }

    // ================================================================
    // [CF] Core Functionality Tests
    // ================================================================

    @Test
    @DisplayName("CF01: POST /api/affiliate/apply - Solicitar adesão deve retornar 201")
    void apply_ShouldReturn201_WhenValidRequest() throws Exception {
        AffiliateRequest request = new AffiliateRequest(
                customerUser.getId(),
                customerUser.getName(),
                customerUser.getEmail()
        );

        mockMvc.perform(post("/api/affiliate/apply")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andDo(print())
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.userId").value(customerUser.getId().toString()))
                .andExpect(jsonPath("$.code").exists())
                .andExpect(jsonPath("$.status").value("PENDING"));
    }

    @Test
    @DisplayName("CF02: GET /api/affiliate/{code}/validate - Validar codigo existente deve retornar 200")
    void validate_ShouldReturn200_WhenCodeExists() throws Exception {
        User newUser = new User();
        newUser.setId(UUID.randomUUID());
        newUser.setName("Validator User");
        newUser.setEmail("validator" + UUID.randomUUID() + "@test.com");
        newUser.setPassword("password123");
        newUser.setRole(Role.CUSTOMER);
        newUser = userRepository.save(newUser);

        String uniqueCode = "VALID_" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        Affiliate affiliate = Affiliate.builder()
            .id(UUID.randomUUID())
            .userId(newUser.getId())
            .name(newUser.getName())
            .email(newUser.getEmail())
            .code(uniqueCode)
            .status(AffiliateStatus.APPROVED)
            .commissionRate(java.math.BigDecimal.valueOf(10.0))
            .appliedAt(java.time.LocalDateTime.now())
            .createdAt(java.time.LocalDateTime.now())
            .updatedAt(java.time.LocalDateTime.now())
            .build();
        affiliateRepository.save(affiliate);

        mockMvc.perform(get("/api/affiliate/" + uniqueCode + "/validate"))
            .andDo(print())
            .andExpect(status().isOk());
    }

    // ================================================================
    // [BC] Boundary Tests
    // ================================================================

    @Test
    @DisplayName("BC01: GET /api/affiliate/{code}/validate - Codigo inexistente deve retornar 404")
    void validate_ShouldReturn404_WhenCodeDoesNotExist() throws Exception {
        mockMvc.perform(get("/api/affiliate/NON_EXISTENT_CODE/validate"))
                .andDo(print())
                .andExpect(status().isNotFound())
                .andExpect(content().string(containsString("Affiliate not found")));
    }

    // ================================================================
    // [FE] Functional Error Tests
    // ================================================================

    @Test
    @DisplayName("FE01: POST /api/affiliate/apply - Ja afiliado deve retornar 422")
    void apply_ShouldReturn422_WhenUserIsAlreadyAffiliate() throws Exception {
        // Setup existing affiliate
        Affiliate affiliate = Affiliate.builder()
                .id(UUID.randomUUID())
                .userId(customerUser.getId())
                .name(customerUser.getName())
                .email(customerUser.getEmail())
                .code("FIRST_CODE")
                .status(AffiliateStatus.APPROVED)
                .commissionRate(java.math.BigDecimal.valueOf(10.0))
                .appliedAt(java.time.LocalDateTime.now())
                .createdAt(java.time.LocalDateTime.now())
                .updatedAt(java.time.LocalDateTime.now())
                .build();
        affiliateRepository.save(affiliate);

        AffiliateRequest request = new AffiliateRequest(
                customerUser.getId(),
                "Other Name",
                "other@email.com"
        );

        mockMvc.perform(post("/api/affiliate/apply")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andDo(print())
                .andExpect(status().isUnprocessableEntity());
    }

    // ================================================================
    // [SI] Security Injection Tests
    // ================================================================

    @Test
    @DisplayName("SI01: POST /api/affiliate/apply - SQL Injection check")
    void apply_ShouldHandlePotentialSqlInjection() throws Exception {
        AffiliateRequest request = new AffiliateRequest(
                UUID.randomUUID(),
                "name'); DROP TABLE affiliates; --",
                "sql@injection.com"
        );

        mockMvc.perform(post("/api/affiliate/apply")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andDo(print())
                .andExpect(status().isCreated());
    }

    @Test
    @DisplayName("SI02: POST /api/affiliate/apply - XSS Injection check")
    void apply_ShouldHandlePotentialXssInjection() throws Exception {
        AffiliateRequest request = new AffiliateRequest(
                UUID.randomUUID(),
                "<script>alert('xss')</script>",
                "xss@test.com"
        );

        mockMvc.perform(post("/api/affiliate/apply")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andDo(print())
                .andExpect(status().isCreated());
    }

    // ================================================================
    // [SA] Security Access Tests
    // ================================================================

    @Test
    @DisplayName("SA01: GET /api/affiliate/{code}/validate - Public access allowed")
    void validate_ShouldAllowPublicAccess() throws Exception {
        mockMvc.perform(get("/api/affiliate/SOME_CODE/validate"))
                .andExpect(status().isNotFound());
    }
}
