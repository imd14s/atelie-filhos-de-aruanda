package com.atelie.ecommerce.api.dashboard;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.atelie.ecommerce.application.dto.dashboard.AutomationStatusResponse;
import com.atelie.ecommerce.application.service.dashboard.DashboardService;
import com.atelie.ecommerce.application.service.integration.N8nService;
import com.atelie.ecommerce.domain.dashboard.model.DashboardSummaryResponse;

/**
 * Controller para fornecer dados ao dashboard administrativo.
 * Segue o padrão RESTful entity utiliza camadas de serviço para acesso a dados.
 */
@RestController
@RequestMapping("/api/dashboard")
@RequiredArgsConstructor
public class DashboardController {

    private final DashboardService dashboardService;
    private final N8nService n8nService;

    /**
     * Retorna o resumo consolidado do dashboard (Vendas, Produtos, Estoque).
     * 
     * @return DTO com métricas principais.
     */
    @GetMapping("/summary")
    public ResponseEntity<DashboardSummaryResponse> getSummary() {
        return ResponseEntity.ok(dashboardService.getSummary());
    }

    /**
     * Verifica o status da integração com ferramentas de automação (n8n).
     * 
     * @return Status de ativação da automação.
     */
    @GetMapping("/automation/status")
    public ResponseEntity<AutomationStatusResponse> getAutomationStatus() {
        return ResponseEntity.ok(new AutomationStatusResponse(n8nService.isAutomationEnabled()));
    }
}
