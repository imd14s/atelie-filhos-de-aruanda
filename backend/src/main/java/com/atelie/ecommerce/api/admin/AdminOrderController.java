package com.atelie.ecommerce.api.admin;

import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.atelie.ecommerce.api.admin.mapper.AdminOrderMapper;
import com.atelie.ecommerce.application.dto.admin.AdminOrderSummaryResponse;
import com.atelie.ecommerce.application.security.UserPrincipal;
import com.atelie.ecommerce.application.service.order.OrderService;
import com.atelie.ecommerce.domain.order.model.Order;

@RestController
@RequestMapping("/api/admin/orders")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminOrderController {

    private final OrderService orderService;
    private final AdminOrderMapper orderMapper;

    @GetMapping
    public ResponseEntity<Page<AdminOrderSummaryResponse>> listOrders(Pageable pageable) {
        return ResponseEntity.ok(orderService.getAllOrders(pageable)
                .map(orderMapper::toSummaryResponse));
    }

    @PostMapping("/{id}/refunds")
    public ResponseEntity<AdminOrderSummaryResponse> refund(
            @PathVariable UUID entityId, 
            @AuthenticationPrincipal UserPrincipal principal) {
        Order order = orderService.refundOrder(id, principal);
        return ResponseEntity.ok(orderMapper.toSummaryResponse(order));
    }

    @PostMapping("/{id}/labels")
    public ResponseEntity<Void> generateLabel(@PathVariable UUID entityId) {
        orderService.generateShippingLabel(id);
        return ResponseEntity.noContent().build();
    }
}
