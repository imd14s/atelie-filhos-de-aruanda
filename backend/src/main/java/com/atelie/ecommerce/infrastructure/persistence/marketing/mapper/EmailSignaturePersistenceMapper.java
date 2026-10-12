package com.atelie.ecommerce.infrastructure.persistence.marketing.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import com.atelie.ecommerce.domain.marketing.model.EmailSignature;
import com.atelie.ecommerce.infrastructure.persistence.marketing.entity.EmailSignatureEntity;

@Mapper(componentModel = "spring")
public interface EmailSignaturePersistenceMapper {
	// "title" e apelido de "name" (setTitle grava this.name) - "name" ja e mapeado.
	@Mapping(target = "title", ignore = true)
	EmailSignature toDomain(EmailSignatureEntity entity);

	// Id gerado pelo banco (@GeneratedValue) - nao ha origem no dominio.
	@Mapping(target = "signatureId", ignore = true)
	EmailSignatureEntity toEntity(EmailSignature domain);
}
