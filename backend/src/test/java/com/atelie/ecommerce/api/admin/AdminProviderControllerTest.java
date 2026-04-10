package com.atelie.ecommerce.api.admin;

import com.atelie.ecommerce.api.admin.mapper.ServiceProviderMapper;
import com.atelie.ecommerce.application.dto.admin.ServiceProviderRequest;
import com.atelie.ecommerce.application.dto.admin.ServiceProviderResponse;
import com.atelie.ecommerce.application.dto.common.StatusUpdateRequest;
import com.atelie.ecommerce.application.service.admin.AdminProviderService;
import com.atelie.ecommerce.application.security.UserPrincipal;
import com.atelie.ecommerce.domain.service.model.ServiceProvider;
import com.atelie.ecommerce.domain.service.model.ServiceType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.data.domain.*;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;

import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * DDT Tests for AdminProviderController - Service Provider Management
 * 
 * Coverage:
 * - [Happy Path] List all providers
 * - [Happy Path] Get provider by ID
 * - [Happy Path] Create provider
 * - [Happy Path] Update provider
 * - [Happy Path] Patch provider status
 * - [Happy Path] Delete provider
 * - [Security] Unauthorized access blocked
 * - [Edge Case] Empty provider list
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AdminProviderControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private AdminProviderService providerService;

    @MockBean
    private ServiceProviderMapper mapper;

    private UserPrincipal adminPrincipal;
    private UserPrincipal customerPrincipal;

    @BeforeEach
    void setUp() {
        adminPrincipal = UserPrincipal.create(
            "admin-id",
            "Admin User",
            "admin@test.com",
            "img.png",
            List.of(new SimpleGrantedAuthority("ROLE_ADMIN")),
            false
        );

        customerPrincipal = UserPrincipal.create(
            "customer-id",
            "Customer User",
            "customer@test.com",
            "img.png",
            List.of(new SimpleGrantedAuthority("ROLE_CUSTOMER")),
            false
        );
    }

    private void mockAuthentication(UserPrincipal principal) {
        Authentication auth = new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities());
        SecurityContextHolder.getContext().setAuthentication(auth);
    }

    private ServiceProvider createMockProvider(UUID id, String name, ServiceType type) {
        ServiceProvider provider = mock(ServiceProvider.class);
        when(provider.getId()).thenReturn(id);
        when(provider.getName()).thenReturn(name);
        when(provider.getServiceType()).thenReturn(type);
        when(provider.getCode()).thenReturn("PROVIDER_" + id.toString().substring(0, 8));
        when(provider.isEnabled()).thenReturn(true);
        return provider;
    }

    private ServiceProviderResponse createMockResponse(UUID id, String name) {
        return ServiceProviderResponse.builder()
            .id(id)
            .name(name)
            .serviceType(ServiceType.SHIPPING)
            .code("TEST")
            .enabled(true)
            .build();
    }

    /**
     * DDT Test Data: Provider List Scenarios
     */
    static Stream<Arguments> providerListScenarios() {
        UUID providerId1 = UUID.randomUUID();
        UUID providerId2 = UUID.randomUUID();
        
        return Stream.of(
            Arguments.of(
                "Happy Path - List with multiple providers",
                new PageImpl<>(List.of(
                    createMockProviderForList(providerId1, "Shipping Provider", ServiceType.SHIPPING),
                    createMockProviderForList(providerId2, "Payment Provider", ServiceType.PAYMENT)
                )),
                2
            ),
            Arguments.of(
                "Edge Case - Empty provider list",
                new PageImpl<>(List.of()),
                0
            ),
            Arguments.of(
                "Happy Path - Single provider in list",
                new PageImpl<>(List.of(
                    createMockProviderForList(providerId1, "Solo Provider", ServiceType.SHIPPING)
                )),
                1
            )
        );
    }

    private static ServiceProvider createMockProviderForList(UUID id, String name, ServiceType type) {
        ServiceProvider provider = mock(ServiceProvider.class);
        when(provider.getId()).thenReturn(id);
        when(provider.getName()).thenReturn(name);
        when(provider.getServiceType()).thenReturn(type);
        return provider;
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("providerListScenarios")
    @DisplayName("GET /api/admin/providers - DDT scenarios")
    void listAll_ShouldReturnCorrectData(
            String description,
            Page<ServiceProvider> mockProviders,
            int expectedSize
    ) throws Exception {
        mockAuthentication(adminPrincipal);
        
        when(providerService.findAll(any(Pageable.class))).thenReturn(mockProviders);
        
        for (ServiceProvider provider : mockProviders) {
            when(mapper.toResponse(provider))
                .thenReturn(createMockResponse(provider.getId(), provider.getName()));
        }

        mockMvc.perform(get("/api/admin/providers"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content").isArray())
            .andExpect(jsonPath("$.content.length()").value(expectedSize));

        verify(providerService, times(1)).findAll(any(Pageable.class));
    }

    @Test
    @DisplayName("GET /api/admin/providers/{id} - Should return provider by ID")
    void getById_ShouldSucceed() throws Exception {
        mockAuthentication(adminPrincipal);
        UUID providerId = UUID.randomUUID();
        
        ServiceProvider mockProvider = createMockProvider(providerId, "Test Provider", ServiceType.SHIPPING);
        ServiceProviderResponse mockResponse = createMockResponse(providerId, "Test Provider");
        
        when(providerService.findById(providerId)).thenReturn(mockProvider);
        when(mapper.toResponse(mockProvider)).thenReturn(mockResponse);

        mockMvc.perform(get("/api/admin/providers/{id}", providerId))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(providerId.toString()));

        verify(providerService, times(1)).findById(providerId);
    }

    @Test
    @DisplayName("POST /api/admin/providers - Should create provider")
    void create_ShouldSucceed() throws Exception {
        mockAuthentication(adminPrincipal);
        UUID providerId = UUID.randomUUID();
        
        ServiceProvider mockProvider = createMockProvider(providerId, "New Provider", ServiceType.SHIPPING);
        ServiceProviderResponse mockResponse = createMockResponse(providerId, "New Provider");
        
        when(providerService.create(any())).thenReturn(mockProvider);
        when(mapper.toResponse(mockProvider)).thenReturn(mockResponse);

        String requestBody = "{\"name\":\"New Provider\",\"serviceType\":\"SHIPPING\",\"code\":\"NEW\",\"priority\":1,\"driverKey\":\"driver\",\"healthEnabled\":true,\"enabled\":true}";

        mockMvc.perform(post("/api/admin/providers")
                .contentType(MediaType.APPLICATION_JSON)
                .content(requestBody))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.id").value(providerId.toString()));

        verify(providerService, times(1)).create(any());
    }

    @Test
    @DisplayName("PUT /api/admin/providers/{id} - Should update provider")
    void update_ShouldSucceed() throws Exception {
        mockAuthentication(adminPrincipal);
        UUID providerId = UUID.randomUUID();
        
        ServiceProvider mockProvider = createMockProvider(providerId, "Updated Provider", ServiceType.SHIPPING);
        ServiceProviderResponse mockResponse = createMockResponse(providerId, "Updated Provider");
        
        when(providerService.update(eq(providerId), any())).thenReturn(mockProvider);
        when(mapper.toResponse(mockProvider)).thenReturn(mockResponse);

        String requestBody = "{\"name\":\"Updated Provider\",\"serviceType\":\"SHIPPING\",\"code\":\"UPD\",\"priority\":1,\"driverKey\":\"driver\",\"healthEnabled\":true,\"enabled\":true}";

        mockMvc.perform(put("/api/admin/providers/{id}", providerId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(requestBody))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(providerId.toString()));

        verify(providerService, times(1)).update(eq(providerId), any());
    }

    @Test
    @DisplayName("PATCH /api/admin/providers/{id} - Should toggle provider status")
    void patch_ShouldToggleStatus() throws Exception {
        mockAuthentication(adminPrincipal);
        UUID providerId = UUID.randomUUID();
        
        ServiceProvider mockProvider = createMockProvider(providerId, "Provider", ServiceType.SHIPPING);
        ServiceProviderResponse mockResponse = createMockResponse(providerId, "Provider");
        
        when(providerService.toggle(providerId, false)).thenReturn(mockProvider);
        when(mapper.toResponse(mockProvider)).thenReturn(mockResponse);

        mockMvc.perform(patch("/api/admin/providers/{id}", providerId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":false}"))
            .andExpect(status().isOk());

        verify(providerService, times(1)).toggle(providerId, false);
    }

    @Test
    @DisplayName("DELETE /api/admin/providers/{id} - Should delete provider")
    void delete_ShouldSucceed() throws Exception {
        mockAuthentication(adminPrincipal);
        UUID providerId = UUID.randomUUID();
        
        doNothing().when(providerService).delete(providerId);

        mockMvc.perform(delete("/api/admin/providers/{id}", providerId))
            .andExpect(status().isNoContent());

        verify(providerService, times(1)).delete(providerId);
    }

    @Test
    @DisplayName("Security - GET /api/admin/providers - Should deny access for customer")
    void listAll_ShouldDenyAccessForCustomer() throws Exception {
        mockAuthentication(customerPrincipal);

        mockMvc.perform(get("/api/admin/providers"))
            .andExpect(status().isForbidden());

        verify(providerService, never()).findAll(any());
    }

    @Test
    @DisplayName("Security - POST /api/admin/providers - Should deny access for customer")
    void create_ShouldDenyAccessForCustomer() throws Exception {
        mockAuthentication(customerPrincipal);

        mockMvc.perform(post("/api/admin/providers")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Test\",\"serviceType\":\"SHIPPING\",\"code\":\"TEST\",\"priority\":1}"))
            .andExpect(status().isForbidden());

        verify(providerService, never()).create(any());
    }
}
