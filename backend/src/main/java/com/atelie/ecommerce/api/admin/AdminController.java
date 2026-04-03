package com.atelie.ecommerce.api.admin;

import com.atelie.ecommerce.api.admin.dto.AdminSummaryResponse;
import com.atelie.ecommerce.application.service.order.OrderService;
import com.atelie.ecommerce.domain.auth.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import java.util.List;
import java.math.BigDecimal;

/**
 * Controller de administração geral.
 * Centraliza endpoints de gestão de alto nível e estatísticas consolidadas.
 */
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final OrderService orderService;
    private final UserRepository userRepository;

    /**
     * Lista todos os tenants (multi-tenancy).
     * Atualmente retorna lista vazia pois a funcionalidade está em fase de planejamento.
     * 
     * @return Lista de Tenants.
     */
    @GetMapping("/tenants")
    public ResponseEntity<List<Object>> getTenants() {
        return ResponseEntity.ok(List.of());
    }

    /**
     * Retorna o resumo de vendas para o painel administrativo.
     * 
     * @return AdminSummaryResponse com métricas consolidadas.
     */
    @GetMapping("/summary")
    public ResponseEntity<AdminSummaryResponse> getSummary() {
        BigDecimal totalSales = orderService.sumTotalSales();
        long pendingOrders = orderService.countPendingOrders();
        long totalUsers = userRepository.countByRole("CUSTOMER") + 
                         userRepository.countByRole("ADMIN") + 
                         userRepository.countByRole("EMPLOYEE");

        return ResponseEntity.ok(AdminSummaryResponse.of(
                totalSales != null ? totalSales : BigDecimal.ZERO,
                pendingOrders,
                0, // activeTenants (Future planning)
                totalUsers
        ));
    }
}
