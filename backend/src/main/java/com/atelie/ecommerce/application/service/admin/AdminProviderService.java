package com.atelie.ecommerce.application.service.admin;

import com.atelie.ecommerce.domain.service.port.ServiceProviderGateway;
import com.atelie.ecommerce.infrastructure.persistence.service.jpa.JpaServiceProviderConfigRepository;
import com.atelie.ecommerce.infrastructure.persistence.service.jpa.JpaServiceProviderRepository;
import com.atelie.ecommerce.infrastructure.persistence.service.model.ServiceProviderEntity;
import com.atelie.ecommerce.api.admin.dto.ServiceProviderRequest;
import com.atelie.ecommerce.api.common.exception.NotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * Serviço responsável pela gestão de provedores de serviço (Marketplaces, Pagamentos, Frete, etc).
 * Realiza a orquestração entre persistência e o ServiceProviderGateway (limpeza de cache).
 */
@Service
@RequiredArgsConstructor
public class AdminProviderService {

    private final JpaServiceProviderRepository repository;
    private final JpaServiceProviderConfigRepository configRepository;
    private final ServiceProviderGateway gateway;

    /**
     * Lista todos os provedores, opcionalmente filtrando por habilitados.
     */
    @Transactional(readOnly = true)
    public List<ServiceProviderEntity> findAll(Boolean enabled) {
        if (enabled != null) {
            return repository.findByEnabledOrderByPriorityAsc(enabled);
        }
        return repository.findAll();
    }

    /**
     * Busca um provedor por ID.
     */
    @Transactional(readOnly = true)
    public ServiceProviderEntity findById(UUID id) {
        return repository.findById(id)
                .orElseThrow(() -> new NotFoundException("Provedor não encontrado com o ID: " + id));
    }

    /**
     * Cria um novo provedor. Se já existir um com o mesmo código, retorna o existente.
     */
    @Transactional
    public ServiceProviderEntity create(ServiceProviderRequest request) {
        return repository.findByCode(request.code())
                .orElseGet(() -> {
                    ServiceProviderEntity newEntity = new ServiceProviderEntity();
                    newEntity.setId(UUID.randomUUID());
                    updateEntityFromRequest(newEntity, request);
                    newEntity.setCreatedAt(LocalDateTime.now());
                    
                    ServiceProviderEntity saved = repository.save(newEntity);
                    gateway.refresh();
                    return saved;
                });
    }

    /**
     * Atualiza um provedor existente.
     */
    @Transactional
    public ServiceProviderEntity update(UUID id, ServiceProviderRequest request) {
        ServiceProviderEntity existing = findById(id);
        updateEntityFromRequest(existing, request);
        
        ServiceProviderEntity saved = repository.save(existing);
        gateway.refresh();
        return saved;
    }

    /**
     * Habilita ou desabilita um provedor (PATCH).
     */
    @Transactional
    public ServiceProviderEntity toggle(UUID id, boolean enabled) {
        ServiceProviderEntity provider = findById(id);
        provider.setEnabled(enabled);
        provider.setUpdatedAt(LocalDateTime.now());
        
        ServiceProviderEntity saved = repository.save(provider);
        gateway.refresh();
        return saved;
    }

    /**
     * Remove um provedor e suas configurações órfãs.
     */
    @Transactional
    public void delete(UUID id) {
        if (!repository.existsById(id)) {
            throw new NotFoundException("Provedor não encontrado com o ID: " + id);
        }
        
        configRepository.deleteByProviderId(id);
        repository.deleteById(id);
        gateway.refresh();
    }

    private void updateEntityFromRequest(ServiceProviderEntity entity, ServiceProviderRequest request) {
        entity.setName(request.name());
        entity.setServiceType(request.serviceType());
        entity.setCode(request.code());
        entity.setPriority(request.priority());
        entity.setDriverKey(request.driverKey());
        entity.setHealthEnabled(request.healthEnabled());
        entity.setEnabled(request.enabled());
        entity.setUpdatedAt(LocalDateTime.now());
    }
}
