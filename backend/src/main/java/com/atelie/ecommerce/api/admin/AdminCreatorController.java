package com.atelie.ecommerce.api.admin;

import com.atelie.ecommerce.application.dto.creator.*;
import com.atelie.ecommerce.application.service.creator.CreatorService;
import com.atelie.ecommerce.application.service.creator.CreatorCommissionService;
import com.atelie.ecommerce.application.service.creator.CreatorMetricsService;
import com.atelie.ecommerce.api.creator.mapper.CreatorMapper;
import com.atelie.ecommerce.api.creator.mapper.CreatorCommissionMapper;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/**
 * Controller administrativo para gestão de creators.
 * Responsável por todas as operações de admin relacionadas ao Creator Program.
 */
@RestController
@RequestMapping("/api/admin/creators")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminCreatorController {

    private final CreatorService creatorService;
    private final CreatorCommissionService commissionService;
    private final CreatorMetricsService metricsService;
    private final CreatorMapper creatorMapper;
    private final CreatorCommissionMapper commissionMapper;

    /**
     * Lista todos os creators com filtros e paginação.
     * @param pageable parâmetros de paginação
     * @param status filtro por status (opcional)
     * @return lista paginada de creators
     */
    @GetMapping
    public ResponseEntity<CreatorListResponseDTO> getAll(
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable,
            @RequestParam(required = false) String status) {
        // TODO: Implementar listagem com filtros
        return ResponseEntity.ok(new CreatorListResponseDTO(List.of(), 0, pageable.getPageNumber(), pageable.getPageSize()));
    }

    /**
     * Busca detalhes de um creator específico.
     * @param id identificador do creator
     * @return detalhes do creator
     */
    @GetMapping("/{id}")
    public ResponseEntity<CreatorDTO> getById(@PathVariable UUID id) {
        // TODO: Implementar busca por ID
        return ResponseEntity.notFound().build();
    }

    /**
     * Cria um novo creator (aprova customer).
     * @param request dados para criação
     * @return creator criado
     */
    @PostMapping
    public ResponseEntity<CreatorDTO> create(@Valid @RequestBody CreatorRequest request) {
        // TODO: Implementar criação de creator
        return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    /**
     * Aprova um creator pendente.
     * @param id identificador do creator
     * @param request configuração de aprovação
     * @return creator aprovado
     */
    @PatchMapping("/{id}/approve")
    public ResponseEntity<CreatorDTO> approveCreator(
            @PathVariable UUID id,
            @Valid @RequestBody CreatorApprovalRequest request) {
        // TODO: Implementar aprovação de creator
        return ResponseEntity.ok().build();
    }

    /**
     * Rejeita um creator pendente.
     * @param id identificador do creator
     * @return resposta vazia
     */
    @PatchMapping("/{id}/reject")
    public ResponseEntity<Void> rejectCreator(@PathVariable UUID id) {
        // TODO: Implementar rejeição de creator
        return ResponseEntity.noContent().build();
    }

    /**
     * Suspender um creator ativo.
     * @param id identificador do creator
     * @return resposta vazia
     */
    @PatchMapping("/{id}/suspend")
    public ResponseEntity<Void> suspendCreator(@PathVariable UUID id) {
        // TODO: Implementar suspensão de creator
        return ResponseEntity.noContent().build();
    }

    /**
     * Reativar um creator suspenso.
     * @param id identificador do creator
     * @return resposta vazia
     */
    @PatchMapping("/{id}/reinstate")
    public ResponseEntity<Void> reinstateCreator(@PathVariable UUID id) {
        // TODO: Implementar reativação de creator
        return ResponseEntity.noContent().build();
    }

    /**
     * Altera taxa de comissão de um creator.
     * @param id identificador do creator
     * @param request nova taxa de comissão
     * @return resposta vazia
     */
    @PutMapping("/{id}/commission")
    public ResponseEntity<Void> updateCommission(
            @PathVariable UUID id,
            @Valid @RequestBody CreatorCommissionConfigRequest request) {
        // TODO: Implementar atualização de comissão
        return ResponseEntity.noContent().build();
    }

    /**
     * Configura cupom de um creator.
     * @param id identificador do creator
     * @param request configuração do cupom
     * @return resposta vazia
     */
    @PutMapping("/{id}/coupon")
    public ResponseEntity<Void> updateCoupon(
            @PathVariable UUID id,
            @Valid @RequestBody CreatorCouponConfigRequest request) {
        // TODO: Implementar configuração de cupom
        return ResponseEntity.noContent().build();
    }

    /**
     * Retorna extrato de comissões de um creator.
     * @param id identificador do creator
     * @return lista de comissões
     */
    @GetMapping("/{id}/commissions")
    public ResponseEntity<List<CreatorCommissionDTO>> getCommissions(@PathVariable UUID id) {
        // TODO: Implementar busca de comissões
        return ResponseEntity.ok(List.of());
    }

    /**
     * Retorna métricas de um creator.
     * @param id identificador do creator
     * @return métricas do creator
     */
    @GetMapping("/{id}/metrics")
    public ResponseEntity<CreatorMetricsDTO> getMetrics(@PathVariable UUID id) {
        // TODO: Implementar busca de métricas
        return ResponseEntity.ok().build();
    }
}
