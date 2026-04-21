package com.atelie.ecommerce.api.marketing;
import com.atelie.ecommerce.api.marketing.mapper.NewsletterMapper;
import com.atelie.ecommerce.application.dto.marketing.NewsletterMessageResponse;
import com.atelie.ecommerce.application.dto.marketing.NewsletterTokenRequest;
import com.atelie.ecommerce.application.security.UserPrincipal;
import com.atelie.ecommerce.application.service.marketing.NewsletterService;
import jakarta.validation.Valid;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;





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
        return ResponseEntity.status(HttpStatus.CREATED).body(NewsletterMessageResponse.of(
                "Assinatura realizada com sucesso! Você receberá nossas novidades por e-mail.",
                email
        ));
    }

    @PostMapping("/verifications")
    public ResponseEntity<NewsletterMessageResponse> verify(@Valid @RequestBody NewsletterTokenRequest request) {
        String message = newsletterService.verify(request.getToken());
        return ResponseEntity.ok(NewsletterMessageResponse.of(message));
    }

    @PostMapping("/unsubscriptions")
    public ResponseEntity<NewsletterMessageResponse> unsubscribe(@Valid @RequestBody NewsletterTokenRequest request) {
        String message = newsletterService.unsubscribe(request.getToken());
        return ResponseEntity.ok(NewsletterMessageResponse.of(message));
    }

    @GetMapping("/subscribers")
    @PreAuthorize("hasRole('ADMIN')")
    public Page<com.atelie.ecommerce.application.dto.marketing.NewsletterSubscriberResponse> getAllSubscribers(Pageable pageable) {
        return newsletterService.getAllSubscribers(pageable).map(newsletterMapper::toResponse);
    }

    @DeleteMapping("/subscribers/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deleteSubscriber(
            @PathVariable UUID id,
            @AuthenticationPrincipal UserPrincipal principal) {
        newsletterService.deleteSubscriber(id, principal);
        return ResponseEntity.noContent().build();
    }
}
