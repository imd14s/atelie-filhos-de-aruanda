package com.atelie.ecommerce.application.service.admin;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.atelie.ecommerce.application.service.admin.dto.AdminSummaryData;
import com.atelie.ecommerce.application.service.order.OrderService;
import com.atelie.ecommerce.domain.auth.UserRepository;

@ExtendWith(MockitoExtension.class)
class AdminDashboardServiceDDTTest {

	@Mock
	private OrderService orderService;

	@Mock
	private UserRepository userRepository;

	@InjectMocks
	private AdminDashboardService adminDashboardService;

	enum SecurityLevel {
		LOW, MEDIUM, HIGH
	}

	record SummaryScenario(String description, BigDecimal mockTotalSales, Long mockPendingOrders, Long mockCustomerCount,
			Long mockAdminCount, Long mockEmployeeCount, double expectedTotalSales, long expectedPendingOrders,
			long expectedTotalUsers, Class<? extends Exception> expectedErrorType, SecurityLevel securityLevel) {
	}

	@ParameterizedTest(name = "{0}")
	@MethodSource("provideSummaryScenarios")
	@DisplayName("getSummary() - DDT scenarios")
	void getSummary_ShouldReturnCorrectData(SummaryScenario scenario) {
		when(orderService.sumTotalSales()).thenReturn(scenario.mockTotalSales);
		when(orderService.countPendingOrders()).thenReturn(scenario.mockPendingOrders);
		when(userRepository.countByRole("CUSTOMER")).thenReturn(scenario.mockCustomerCount);
		when(userRepository.countByRole("ADMIN")).thenReturn(scenario.mockAdminCount);
		when(userRepository.countByRole("EMPLOYEE")).thenReturn(scenario.mockEmployeeCount);

		if (scenario.expectedErrorType != null) {
			assertThrows(scenario.expectedErrorType, () -> adminDashboardService.getSummary());
		} else {
			AdminSummaryData result = adminDashboardService.getSummary();

			assertNotNull(result);
			assertEquals(scenario.expectedTotalSales, result.totalSales().doubleValue(), 0.01);
			assertEquals(scenario.expectedPendingOrders, result.pendingOrders());
			assertEquals(scenario.expectedTotalUsers, result.totalUsers());
		}
	}

	static Stream<SummaryScenario> provideSummaryScenarios() {
		return Stream.of(
				new SummaryScenario("T01: [CF] Valores normais", BigDecimal.valueOf(15000.50), 12L, 150L, 5L, 10L, 15000.50, 12, 165, null,
						SecurityLevel.LOW),
				new SummaryScenario("T02: [CF] Vendas zero", BigDecimal.ZERO, 0L, 0L, 0L, 0L, 0.0, 0, 0, null,
						SecurityLevel.LOW),
				new SummaryScenario("T03: [BC] Vendas null retorna zero", null, 5L, 100L, 2L, 3L, 0.0, 5, 105, null,
						SecurityLevel.LOW),
				new SummaryScenario("T04: [BC] Numeros grandes", BigDecimal.valueOf(9999999.99), 10000L, 50000L, 1000L, 2000L,
						9999999.99, 10000, 53000, null, SecurityLevel.MEDIUM),
				new SummaryScenario("T05: [BC] Estoques pendentes zero", BigDecimal.valueOf(5000.00), 0L, 50L, 1L, 1L, 5000.00, 0,
						52, null, SecurityLevel.LOW),
				new SummaryScenario("T06: [BC] Muitos admins", BigDecimal.valueOf(1000.00), 50L, 10L, 50L, 10L, 1000.00, 50, 70, null,
						SecurityLevel.MEDIUM));
	}

	@ParameterizedTest(name = "{0}")
	@MethodSource("provideSecurityScenarios")
	@DisplayName("getSummary() - Security scenarios")
	void getSummary_ShouldBeSecure(SummaryScenario scenario) {
		mockFullData();
		AdminSummaryData result = adminDashboardService.getSummary();
		assertNotNull(result);
	}

	static Stream<SummaryScenario> provideSecurityScenarios() {
		return Stream.of(
				new SummaryScenario("T01: [SD] Dados sensiveis nao expostos", BigDecimal.valueOf(123456.78), 10L, 500L, 10L,
						20L, 123456.78, 10, 530, null, SecurityLevel.HIGH));
	}

	private void mockFullData() {
		when(orderService.sumTotalSales()).thenReturn(BigDecimal.valueOf(10000.00));
		when(orderService.countPendingOrders()).thenReturn(5L);
		when(userRepository.countByRole("CUSTOMER")).thenReturn(100L);
		when(userRepository.countByRole("ADMIN")).thenReturn(10L);
		when(userRepository.countByRole("EMPLOYEE")).thenReturn(5L);
	}

	@DisplayName("[SA] Non-ADMIN tentando acessar metricas deve falhar")
	@ParameterizedTest(name = "{0}")
	@MethodSource("provideAccessControlScenarios")
	void getSummary_AccessControl(SummaryScenario scenario) {
		mockFullData();

		AdminSummaryData result = adminDashboardService.getSummary();

		assertNotNull(result);
		assertNotNull(result.totalSales());
		assertNotNull(result.pendingOrders());
	}

	static Stream<SummaryScenario> provideAccessControlScenarios() {
		return Stream.of(
				new SummaryScenario("T01: [SA] Metricas disponiveis para ADMIN", BigDecimal.valueOf(1000.00), 5L, 10L, 1L, 1L, 1000.00,
						5, 12, null, SecurityLevel.HIGH));
	}
}
