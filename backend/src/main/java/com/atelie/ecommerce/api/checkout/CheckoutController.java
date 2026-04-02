package com.atelie.ecommerce.api.checkout;

import com.atelie.ecommerce.api.checkout.dto.CheckoutProcessRequest;
import com.atelie.ecommerce.api.checkout.dto.CheckoutResponse;
import com.atelie.ecommerce.application.service.checkout.CheckoutService;
import com.atelie.ecommerce.infrastructure.security.UserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/checkout")
@Tag(name = "Checkout", description = "Orquestração de pedidos e pagamentos")
@RequiredArgsConstructor
public class CheckoutController {

    private final CheckoutService checkoutService;

    @PostMapping("/process")
    @Operation(summary = "Processar checkout unificado (Pedido + Pagamento)")
    public ResponseEntity<CheckoutResponse> processOrder(@Valid @RequestBody CheckoutProcessRequest request) {
        UUID authenticatedUserId = extractAuthenticatedUserId();
        return ResponseEntity.ok(checkoutService.processCheckout(request, authenticatedUserId));
    }

    private UUID extractAuthenticatedUserId() {
        try {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            if (auth != null && auth.isAuthenticated() && !"anonymousUser".equals(auth.getPrincipal())) {
                if (auth.getPrincipal() instanceof UserPrincipal principal) {
                    return UUID.fromString(principal.getId());
                }
            }
        } catch (Exception e) {
            // Guest checkout
        }
        return null;
    }
}
