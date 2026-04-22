package com.atelie.ecommerce.api.fiscal;

import java.util.UUID;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.atelie.ecommerce.api.fiscal.mapper.FiscalMapper;
import com.atelie.ecommerce.application.dto.fiscal.FiscalIntegrationRequest;
import com.atelie.ecommerce.application.dto.fiscal.FiscalIntegrationResponse;
import com.atelie.ecommerce.application.security.UserPrincipal;
import com.atelie.ecommerce.application.service.fiscal.FiscalIntegrationService;
import com.atelie.ecommerce.domain.fiscal.FiscalIntegration;

/**
 * Controller para gestão de integrações fiscais.
 * Todos os endpoints requerem permissão de ADMIN.
 */
@RestController
@RequestMapping("/api/fiscal-integrations")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class FiscalController {

    private final FiscalIntegrationService fiscalService;
    private final FiscalMapper fiscalMapper;

    /**
     * Lista todas as integrações fiscais com paginação.
     * @param pageable Parâmetros de paginação.
     * @return Página de integrações fiscais.
     */
    @GetMapping
    public Page<FiscalIntegrationResponse> getAll(Pageable pageable) {
        return fiscalService.findAll(pageable).map(fiscalMapper::toResponse);
    }

    /**
     * Cria uma nova integração fiscal.
     * @param request Dados da nova integração fiscal.
     * @return Integração fiscal criada.
     */
    @PostMapping
    public ResponseEntity<FiscalIntegrationResponse> create(@Valid @RequestBody FiscalIntegrationRequest request, @AuthenticationPrincipal UserPrincipal principal) {
        FiscalIntegration domain = fiscalMapper.toDomain(request);
        FiscalIntegration saved = fiscalService.save(domain, principal);
        return ResponseEntity.status(HttpStatus.CREATED).body(fiscalMapper.toResponse(saved));
    }
 
    /**
     * Atualiza uma integração fiscal existente (Idempotente).
     * @param id ID da integração a ser atualizada.
     * @param request Novos dados da integração.
     * @return Integração fiscal atualizada.
     */
    @PutMapping("/{id}")
    public ResponseEntity<FiscalIntegrationResponse> update(
            @PathVariable UUID entityId, 
            @Valid @RequestBody FiscalIntegrationRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        
        FiscalIntegration domain = fiscalMapper.toDomain(request);
        // Garantir que o ID da URL prevaleça
        FiscalIntegration toUpdate = new FiscalIntegration(
            id, 
            domain.providerName(), 
            domain.apiUrl(), 
            domain.active(), 
            null, null
        );
        
        FiscalIntegration saved = fiscalService.save(toUpdate, principal);
        return ResponseEntity.ok(fiscalMapper.toResponse(saved));
    }

    /**
     * Remove uma integração fiscal pelo ID.
     * @param id ID da integração fiscal.
     * @return 204 No Content se a remoção foi bem sucedida, ou 404 se não encontrada.
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID entityId, @AuthenticationPrincipal UserPrincipal principal) {
        if (!fiscalService.existsById(id)) {
            return ResponseEntity.notFound().build();
        }
        fiscalService.deleteById(id, principal);
        return ResponseEntity.noContent().build();
    }
}
