package com.atelie.ecommerce.api.order;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import com.atelie.ecommerce.application.security.UserPrincipal;
import com.atelie.ecommerce.application.service.order.OrderService;
import com.atelie.ecommerce.application.service.order.ReverseLogisticsService;
import com.atelie.ecommerce.domain.order.model.Order;
import com.atelie.ecommerce.domain.order.model.OrderStatus;
import com.fasterxml.jackson.databind.ObjectMapper;

@SpringBootTest(classes = com.atelie.ecommerce.EcommerceApplication.class)
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DisplayName("OrderController - DDT Coverage Tests")
class OrderControllerDDTTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private ObjectMapper objectMapper;

	@MockBean
	private OrderService orderService;

	@MockBean
	private ReverseLogisticsService reverseLogisticsService;

	private UserPrincipal userPrincipal;
	private UserPrincipal adminPrincipal;
	private UserPrincipal otherUserPrincipal;
	private Order testOrder;

	@BeforeEach
	void setUp() {
		userPrincipal = new UserPrincipal(
				UUID.randomUUID().toString(),
				"Test User",
				"test@atelie.com",
				"password",
				null,
				true,
				List.of(new SimpleGrantedAuthority("ROLE_CUSTOMER")),
				false, null, null, null, null, null);

		adminPrincipal = new UserPrincipal(
				UUID.randomUUID().toString(),
				"Admin User",
				"admin@atelie.com",
				"admin123",
				null,
				true,
				List.of(new SimpleGrantedAuthority("ROLE_ADMIN")),
				false, null, null, null, null, null);

		otherUserPrincipal = new UserPrincipal(
				UUID.randomUUID().toString(),
				"Other User",
				"other@atelie.com",
				"other123",
				null,
				true,
				List.of(new SimpleGrantedAuthority("ROLE_CUSTOMER")),
				false, null, null, null, null, null);

		testOrder = new Order();
		testOrder.setId(UUID.randomUUID().toString());
		testOrder.setUserId(userPrincipal.getId());
		testOrder.setOrderNumber("ORD-TEST-001");
		testOrder.setStatus(OrderStatus.PENDING);
		testOrder.setCustomerName("Test User");
		testOrder.setCustomerEmail("test@atelie.com");
		testOrder.setTotalAmount(new BigDecimal("150.00"));
	}

	private void mockAuth(UserPrincipal principal) {
		UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
				principal, null, principal.getAuthorities());
		SecurityContextHolder.getContext().setAuthentication(auth);
	}

	@Nested
	@DisplayName("[SA] Get All Orders - Security")
	class GetAllOrdersSA {

		@Test
		@DisplayName("T01: Non-admin cannot access all orders")
		void getAllOrders_NonAdmin_ReturnsForbidden() throws Exception {
			mockAuth(userPrincipal);

			mockMvc.perform(get("/api/orders")
					.with(csrf()))
					.andDo(print())
					.andExpect(status().isForbidden());
		}

		@Test
		@DisplayName("T02: Unauthenticated request returns 401")
		void getAllOrders_Unauthenticated_ReturnsUnauthorized() throws Exception {
			SecurityContextHolder.clearContext();

			mockMvc.perform(get("/api/orders")
					.with(csrf()))
					.andDo(print())
					.andExpect(status().isUnauthorized());
		}
	}

	@Nested
	@DisplayName("[SA] Get My Orders - Security")
	class GetMyOrdersSA {

		@Test
		@DisplayName("T03: Unauthenticated request returns 401")
		void getMyOrders_Unauthenticated_ReturnsUnauthorized() throws Exception {
			SecurityContextHolder.clearContext();

			mockMvc.perform(get("/api/orders/me")
					.with(csrf()))
					.andDo(print())
					.andExpect(status().isUnauthorized());
		}
	}

	@Nested
	@DisplayName("[SA] Get Order By ID - Security")
	class GetOrderByIdSA {

		@Test
		@DisplayName("T04: Unauthenticated request returns 401")
		void getOrder_Unauthenticated_ReturnsUnauthorized() throws Exception {
			SecurityContextHolder.clearContext();

			mockMvc.perform(get("/api/orders/" + testOrder.getId())
					.with(csrf()))
					.andDo(print())
					.andExpect(status().isUnauthorized());
		}
	}

	@Nested
	@DisplayName("[SA] Update Order Status - Security")
	class UpdateStatusSA {

		@Test
		@DisplayName("T05: Unauthenticated request returns 401")
		void updateStatus_Unauthenticated_ReturnsUnauthorized() throws Exception {
			SecurityContextHolder.clearContext();

			String requestBody = """
					{
					    "status": "CANCELED"
					}
					""";

			mockMvc.perform(patch("/api/orders/" + testOrder.getId() + "/status")
					.with(csrf())
					.contentType(MediaType.APPLICATION_JSON)
					.content(requestBody))
					.andDo(print())
					.andExpect(status().isUnauthorized());
		}

		@Test
		@DisplayName("T06: Non-admin cannot change critical status")
		void updateStatus_NonAdminCriticalStatus_ReturnsForbidden() throws Exception {
			mockAuth(userPrincipal);

			String requestBody = """
					{
					    "status": "PAID"
					}
					""";

			mockMvc.perform(patch("/api/orders/" + testOrder.getId() + "/status")
					.with(csrf())
					.contentType(MediaType.APPLICATION_JSON)
					.content(requestBody))
					.andDo(print())
					.andExpect(status().isForbidden());
		}

		@Test
		@DisplayName("T07: Non-owner non-admin cannot update status")
		void updateStatus_NonOwnerNonAdmin_ReturnsForbidden() throws Exception {
			mockAuth(otherUserPrincipal);

			String requestBody = """
					{
					    "status": "CANCELED"
					}
					""";

			mockMvc.perform(patch("/api/orders/" + testOrder.getId() + "/status")
					.with(csrf())
					.contentType(MediaType.APPLICATION_JSON)
					.content(requestBody))
					.andDo(print())
					.andExpect(status().isForbidden());
		}
	}

	@Nested
	@DisplayName("[SA] Reverse Logistics - Security")
	class ReverseLogisticsSA {

		@Test
		@DisplayName("T08: Non-admin cannot create reverse label")
		void createReverseLabel_NonAdmin_ReturnsForbidden() throws Exception {
			mockAuth(userPrincipal);

			mockMvc.perform(post("/api/orders/" + testOrder.getId() + "/reverse-logistics")
					.param("serviceId", "1")
					.with(csrf()))
					.andDo(print())
					.andExpect(status().isForbidden());
		}

		@Test
		@DisplayName("T09: Unauthenticated request returns 401")
		void createReverseLabel_Unauthenticated_ReturnsUnauthorized() throws Exception {
			SecurityContextHolder.clearContext();

			mockMvc.perform(post("/api/orders/" + testOrder.getId() + "/reverse-logistics")
					.param("serviceId", "1")
					.with(csrf()))
					.andDo(print())
					.andExpect(status().isUnauthorized());
		}
	}

	@Nested
	@DisplayName("[FE] Update Order Status - Validation")
	class UpdateStatusFE {

		@Test
		@DisplayName("T10: Cannot revert to PENDING status")
		void updateStatus_RevertToPending_ReturnsUnprocessable() throws Exception {
			mockAuth(adminPrincipal);

			String requestBody = """
					{
					    "status": "PENDING"
					}
					""";

			mockMvc.perform(patch("/api/orders/" + testOrder.getId() + "/status")
					.with(csrf())
					.contentType(MediaType.APPLICATION_JSON)
					.content(requestBody))
					.andDo(print())
					.andExpect(status().isUnprocessableEntity());
		}
	}
}
