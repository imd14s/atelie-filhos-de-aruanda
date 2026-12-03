package com.atelie.ecommerce.application.service.payment;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.atelie.ecommerce.application.service.notification.AlertDeduplicationService;
import com.atelie.ecommerce.application.service.notification.StaffNotificationService;
import com.atelie.ecommerce.domain.exception.ForbiddenException;
import com.atelie.ecommerce.domain.notification.model.StaffNotificationType;
import com.atelie.ecommerce.domain.order.model.Order;
import com.atelie.ecommerce.domain.order.repository.OrderRepository;
import com.atelie.ecommerce.domain.payment.model.PaymentRequest;
import com.atelie.ecommerce.domain.payment.port.PaymentGatewayPort;

@ExtendWith(MockitoExtension.class)
class PaymentServiceAlertDDTTest {

	@Mock
	private PaymentGatewayPort gatewayPort;
	@Mock
	private OrderRepository orderRepository;
	@Mock
	private StaffNotificationService staffNotificationService;
	@Mock
	private AlertDeduplicationService alertDeduplicationService;

	@InjectMocks
	private PaymentService paymentService;

	private UUID orderId;

	@BeforeEach
	void setUp() throws Exception {
		orderId = UUID.randomUUID();
		when(alertDeduplicationService.shouldSend(any(), any(), any(long.class))).thenReturn(true);
		java.lang.reflect.Field f1 = PaymentService.class.getDeclaredField("staffNotificationService");
		f1.setAccessible(true);
		f1.set(paymentService, staffNotificationService);
		java.lang.reflect.Field f2 = PaymentService.class.getDeclaredField("alertDeduplicationService");
		f2.setAccessible(true);
		f2.set(paymentService, alertDeduplicationService);
	}

	@Test
	void processPayment_ValueMismatch_TriggersAlert() {
		Order order = Order.builder().id(orderId.toString()).totalAmount(new BigDecimal("100.00"))
				.shippingCost(BigDecimal.ZERO).discount(BigDecimal.ZERO).build();
		when(orderRepository.findById(orderId.toString())).thenReturn(Optional.of(order));

		PaymentRequest req = PaymentRequest.builder().orderId(orderId).amount(new BigDecimal("90.00")).build();

		assertThrows(ForbiddenException.class, () -> paymentService.processPayment(req));

		verify(staffNotificationService).notifyStaff(
				org.mockito.ArgumentMatchers.eq(StaffNotificationType.PAYMENT_INCONSISTENCY),
				org.mockito.ArgumentMatchers.argThat((java.util.Map<String, Object> m) -> true));
	}

	@Test
	void processPayment_ValueMismatch_DedupBlocked_NoAlert() {
		when(alertDeduplicationService.shouldSend(any(), any(), any(long.class))).thenReturn(false);
		Order order = Order.builder().id(orderId.toString()).totalAmount(new BigDecimal("100.00"))
				.shippingCost(BigDecimal.ZERO).discount(BigDecimal.ZERO).build();
		when(orderRepository.findById(orderId.toString())).thenReturn(Optional.of(order));

		PaymentRequest req = PaymentRequest.builder().orderId(orderId).amount(new BigDecimal("90.00")).build();

		assertThrows(ForbiddenException.class, () -> paymentService.processPayment(req));

		verify(staffNotificationService, never()).notifyStaff(
				org.mockito.ArgumentMatchers.any(StaffNotificationType.class),
				org.mockito.ArgumentMatchers.argThat((java.util.Map<String, Object> m) -> true));
	}
}