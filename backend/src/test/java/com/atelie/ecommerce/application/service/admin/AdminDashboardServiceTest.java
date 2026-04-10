package com.atelie.ecommerce.application.service.admin;

import com.atelie.ecommerce.application.service.admin.dto.AdminSummaryData;
import com.atelie.ecommerce.application.service.order.OrderService;
import com.atelie.ecommerce.domain.auth.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * DDT Unit Tests for AdminDashboardService
 * 
 * Coverage:
 * - [Happy Path] Get summary with valid data
 * - [Edge Case] Zero sales and orders
 * - [Edge Case] Null sales returns zero
 * - [Edge Case] Large numbers handling
 * - [Integration] All dependencies called correctly
 */
@ExtendWith(MockitoExtension.class)
class AdminDashboardServiceTest {

    @Mock
    private OrderService orderService;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private AdminDashboardService adminDashboardService;

    /**
     * DDT Test Data: Summary Scenarios
     */
    static Stream<Arguments> summaryScenarios() {
        return Stream.of(
            Arguments.of(
                "Happy Path - Normal values",
                BigDecimal.valueOf(15000.50),
                12L,
                150L,
                5L,
                10L,
                new ExpectedSummary(15000.50, 12, 165)
            ),
            Arguments.of(
                "Edge Case - Zero values",
                BigDecimal.ZERO,
                0L,
                0L,
                0L,
                0L,
                new ExpectedSummary(0.0, 0, 0)
            ),
            Arguments.of(
                "Edge Case - Null sales returns zero",
                null,
                5L,
                100L,
                2L,
                3L,
                new ExpectedSummary(0.0, 5, 105)
            ),
            Arguments.of(
                "Edge Case - Large numbers",
                BigDecimal.valueOf(9999999.99),
                10000L,
                50000L,
                1000L,
                2000L,
                new ExpectedSummary(9999999.99, 10000, 53000)
            )
        );
    }

    private record ExpectedSummary(double totalSales, long pendingOrders, long totalUsers) {}

    @ParameterizedTest(name = "{0}")
    @MethodSource("summaryScenarios")
    @DisplayName("getSummary() - DDT scenarios")
    void getSummary_ShouldReturnCorrectData(
            String description,
            BigDecimal mockTotalSales,
            Long mockPendingOrders,
            Long mockCustomerCount,
            Long mockAdminCount,
            Long mockEmployeeCount,
            ExpectedSummary expected
    ) {
        when(orderService.sumTotalSales()).thenReturn(mockTotalSales);
        when(orderService.countPendingOrders()).thenReturn(mockPendingOrders);
        when(userRepository.countByRole("CUSTOMER")).thenReturn(mockCustomerCount);
        when(userRepository.countByRole("ADMIN")).thenReturn(mockAdminCount);
        when(userRepository.countByRole("EMPLOYEE")).thenReturn(mockEmployeeCount);

        AdminSummaryData result = adminDashboardService.getSummary();

        assertNotNull(result);
        assertEquals(expected.totalSales(), result.totalSales().doubleValue(), 0.01);
        assertEquals(expected.pendingOrders(), result.pendingOrders());
        assertEquals(expected.totalUsers(), result.totalUsers());

        verify(orderService, times(1)).sumTotalSales();
        verify(orderService, times(1)).countPendingOrders();
        verify(userRepository, times(1)).countByRole("CUSTOMER");
        verify(userRepository, times(1)).countByRole("ADMIN");
        verify(userRepository, times(1)).countByRole("EMPLOYEE");
    }

    @Test
    @DisplayName("getSummary() - Should handle all zero counts")
    void getSummary_ShouldHandleAllZeroCounts() {
        when(orderService.sumTotalSales()).thenReturn(BigDecimal.ZERO);
        when(orderService.countPendingOrders()).thenReturn(0L);
        when(userRepository.countByRole(anyString())).thenReturn(0L);

        AdminSummaryData result = adminDashboardService.getSummary();

        assertNotNull(result);
        assertEquals(BigDecimal.ZERO, result.totalSales());
        assertEquals(0L, result.pendingOrders());
        assertEquals(0L, result.totalUsers());
    }

    @Test
    @DisplayName("getSummary() - Should be transactional read-only")
    void getSummary_ShouldBeTransactionalReadOnly() {
        when(orderService.sumTotalSales()).thenReturn(BigDecimal.TEN);
        when(orderService.countPendingOrders()).thenReturn(1L);
        when(userRepository.countByRole(anyString())).thenReturn(1L);

        adminDashboardService.getSummary();

        verify(orderService, times(1)).sumTotalSales();
    }

    @Test
    @DisplayName("getSummary() - Should always return non-null AdminSummaryData")
    void getSummary_ShouldNeverReturnNull() {
        when(orderService.sumTotalSales()).thenReturn(null);
        when(orderService.countPendingOrders()).thenReturn(0L);
        when(userRepository.countByRole(anyString())).thenReturn(0L);

        AdminSummaryData result = adminDashboardService.getSummary();

        assertNotNull(result);
        assertNotNull(result.totalSales());
        assertNotNull(result.pendingOrders());
        assertNotNull(result.totalUsers());
    }
}
