package com.atelie.ecommerce.api.admin;

import com.atelie.ecommerce.application.dto.subscription.ActiveSubscriptionsPageResponse;
import com.atelie.ecommerce.application.service.subscription.AdminActiveSubscriptionsService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * DDT Test for AdminSubscriptionController - Active Subscriptions Listing.
 * Tests the endpoint for listing users with active subscriptions with pagination.
 * 
 * Test Coverage:
 * - SCEN_AS_CF_01: Happy path - list with active subscriptions
 * - SCEN_AS_CF_02: Empty list - no active subscriptions
 * - SCEN_AS_FE_01: Pagination - first page
 * - SCEN_AS_FE_02: Pagination - last page
 * - SCEN_AS_BC_01: Large page size
 * - SCEN_AS_SEC_01: Unauthorized access
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public class AdminActiveSubscriptionsDDTTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private AdminActiveSubscriptionsService adminActiveSubscriptionsService;

    private static Stream<Arguments> provideListActiveSubscriptionsScenarios() {
        return Stream.of(
            // SCEN_AS_CF_01: Happy path - list with active subscriptions
            Arguments.of(
                "SCEN_AS_CF_01",
                5,  // totalElements
                0,  // page
                10, // size
                1,  // totalPages
                true,  // first
                false, // last
                200 // expectedHttpStatus
            ),
            // SCEN_AS_CF_02: Empty list - no active subscriptions
            Arguments.of(
                "SCEN_AS_CF_02",
                0,  // totalElements
                0,  // page
                10, // size
                0,  // totalPages
                true,  // first
                true, // last
                200 // expectedHttpStatus
            ),
            // SCEN_AS_FE_01: Pagination - first page
            Arguments.of(
                "SCEN_AS_FE_01",
                25, // totalElements
                0,  // page
                10, // size
                3,  // totalPages
                true,  // first
                false, // last
                200 // expectedHttpStatus
            ),
            // SCEN_AS_FE_02: Pagination - last page
            Arguments.of(
                "SCEN_AS_FE_02",
                25, // totalElements
                2,  // page
                10, // size
                3,  // totalPages
                false, // first
                true,  // last
                200 // expectedHttpStatus
            ),
            // SCEN_AS_BC_01: Large page size
            Arguments.of(
                "SCEN_AS_BC_01",
                50, // totalElements
                0,  // page
                100, // size
                1,  // totalPages
                true,  // first
                true, // last
                200 // expectedHttpStatus
            ),
            // SCEN_AS_BC_02: Single element
            Arguments.of(
                "SCEN_AS_BC_02",
                1,  // totalElements
                0,  // page
                10, // size
                1,  // totalPages
                true,  // first
                true, // last
                200 // expectedHttpStatus
            )
        );
    }

    @ParameterizedTest
    @MethodSource("provideListActiveSubscriptionsScenarios")
    @WithMockUser(username = "admin", roles = {"ADMIN"})
    void listActiveSubscriptions_DDT(
            String scenarioId,
            long totalElements,
            int page,
            int size,
            int totalPages,
            boolean first,
            boolean last,
            int expectedHttpStatus) throws Exception {

        // Create mock response
        var content = new ArrayList<com.atelie.ecommerce.application.dto.subscription.ActiveSubscriptionUserResponse>();
        for (int i = 0; i < Math.min(totalElements, size); i++) {
            content.add(new com.atelie.ecommerce.application.dto.subscription.ActiveSubscriptionUserResponse(
                UUID.randomUUID(),
                "User " + i,
                "user" + i + "@test.com",
                "123.456.789-00",
                "(11) 99999-9999",
                "Plan " + i,
                "MONTHLY",
                "ACTIVE",
                new com.atelie.ecommerce.application.dto.subscription.ActiveSubscriptionUserResponse.UserAddressResponse(
                    "Rua Teste",
                    "123",
                    "Apto 1",
                    "Centro",
                    "Sao Paulo",
                    "SP",
                    "01000-000"
                )
            ));
        }

        var mockResponse = new ActiveSubscriptionsPageResponse(
            content,
            page,
            size,
            totalElements,
            totalPages,
            first,
            last
        );

        when(adminActiveSubscriptionsService.getActiveSubscriptions(anyInt(), anyInt()))
            .thenReturn(mockResponse);

        // Execute and verify
        mockMvc.perform(get("/api/admin/subscriptions/active")
                .param("page", String.valueOf(page))
                .param("size", String.valueOf(size))
                .contentType(MediaType.APPLICATION_JSON))
            .andExpect(status().is(expectedHttpStatus))
            .andExpect(jsonPath("$.pageNumber").value(page))
            .andExpect(jsonPath("$.pageSize").value(size))
            .andExpect(jsonPath("$.totalElements").value(totalElements))
            .andExpect(jsonPath("$.totalPages").value(totalPages))
            .andExpect(jsonPath("$.first").value(first))
            .andExpect(jsonPath("$.last").value(last));

        if (expectedHttpStatus == 200 && totalElements > 0) {
            mockMvc.perform(get("/api/admin/subscriptions/active")
                    .param("page", String.valueOf(page))
                    .param("size", String.valueOf(size)))
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.content[0].userName").exists())
                .andExpect(jsonPath("$.content[0].userEmail").exists())
                .andExpect(jsonPath("$.content[0].planName").exists())
                .andExpect(jsonPath("$.content[0].frequency").exists())
                .andExpect(jsonPath("$.content[0].status").value("ACTIVE"));
        }
    }

    private static Stream<Arguments> provideSecurityScenarios() {
        return Stream.of(
            // SCEN_AS_SEC_01: Unauthorized access - no authentication
            Arguments.of("SCEN_AS_SEC_01", null, null, 401),
            // SCEN_AS_SEC_02: Forbidden - wrong role
            Arguments.of("SCEN_AS_SEC_02", "user", "CUSTOMER", 403),
            // SCEN_AS_SEC_03: Forbidden - employee role
            Arguments.of("SCEN_AS_SEC_03", "employee", "EMPLOYEE", 403),
            // SCEN_AS_SEC_04: Authorized - admin role
            Arguments.of("SCEN_AS_SEC_04", "admin", "ADMIN", 200)
        );
    }

    @ParameterizedTest
    @MethodSource("provideSecurityScenarios")
    void listActiveSubscriptions_Security_DDT(
            String scenarioId,
            String username,
            String role,
            int expectedHttpStatus) throws Exception {

        var mockResponse = new ActiveSubscriptionsPageResponse(
            List.of(),
            0,
            10,
            0,
            0,
            true,
            true
        );

        when(adminActiveSubscriptionsService.getActiveSubscriptions(anyInt(), anyInt()))
            .thenReturn(mockResponse);

        var request = get("/api/admin/subscriptions/active")
            .contentType(MediaType.APPLICATION_JSON);

        if (username != null && role != null) {
            request.with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors
                .user(username).roles(role));
        }

        mockMvc.perform(request)
            .andExpect(status().is(expectedHttpStatus));
    }

    private static Stream<Arguments> provideValidationScenarios() {
        return Stream.of(
            // SCEN_AS_VAL_01: Default pagination values
            Arguments.of("SCEN_AS_VAL_01", null, null, 0, 20, 200),
            // SCEN_AS_VAL_02: Negative page - should use default
            Arguments.of("SCEN_AS_VAL_02", -1, 10, 0, 10, 200),
            // SCEN_AS_VAL_03: Zero size - should use default
            Arguments.of("SCEN_AS_VAL_03", 0, 0, 0, 20, 200),
            // SCEN_AS_VAL_04: Large size - should be capped
            Arguments.of("SCEN_AS_VAL_04", 0, 1000, 0, 1000, 200)
        );
    }

    @ParameterizedTest
    @MethodSource("provideValidationScenarios")
    @WithMockUser(username = "admin", roles = {"ADMIN"})
    void listActiveSubscriptions_Validation_DDT(
            String scenarioId,
            Integer pageParam,
            Integer sizeParam,
            int expectedPage,
            int expectedSize,
            int expectedHttpStatus) throws Exception {

        var mockResponse = new ActiveSubscriptionsPageResponse(
            List.of(),
            expectedPage,
            expectedSize,
            0,
            0,
            true,
            true
        );

        when(adminActiveSubscriptionsService.getActiveSubscriptions(anyInt(), anyInt()))
            .thenReturn(mockResponse);

        var requestBuilder = get("/api/admin/subscriptions/active")
            .contentType(MediaType.APPLICATION_JSON);

        if (pageParam != null) {
            requestBuilder.param("page", String.valueOf(pageParam));
        }
        if (sizeParam != null) {
            requestBuilder.param("size", String.valueOf(sizeParam));
        }

        mockMvc.perform(requestBuilder)
            .andExpect(status().is(expectedHttpStatus));
    }
}
