package com.atelie.ecommerce.api.admin;

import com.atelie.ecommerce.application.service.order.OrderService;
import com.atelie.ecommerce.application.security.UserPrincipal;
import com.atelie.ecommerce.domain.order.model.Order;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/orders")
public class AdminOrderController {

    private final OrderService orderService;

    public AdminOrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @PostMapping("/{id}/cancel")
    public ResponseEntity<Void> cancel(@PathVariable UUID id, @RequestBody(required = false) Map<String, String> body, @AuthenticationPrincipal UserPrincipal principal) {
        String reason = (body != null && body.containsKey("reason")) ? body.get("reason") : "Admin request";
        orderService.cancelOrder(id, reason, principal);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/{id}/refund")
    public ResponseEntity<Map<String, String>> refund(@PathVariable UUID id, @AuthenticationPrincipal UserPrincipal principal) {
        Order order = orderService.refundOrder(id, principal);
        return ResponseEntity.ok(Map.of(
                "message", "Reembolso efetuado com sucesso",
                "refundId", order.getRefundId() != null ? order.getRefundId() : ""
        ));
    }

    @PostMapping("/{id}/shipping-label")
    public ResponseEntity<Void> generateLabel(@PathVariable UUID id) {
        orderService.generateShippingLabel(id);
        return ResponseEntity.ok().build();
    }
}
