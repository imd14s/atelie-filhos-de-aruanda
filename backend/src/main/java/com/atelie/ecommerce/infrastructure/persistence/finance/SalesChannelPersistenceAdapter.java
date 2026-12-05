package com.atelie.ecommerce.infrastructure.persistence.finance;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.atelie.ecommerce.domain.exception.NotFoundException;
import com.atelie.ecommerce.domain.finance.gateway.SalesChannelGateway;
import com.atelie.ecommerce.domain.finance.model.SalesChannel;
import com.atelie.ecommerce.domain.finance.model.SalesChannelFee;
import com.atelie.ecommerce.infrastructure.persistence.finance.entity.SalesChannelEntity;
import com.atelie.ecommerce.infrastructure.persistence.finance.entity.SalesChannelFeeEntity;

/**
 * Adaptador JPA para persistência dos canais de venda e suas taxas.
 */
@Component
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class SalesChannelPersistenceAdapter implements SalesChannelGateway {

	private final JpaSalesChannelRepository repository;

	@Override
	public List<SalesChannel> findAllOrderByName() {
		return repository.findAllByOrderByNameAsc().stream().map(this::toDomain).toList();
	}

	@Override
	public List<SalesChannel> findAllActive() {
		return repository.findAllByActiveTrueOrderByNameAsc().stream().map(this::toDomain).toList();
	}

	@Override
	public Optional<SalesChannel> findById(UUID channelId) {
		return repository.findById(channelId).map(this::toDomain);
	}

	@Override
	public Optional<SalesChannel> findByNameIgnoreCase(String name) {
		return repository.findByNameIgnoreCase(name).map(this::toDomain);
	}

	@Override
	@Transactional
	public SalesChannel save(SalesChannel channel) {
		SalesChannelEntity entity = channel.id() == null ? new SalesChannelEntity()
				: repository.findById(channel.id())
						.orElseThrow(() -> new NotFoundException("Canal de venda não encontrado."));
		entity.setName(channel.name().trim());
		entity.setActive(channel.active());
		entity.setNotes(channel.notes());

		entity.getFees().clear();
		if (channel.fees() != null) {
			for (SalesChannelFee feeModel : channel.fees()) {
				SalesChannelFeeEntity feeEntity = new SalesChannelFeeEntity();
				feeEntity.setChannel(entity);
				feeEntity.setDescription(feeModel.description().trim());
				feeEntity.setFeeType(feeModel.feeType());
				feeEntity.setPercent(feeModel.percent());
				feeEntity.setAmount(feeModel.amount());
				entity.getFees().add(feeEntity);
			}
		}

		return toDomain(repository.save(entity));
	}

	@Override
	@Transactional
	public void deleteById(UUID channelId) {
		repository.deleteById(channelId);
	}

	/**
	 * Converte a entidade JPA para o modelo de domínio.
	 *
	 * @param entity entidade persistida
	 * @return modelo de domínio do canal com suas taxas
	 */
	private SalesChannel toDomain(SalesChannelEntity entity) {
		List<SalesChannelFee> fees = new ArrayList<>();
		for (SalesChannelFeeEntity feeEntity : entity.getFees()) {
			fees.add(new SalesChannelFee(feeEntity.getFeeId(), feeEntity.getDescription(),
					feeEntity.getFeeType(), feeEntity.getPercent(), feeEntity.getAmount()));
		}
		return new SalesChannel(entity.getChannelId(), entity.getName(), entity.isActive(), entity.getNotes(),
				fees, entity.getCreatedAt(), entity.getUpdatedAt());
	}
}
