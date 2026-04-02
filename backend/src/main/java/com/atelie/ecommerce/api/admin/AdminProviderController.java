package com.atelie.ecommerce.api.admin;

import com.atelie.ecommerce.api.admin.dto.ServiceProviderRequest;
import com.atelie.ecommerce.api.admin.dto.ServiceProviderResponse;
import com.atelie.ecommerce.api.admin.mapper.ServiceProviderMapper;
import com.atelie.ecommerce.application.service.admin.AdminProviderService;
import com.atelie.ecommerce.infrastructure.persistence.service.model.ServiceProviderEntity;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Controller para gestão administrativa de provedores de serviço.
 * Segue os padrões RESTful e delega a lógica de negócio para o AdminProviderService.
 */
@RestController
@RequestMapping("/api/admin/providers")
@RequiredArgsConstructor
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
    public List<ServiceProviderResponse> list(@RequestParam(required = false) Boolean enabled) {
        return providerService.findAll(enabled).stream()
                .map(mapper::toResponse)
                .collect(Collectors.toList());
    }

    /**
     * Busca um provedor específico pelo ID.
     * 
     * @param id Identificador único do provedor.
     * @return DTO de resposta do provedor.
     */
    @GetMapping("/{id}")
    public ResponseEntity<ServiceProviderResponse> getById(@PathVariable UUID id) {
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
    public ResponseEntity<ServiceProviderResponse> create(@Valid @RequestBody ServiceProviderRequest request) {
        ServiceProviderEntity saved = providerService.create(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(mapper.toResponse(saved));
    }

    /**
     * Atualiza integralmente um provedor de serviço (PUT).
     * 
     * @param id Identificador do provedor a ser atualizado.
     * @param request Novos dados do provedor.
     * @return DTO do provedor atualizado.
     */
    @PutMapping("/{id}")
    public ResponseEntity<ServiceProviderResponse> update(@PathVariable UUID id, @Valid @RequestBody ServiceProviderRequest request) {
        ServiceProviderEntity updated = providerService.update(id, request);
        return ResponseEntity.ok(mapper.toResponse(updated));
    }

    /**
     * Atualiza parcialmente o estado de ativação de um provedor.
     * Substitui o antigo endpoint '/{id}/toggle' para seguir o padrão RESTful.
     * 
     * @param id Identificador do provedor.
     * @param enabled Novo estado de ativação.
     * @return DTO do provedor com estado atualizado.
     */
    @PatchMapping("/{id}")
    public ResponseEntity<ServiceProviderResponse> patch(@PathVariable UUID id, @RequestBody Boolean enabled) {
        ServiceProviderEntity updated = providerService.toggle(id, enabled);
        return ResponseEntity.ok(mapper.toResponse(updated));
    }

    /**
     * Remove fisicamente um provedor do sistema e suas configurações vinculadas.
     * 
     * @param id Identificador do provedor.
     * @return Status 204 No Content se bem sucedido.
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        providerService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
