package com.atelie.ecommerce.api.checkout;

import com.atelie.ecommerce.api.checkout.dto.CheckoutProcessRequest;
import com.atelie.ecommerce.api.checkout.dto.CheckoutResponse;
import com.atelie.ecommerce.application.service.checkout.CheckoutService;
import com.atelie.ecommerce.application.security.UserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/checkout")
@Tag(name = "Checkout", description = "Orquestração de pedidos e pagamentos")
@RequiredArgsConstructor
public class CheckoutController {

    private final CheckoutService checkoutService;

    @PostMapping
    @Operation(summary = "Processar checkout unificado (Pedido + Pagamento)")
    public ResponseEntity<CheckoutResponse> processOrder(
            @Valid @RequestBody CheckoutProcessRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        
        return ResponseEntity.status(HttpStatus.CREATED).body(checkoutService.processCheckout(request, principal));
    }
}
