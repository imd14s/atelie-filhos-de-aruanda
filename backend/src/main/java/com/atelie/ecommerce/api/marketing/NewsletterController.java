package com.atelie.ecommerce.api.marketing;

import java.util.UUID;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import jakarta.validation.Valid;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.atelie.ecommerce.api.marketing.mapper.NewsletterMapper;
import com.atelie.ecommerce.application.dto.marketing.NewsletterMessageResponse;
import com.atelie.ecommerce.application.dto.marketing.NewsletterTokenRequest;
import com.atelie.ecommerce.application.security.UserPrincipal;
import com.atelie.ecommerce.application.service.marketing.NewsletterService;

@Slf4j
@RestController
@RequestMapping("/api/newsletter")
@RequiredArgsConstructor
public class NewsletterController {

	private final NewsletterService newsletterService;
	private final NewsletterMapper newsletterMapper;

	@PostMapping("/subscriptions")
	@PreAuthorize("isAuthenticated()")
	public ResponseEntity<NewsletterMessageResponse> subscribe(@AuthenticationPrincipal UserPrincipal principal) {
		if (principal == null) {
			log.error("[NewsletterController] Tentativa de assinatura sem principal autenticado");
			return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
		}
		String email = principal.getEmail();
		log.info("[NewsletterController] Iniciando assinatura para email: {}", email);
		newsletterService.subscribe(email);
		return ResponseEntity.status(HttpStatus.CREATED).body(NewsletterMessageResponse
				.ofEmail("Assinatura realizada com sucesso! Você receberá nossas novidades por e-mail.", email));
	}

	@PostMapping("/verifications")
	public ResponseEntity<NewsletterMessageResponse> verify(@Valid @RequestBody NewsletterTokenRequest request) {
		String message = newsletterService.verify(request.getToken());
		return ResponseEntity.ok(NewsletterMessageResponse.ofEmail(message));
	}

	@PostMapping("/unsubscriptions")
	public ResponseEntity<NewsletterMessageResponse> unsubscribe(@Valid @RequestBody NewsletterTokenRequest request) {
		String message = newsletterService.unsubscribe(request.getToken());
		return ResponseEntity.ok(NewsletterMessageResponse.ofEmail(message));
	}

	@DeleteMapping("/subscriptions")
	@PreAuthorize("isAuthenticated()")
	public ResponseEntity<NewsletterMessageResponse> unsubscribeAuthenticated(
			@AuthenticationPrincipal UserPrincipal principal) {
		if (principal == null) {
			log.error("[NewsletterController] Tentativa de cancelamento sem principal autenticado");
			return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
		}
		String email = principal.getEmail();
		log.info("[NewsletterController] Iniciando cancelamento de assinatura para email: {}", email);
		String message = newsletterService.unsubscribeByEmail(email);
		return ResponseEntity.ok(NewsletterMessageResponse.ofEmail(message, email));
	}

	@GetMapping("/subscriptions/status")
	@PreAuthorize("isAuthenticated()")
	public ResponseEntity<Boolean> getSubscriptionStatus(@AuthenticationPrincipal UserPrincipal principal) {
		if (principal == null) {
			return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
		}
		String email = principal.getEmail();
		boolean isSubscribed = newsletterService.isSubscribed(email);
		return ResponseEntity.ok(isSubscribed);
	}

	@GetMapping("/subscribers")
	@PreAuthorize("hasRole('ADMIN')")
	public Page<com.atelie.ecommerce.application.dto.marketing.NewsletterSubscriberResponse> getAllSubscribers(
			Pageable pageable) {
		return newsletterService.getAllSubscribers(pageable).map(newsletterMapper::toResponse);
	}

	@DeleteMapping("/subscribers/{entityId}")
	@PreAuthorize("hasRole('ADMIN')")
	public ResponseEntity<Void> deleteSubscriber(@PathVariable UUID entityId,
			@AuthenticationPrincipal UserPrincipal principal) {
		newsletterService.deleteSubscriber(entityId, principal);
		return ResponseEntity.noContent().build();
	}
}
