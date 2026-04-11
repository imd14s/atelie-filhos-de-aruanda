package com.atelie.ecommerce.api.affiliate;

import com.atelie.ecommerce.application.dto.affiliate.AffiliateCreateRequest;
import com.atelie.ecommerce.application.dto.affiliate.AffiliateUpdateRequest;
import com.atelie.ecommerce.domain.auth.model.User;
import com.atelie.ecommerce.domain.auth.UserRepository;
import com.atelie.ecommerce.domain.affiliate.model.Affiliate;
import com.atelie.ecommerce.domain.affiliate.model.AffiliateStatus;
import com.atelie.ecommerce.domain.affiliate.repository.AffiliateRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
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

import java.math.BigDecimal;
import java.util.UUID;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.hamcrest.Matchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
@DisplayName("AdminAffiliateController - DDT Coverage Tests")
public class AdminAffiliateControllerDDTTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private AffiliateRepository affiliateRepository;

    private User testUser;
    private Affiliate testAffiliate;

    @BeforeEach
    void setUp() {
        testUser = new User();
        testUser.setId(UUID.randomUUID());
        testUser.setName("Test User");
        testUser.setEmail("test@atelie.com");
        testUser.setPassword("test_password");
        testUser.setDocument("12345678900");
        testUser.setDocumentType("CPF");
        testUser.setRole(com.atelie.ecommerce.domain.auth.model.Role.CUSTOMER);
        testUser.setActive(true);
        testUser = userRepository.save(testUser);

        testAffiliate = Affiliate.builder()
                .id(UUID.randomUUID())
                .userId(testUser.getId())
                .name(testUser.getName())
                .email(testUser.getEmail())
                .status(AffiliateStatus.APPROVED)
                .code("TEST_AFFILIATE")
                .commissionRate(new BigDecimal("10.00"))
                .bankCode("001")
                .bankAgency("1234")
                .bankAccount("5678-9")
                .bankAccountType("CHECKING")
                .pixKey("test@atelie.com")
                .build();
        testAffiliate = affiliateRepository.save(testAffiliate);
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("POST /api/admin/affiliates - Success (New User + Affiliate)")
    void create_ShouldCreateUserAndAffiliate_WhenValid() throws Exception {
        AffiliateCreateRequest request = new AffiliateCreateRequest(
                "New Affiliate",
                "new@affiliate.com",
                "98765432100",
                "NEW_CODE",
                new BigDecimal("15.00"),
                "237",
                "0001",
                "99999-9",
                "CHECKING",
                "new@pix.com"
        );

        mockMvc.perform(post("/api/admin/affiliates")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("New Affiliate"))
                .andExpect(jsonPath("$.code").value("NEW_CODE"))
                .andExpect(jsonPath("$.document").value("98765432100"))
                .andExpect(jsonPath("$.bankCode").value("237"));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("PATCH /api/admin/affiliates/{id} - Success (Update all fields)")
    void update_ShouldUpdateAllFields_WhenValid() throws Exception {
        AffiliateUpdateRequest request = new AffiliateUpdateRequest(
                "Updated Name",
                "updated@email.com",
                "11122233344",
                "UPDATED_CODE",
                new BigDecimal("20.00"),
                "341",
                "4321",
                "11111-1",
                "SAVINGS",
                "updated@pix.com",
                "SUSPENDED"
        );

        mockMvc.perform(patch("/api/admin/affiliates/{id}", testAffiliate.getId())
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Updated Name"))
                .andExpect(jsonPath("$.status").value("SUSPENDED"))
                .andExpect(jsonPath("$.bankCode").value("341"))
                .andExpect(jsonPath("$.document").value("11122233344"));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("GET /api/admin/affiliates/{id} - Should return full DTO including bank info")
    void getById_ShouldReturnFullData() throws Exception {
        mockMvc.perform(get("/api/admin/affiliates/{id}", testAffiliate.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value(testUser.getName()))
                .andExpect(jsonPath("$.bankCode").value("001"))
                .andExpect(jsonPath("$.pixKey").value("test@atelie.com"))
                .andExpect(jsonPath("$.document").value("12345678900"));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("GET /api/admin/affiliates - Should return page with documents")
    void getAll_ShouldReturnAffiliatesWithDocuments() throws Exception {
        mockMvc.perform(get("/api/admin/affiliates"))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].name").value(hasItem(testUser.getName())))
                .andExpect(jsonPath("$.content[*].document").value(hasItem("12345678900")));
    }
}
