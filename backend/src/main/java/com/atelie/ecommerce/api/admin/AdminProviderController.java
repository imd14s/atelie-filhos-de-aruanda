package com.atelie.ecommerce.api.admin;

import java.util.UUID;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import io.swagger.v3.oas.annotations.Operation;
import com.atelie.ecommerce.api.admin.mapper.ServiceProviderMapper;
import com.atelie.ecommerce.application.dto.admin.ServiceProviderRequest;
import com.atelie.ecommerce.application.dto.admin.ServiceProviderResponse;
import com.atelie.ecommerce.application.service.admin.AdminProviderService;
import com.atelie.ecommerce.domain.service.model.ServiceProvider;

/**
 * Controller focado no gerenciamento de Provedores Logísticos/Pagamento na visão do ADMIN.
 */
@RestController
@RequestMapping("/api/admin/providers")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminProviderController {

    private final AdminProviderService providerService;
    private final ServiceProviderMapper mapper;

    /**
     * Lista todos os provedores cadastrados.
     * 
     * @param enabled Opcional: filtrar por provedores habilitados/desabilitados.
     * @return Lista de DTOs de resposta dos provedores.
     */
    @GetMapping
    @Operation(summary = "Listar todos os provedores")
    public ResponseEntity<Page<ServiceProviderResponse>> listAll(Pageable pageable) {
        Page<ServiceProvider> providers = providerService.findAll(pageable);
        return ResponseEntity.ok(providers.map(mapper::toResponse));
    }

    /**
     * Busca um provedor específico pelo ID.
     * 
     * @param id Identificador único do provedor.
     * @return DTO de resposta do provedor.
     */
    @GetMapping("/{id}")
    public ResponseEntity<ServiceProviderResponse> getById(@PathVariable UUID entityId) {
        return ResponseEntity.ok(mapper.toResponse(providerService.findById(id)));
    }

    /**
     * Cria um novo provedor de serviço.
     * Se já existir um código idêntico, retorna o registro existente (Idempotência).
     * 
     * @param request Dados para criação do provedor.
     * @return DTO do provedor criado ou existente.
     */
@PostMapping
    @Operation(summary = "Criar novo provedor")
    public ResponseEntity<ServiceProviderResponse> create(@Valid @RequestBody ServiceProviderRequest request) {
        ServiceProvider result = providerService.create(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(mapper.toResponse(result));
    }

    /**
     * Atualiza integralmente um provedor de serviço (PUT).
     * 
     * @param id Identificador do provedor a ser atualizado.
     * @param request Novos dados do provedor.
     * @return DTO do provedor atualizado.
     */
@PutMapping("/{id}")
    @Operation(summary = "Atualizar provedor")
    public ResponseEntity<ServiceProviderResponse> update(@PathVariable UUID entityId, @Valid @RequestBody ServiceProviderRequest request) {
        ServiceProvider result = providerService.update(id, request);
        return ResponseEntity.ok(mapper.toResponse(result));
    }

    /**
     * Atualiza parcialmente o estado de ativação de um provedor.
     * 
     * @param id Identificador do provedor.
     * @param request Novo estado de ativação envelopado em DTO.
     * @return DTO do provedor com estado atualizado.
     */
    @PatchMapping("/{id}")
    @Operation(summary = "Alternar estado de ativação do provedor")
    public ResponseEntity<ServiceProviderResponse> patch(
            @PathVariable UUID entityId, 
            @Valid @RequestBody com.atelie.ecommerce.application.dto.common.StatusUpdateRequest request) {
        ServiceProvider domain = providerService.toggle(id, request.status());
        return ResponseEntity.ok(mapper.toResponse(domain));
    }

    /**
     * Remove fisicamente um provedor do sistema entity suas configurações vinculadas.
     * 
     * @param id Identificador do provedor.
     * @return Status 204 No Content se bem sucedido.
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID entityId) {
        providerService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
