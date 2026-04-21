package com.atelie.ecommerce.api.admin;

import java.util.List;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.atelie.ecommerce.application.dto.admin.AdminSummaryResponse;
import com.atelie.ecommerce.application.dto.admin.TenantResponseDTO;
import com.atelie.ecommerce.application.service.admin.AdminDashboardService;
import com.atelie.ecommerce.application.service.admin.dto.AdminSummaryData;
/**
 * Controller de administração geral.
 */
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final AdminDashboardService dashboardService;

    /**
     * Lista todos os tenants (multi-tenancy).
     */
    @GetMapping("/tenants")
    public ResponseEntity<List<TenantResponseDTO>> getTenants() {
        // Feature em planejamento - retorna lista vazia tipada
        return ResponseEntity.ok(List.of());
    }

    /**
     * Retorna o resumo de vendas para o painel administrativo.
     */
    @GetMapping("/summary")
    public ResponseEntity<AdminSummaryResponse> getSummary() {
        AdminSummaryData data = dashboardService.getSummary();
        
        return ResponseEntity.ok(AdminSummaryResponse.ofEntity(
                data.totalSales(),
                data.pendingOrders(),
                data.activeTenants(),
                data.totalUsers()
        ));
    }
}
