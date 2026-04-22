package com.atelie.ecommerce.application.service.admin;


import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.atelie.ecommerce.application.dto.admin.ServiceProviderRequest;
import com.atelie.ecommerce.domain.exception.NotFoundException;
import com.atelie.ecommerce.domain.service.model.ServiceProvider;
import com.atelie.ecommerce.domain.service.port.ServiceProviderGateway;
import lombok.RequiredArgsConstructor;
/**
 * Serviço responsável pela gestão de provedores de serviço (Marketplaces, Pagamentos, Frete, etc).
 * Realiza a orquestração utilizando exclusivamente o ServiceProviderGateway de domínio.
 */
@Service
@RequiredArgsConstructor
public class AdminProviderService {

    private final ServiceProviderGateway gateway;

    /**
     * Lista todos os provedores, opcionalmente filtrando por habilitados.
     */
    @Transactional(readOnly = true)
    public List<ServiceProvider> findAllByEnabled(Boolean enabled) {
        return gateway.findAllByEnabled(enabled);
    }

    /**
     * Lista todos os provedores com paginação.
     */
    @Transactional(readOnly = true)
    public Page<ServiceProvider> findAll(Pageable pageable) {
        return gateway.findAll(pageable);
    }

    /**
     * Busca um provedor por ID.
     */
    @Transactional(readOnly = true)
    public ServiceProvider findById(UUID providerId) {
        return gateway.findById(providerId)
                .orElseThrow(() -> new NotFoundException("Provedor não encontrado com o ID: " + id));
    }

    /**
     * Cria um novo provedor. Se já existir um com o mesmo código, retorna o existente.
     */
    @Transactional
    public ServiceProvider create(ServiceProviderRequest request) {
        return gateway.findByCode(request.code())
                .orElseGet(() -> {
                    ServiceProvider domain = ServiceProvider.builder()
                            .id(UUID.randomUUID())
                            .name(request.name())
                            .serviceType(request.serviceType())
                            .code(request.code())
                            .priority(request.priority())
                            .driverKey(request.driverKey())
                            .healthEnabled(request.healthEnabled())
                            .enabled(request.enabled())
                            .createdAt(LocalDateTime.now())
                            .updatedAt(LocalDateTime.now())
                            .build();
                    
                    return gateway.save(domain);
                });
    }

    /**
     * Atualiza um provedor existente.
     */
    @Transactional
    public ServiceProvider update(UUID id, ServiceProviderRequest request) {
        ServiceProvider existing = findById(id);
        
        ServiceProvider updated = ServiceProvider.builder()
                .id(existing.getId())
                .name(request.name())
                .serviceType(request.serviceType())
                .code(request.code())
                .priority(request.priority())
                .driverKey(request.driverKey())
                .healthEnabled(request.healthEnabled())
                .enabled(request.enabled())
                .createdAt(existing.getCreatedAt())
                .updatedAt(LocalDateTime.now())
                .build();
        
        return gateway.save(updated);
    }

    /**
     * Habilita ou desabilita um provedor (PATCH).
     */
    @Transactional
    public ServiceProvider toggle(UUID id, boolean enabled) {
        ServiceProvider provider = findById(id);
        
        ServiceProvider toggled = ServiceProvider.builder()
                .id(provider.getId())
                .name(provider.getName())
                .serviceType(provider.getServiceType())
                .code(provider.getCode())
                .priority(provider.getPriority())
                .driverKey(provider.getDriverKey())
                .healthEnabled(provider.isHealthEnabled())
                .enabled(enabled)
                .createdAt(provider.getCreatedAt())
                .updatedAt(LocalDateTime.now())
                .build();
        
        return gateway.save(toggled);
    }

    /**
     * Remove um provedor.
     */
    @Transactional
    public void delete(UUID id) {
        if (gateway.findById(id).isEmpty()) {
            throw new NotFoundException("Provedor não encontrado com o ID: " + id);
        }
        gateway.deleteById(id);
    }
}
