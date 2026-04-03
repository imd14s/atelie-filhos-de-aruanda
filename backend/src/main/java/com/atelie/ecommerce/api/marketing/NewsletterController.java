package com.atelie.ecommerce.api.marketing;

import com.atelie.ecommerce.api.marketing.dto.NewsletterMessageResponse;
import com.atelie.ecommerce.application.security.UserPrincipal;
import com.atelie.ecommerce.application.service.marketing.NewsletterService;
import com.atelie.ecommerce.domain.marketing.model.NewsletterSubscriber;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("/api/newsletter")
@RequiredArgsConstructor
public class NewsletterController {

    private final NewsletterService newsletterService;

    @PostMapping("/subscribe")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<NewsletterMessageResponse> subscribe(@AuthenticationPrincipal UserPrincipal principal) {
        String email = principal.getEmail();
        newsletterService.subscribe(email);
        return ResponseEntity.ok(NewsletterMessageResponse.of(
                "Assinatura realizada com sucesso! Você receberá nossas novidades por e-mail.",
                email
        ));
    }

    @PostMapping("/verify")
    public ResponseEntity<NewsletterMessageResponse> verify(@RequestBody Map<String, String> request) {
        String token = request.get("token");
        if (token == null || token.isEmpty()) {
            return ResponseEntity.badRequest().build();
        }

        String message = newsletterService.verify(token);
        return ResponseEntity.ok(NewsletterMessageResponse.of(message));
    }

    @PostMapping("/unsubscribe")
    public ResponseEntity<NewsletterMessageResponse> unsubscribe(@RequestBody Map<String, String> request) {
        String token = request.get("token");
        if (token == null || token.isEmpty()) {
            return ResponseEntity.badRequest().build();
        }

        String message = newsletterService.unsubscribe(token);
        return ResponseEntity.ok(NewsletterMessageResponse.of(message));
    }

    @GetMapping("/subscribers")
    @PreAuthorize("hasRole('ADMIN')")
    public Page<NewsletterSubscriber> getAllSubscribers(Pageable pageable) {
        return newsletterService.getAllSubscribers(pageable);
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
