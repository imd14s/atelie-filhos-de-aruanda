package com.atelie.ecommerce.infrastructure.persistence.finance;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.atelie.ecommerce.domain.finance.gateway.SalesOriginGateway;
import com.atelie.ecommerce.domain.finance.model.SalesOrigin;
import com.atelie.ecommerce.infrastructure.persistence.finance.entity.SalesOriginEntity;

/**
 * Adaptador JPA das origens de venda/despesa.
 */
@Component
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class SalesOriginPersistenceAdapter implements SalesOriginGateway {

	private final JpaSalesOriginRepository repository;

	@Override
	public List<SalesOrigin> findAll() {
		return repository.findAll(org.springframework.data.domain.Sort.by("name")).stream().map(this::toDomain).toList();
	}

	@Override
	public Optional<SalesOrigin> findById(UUID id) {
		return repository.findById(id).map(this::toDomain);
	}

	@Override
	public Optional<SalesOrigin> findByName(String name) {
		return repository.findByNameIgnoreCase(name).map(this::toDomain);
	}

	@Override
	@Transactional
	public SalesOrigin save(SalesOrigin origin) {
		SalesOriginEntity entity = origin.id() == null ? new SalesOriginEntity()
				: repository.findById(origin.id())
						.orElseThrow(() -> new com.atelie.ecommerce.domain.exception.NotFoundException("Origem não encontrada"));
		entity.setName(origin.name().trim());
		entity.setActive(origin.active());
		entity.setChannelId(origin.channelId());
		return toDomain(repository.save(entity));
	}

	@Override
	@Transactional
	public void deleteById(UUID id) {
		repository.deleteById(id);
	}

	/**
	 * Converte a entidade JPA para o modelo de domínio.
	 *
	 * @param entity entidade persistida
	 * @return origem de domínio
	 */
	private SalesOrigin toDomain(SalesOriginEntity entity) {
		return new SalesOrigin(entity.getOriginId(), entity.getName(), Boolean.TRUE.equals(entity.getActive()),
				entity.getChannelId());
	}
}
