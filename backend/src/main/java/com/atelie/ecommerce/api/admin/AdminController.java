package com.atelie.ecommerce.api.admin;

import com.atelie.ecommerce.application.service.order.OrderService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import java.util.List;
import java.util.Map;

/**
 * Controller de administração geral.
 * Centraliza endpoints de gestão de alto nível e estatísticas consolidadas.
 */
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminController {

    private final OrderService orderService;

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
     * Retorna todos os pedidos do sistema para visão administrativa.
     * 
     * @return Lista completa de pedidos.
     */
    @GetMapping("/orders")
    public ResponseEntity<?> getOrders() {
        return ResponseEntity.ok(orderService.findAll());
    }

    /**
     * Retorna o resumo de vendas para o painel administrativo.
     * 
     * @return Mapa com total de vendas e pedidos pendentes.
     */
    @GetMapping("/summary")
    public ResponseEntity<Map<String, Object>> getSummary() {
        return ResponseEntity.ok(Map.of(
                "totalSales", orderService.sumTotalSales(),
                "pendingOrders", orderService.countPendingOrders()));
    }
}
