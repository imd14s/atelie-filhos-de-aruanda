package com.atelie.ecommerce.api.marketing;

import com.atelie.ecommerce.application.service.marketing.NewsletterService;
import com.atelie.ecommerce.domain.marketing.model.NewsletterSubscriber;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.NoSuchElementException;
import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("/api/newsletter")
@RequiredArgsConstructor
public class NewsletterController {

    private final NewsletterService newsletterService;

    @PostMapping("/subscribe")
    public ResponseEntity<?> subscribe() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || "anonymousUser".equals(auth.getPrincipal())) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("message", "Você precisa estar logado para assinar a newsletter."));
        }

        String email = auth.getName();

        try {
            newsletterService.subscribe(email);
            return ResponseEntity.ok(Map.of(
                    "message", "Assinatura realizada com sucesso! Você receberá nossas novidades por e-mail.",
                    "email", email));
        } catch (Exception e) {
            log.error("Erro ao processar assinatura de newsletter para {}: {}", email, e.getMessage());
            return ResponseEntity.internalServerError()
                    .body(Map.of("message", "Erro ao processar assinatura."));
        }
    }

    @PostMapping("/verify")
    public ResponseEntity<?> verify(@RequestBody Map<String, String> request) {
        String token = request.get("token");
        if (token == null || token.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("message", "Token não fornecido."));
        }

        try {
            String message = newsletterService.verify(token);
            return ResponseEntity.ok(Map.of("message", message));
        } catch (NoSuchElementException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("message", e.getMessage()));
        } catch (Exception e) {
            log.error("Error verifying token {}: {}", token, e.getMessage());
            return ResponseEntity.internalServerError().body(Map.of("message", "Erro ao verificar inscrição."));
        }
    }

    @PostMapping("/unsubscribe")
    public ResponseEntity<?> unsubscribe(@RequestBody Map<String, String> request) {
        String token = request.get("token");
        if (token == null || token.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("message", "Token não fornecido."));
        }

        try {
            String message = newsletterService.unsubscribe(token);
            return ResponseEntity.ok(Map.of("message", message));
        } catch (NoSuchElementException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("message", e.getMessage()));
        } catch (Exception e) {
            log.error("Error unsubscribing token {}: {}", token, e.getMessage());
            return ResponseEntity.internalServerError().body(Map.of("message", "Erro ao cancelar inscrição."));
        }
    }

    @GetMapping("/subscribers")
    public Page<NewsletterSubscriber> getAllSubscribers(Pageable pageable) {
        return newsletterService.getAllSubscribers(pageable);
    }

    @DeleteMapping("/subscribers/{id}")
    public ResponseEntity<?> deleteSubscriber(@PathVariable UUID id) {
        try {
            newsletterService.deleteSubscriber(id);
            return ResponseEntity.ok(Map.of("message", "Inscrito removido com sucesso."));
        } catch (NoSuchElementException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("message", "Inscrito não encontrado."));
        } catch (Exception e) {
            log.error("Error deleting subscriber {}: {}", id, e.getMessage());
            return ResponseEntity.internalServerError().body(Map.of("message", "Erro ao remover inscrito."));
        }
    }
}
