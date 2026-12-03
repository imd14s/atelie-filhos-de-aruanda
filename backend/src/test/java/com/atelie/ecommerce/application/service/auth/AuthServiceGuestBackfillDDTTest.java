package com.atelie.ecommerce.application.service.auth;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.atelie.ecommerce.application.service.audit.AuditService;
import com.atelie.ecommerce.application.service.marketing.CommunicationService;
import com.atelie.ecommerce.domain.auth.UserRepository;
import com.atelie.ecommerce.domain.auth.model.User;
import com.atelie.ecommerce.domain.exception.NotFoundException;
import com.atelie.ecommerce.domain.marketing.gateway.CouponUserUsageGateway;
import com.atelie.ecommerce.domain.order.repository.OrderRepository;
import com.atelie.ecommerce.infrastructure.persistence.marketing.JpaEmailQueueRepository;
import com.atelie.ecommerce.infrastructure.security.TokenProvider;
import com.atelie.ecommerce.infrastructure.service.GoogleAuthService;

/**
 * DDT — guest purchase history rescue at account verification (C09 of the task).
 *
 * When an account is created/verified with the SAME e-mail used in guest
 * purchases, all past guest orders (user_id NULL) and coupon usages of that
 * e-mail are linked to the new account, so the visitor's purchase history
 * shows up in the account. The rescue must NEVER block account verification —
 * a failed rescue logs and continues.
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("DDT: AuthService — resgate de histórico guest na verificação de conta")
class AuthServiceGuestBackfillDDTTest {

	@Mock
	private AuthenticationManager authenticationManager;

	@Mock
	private TokenProvider tokenProvider;

	@Mock
	private PasswordEncoder passwordEncoder;

	@Mock
	private UserRepository userRepository;

	@Mock
	private JpaEmailQueueRepository emailQueueRepository;

	@Mock
	private AuditService auditService;

	@Mock
	private CommunicationService communicationService;

	@Mock
	private GoogleAuthService googleAuthService;

	@Mock
	private OrderRepository orderRepository;

	@Mock
	private CouponUserUsageGateway couponUserUsageGateway;

	@InjectMocks
	private AuthService authService;

	private static final String EMAIL = "visitante@aruanda.com";
	private static final String CODE = "123456";
	private static final UUID ACCOUNT_ID = UUID.randomUUID();

	/** Builds a pending account returned by the e-mail lookup. */
	private User pendingAccount() {
		return User.builder().id(ACCOUNT_ID).name("Visitante").email(EMAIL).verificationCode(CODE)
				.emailVerified(false).active(false).build();
	}

	@ParameterizedTest(name = "[{0}] verificação bem-sucedida resgata pedidos e usos de cupom")
	@ValueSource(ints = { 2, 7 })
	@DisplayName("[C09] Verificação de conta resgata histórico guest do e-mail")
	void verifyCustomer_Success_RescuesGuestHistory(int expectedOrders) {
		User user = pendingAccount();
		when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.of(user));
		when(orderRepository.linkGuestOrdersByEmail(EMAIL, ACCOUNT_ID.toString())).thenReturn(expectedOrders);

		String result = authService.verifyCustomer(EMAIL, CODE);

		assertEquals("Conta verificada com sucesso.", result);
		assertTrue(user.getActive());
		assertTrue(user.getEmailVerified());
		// orders AND coupon usages of the same e-mail are linked to the account
		verify(orderRepository).linkGuestOrdersByEmail(EMAIL, ACCOUNT_ID.toString());
		verify(couponUserUsageGateway).linkGuestUsagesByEmail(EMAIL, ACCOUNT_ID);
	}

	@ParameterizedTest(name = "[{0}] falha do backfill NUNCA impede a verificação da conta")
	@MethodSource("rescueFailureModes")
	@DisplayName("[C09c] Resgate de histórico é best-effort e não bloqueia a verificação")
	void verifyCustomer_RescueFailure_DoesNotBreakVerification(String description, boolean failOrders,
			boolean failUsages) {
		User user = pendingAccount();
		when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.of(user));
		if (failOrders) {
			when(orderRepository.linkGuestOrdersByEmail(anyString(), anyString()))
					.thenThrow(new IllegalStateException("db unavailable"));
		}
		if (failUsages) {
			when(couponUserUsageGateway.linkGuestUsagesByEmail(anyString(), any(UUID.class)))
					.thenThrow(new IllegalStateException("db unavailable"));
		}

		String result = authService.verifyCustomer(EMAIL, CODE);

		assertEquals("Conta verificada com sucesso.", result);
		assertTrue(user.getActive());
	}

	private static Stream<Arguments> rescueFailureModes() {
		return Stream.of(
				// repository unavailable (e.g. infrastructure hiccup)
				Arguments.of("falha ao vincular pedidos", true, false),
				// gateway unavailable
				Arguments.of("falha ao vincular usos de cupom", false, true));
	}

	@ParameterizedTest(name = "[{0}] nenhum resgate é executado quando a verificação falha")
	@MethodSource("verificationFailureModes")
	@DisplayName("[C09b] Verificação inválida NÃO resgata histórico")
	void verifyCustomer_VerificationFailed_NoRescue(String description, String informedCode, boolean userExists,
			Class<? extends Throwable> expectedException) {
		when(userRepository.findByEmail(EMAIL))
				.thenReturn(userExists ? Optional.of(pendingAccount()) : Optional.empty());

		assertThrows(expectedException, () -> authService.verifyCustomer(EMAIL, informedCode));

		verify(orderRepository, never()).linkGuestOrdersByEmail(anyString(), anyString());
		verify(couponUserUsageGateway, never()).linkGuestUsagesByEmail(anyString(), any(UUID.class));
	}

	private static Stream<Arguments> verificationFailureModes() {
		return Stream.of(
				// wrong code
				Arguments.of("código incorreto", "000000", true, IllegalArgumentException.class),
				// unknown e-mail
				Arguments.of("e-mail sem conta", CODE, false, NotFoundException.class));
	}
}
