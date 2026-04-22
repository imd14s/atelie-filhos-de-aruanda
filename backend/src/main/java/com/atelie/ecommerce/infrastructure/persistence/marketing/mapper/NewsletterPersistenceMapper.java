package com.atelie.ecommerce.infrastructure.persistence.marketing.mapper;

import java.util.List;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import com.atelie.ecommerce.domain.marketing.model.NewsletterSubscriber;
import com.atelie.ecommerce.infrastructure.persistence.marketing.entity.NewsletterSubscriberEntity;

/**
 * Mapper para conversão entre o modelo de domínio NewsletterSubscriber e a
 * entidade NewsletterSubscriberEntity.
 */
@Mapper(componentModel = "spring", uses = {}, imports = {java.util.UUID.class})
public interface NewsletterPersistenceMapper {

	/**
	 * Converte uma entidade de infraestrutura para o modelo de domínio.
	 *
	 * @param entity
	 *            Entidade de banco de dados.
	 * @return Modelo de domínio.
	 */
	@Mapping(source = "entityId", target = "subscriberId")
    NewsletterSubscriber toDomain(NewsletterSubscriberEntity entity);

	/**
	 * Converte um modelo de domínio para a entidade de infraestrutura.
	 *
	 * @param domain
	 *            Modelo de domínio.
	 * @return Entidade de banco de dados.
	 */
	@Mapping(source = "subscriberId", target = "entityId")
    NewsletterSubscriberEntity toEntity(NewsletterSubscriber domain);

	/**
	 * Converte uma lista de entidades para uma lista de modelos de domínio.
	 *
	 * @param entities
	 *            Lista de entidades.
	 * @return Lista de modelos de domínio.
	 */
	List<NewsletterSubscriber> toDomainList(List<NewsletterSubscriberEntity> entities);
}
