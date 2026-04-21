package com.atelie.ecommerce.infrastructure.persistence.marketing.mapper;

import org.mapstruct.Mapper;

import com.atelie.ecommerce.domain.marketing.model.EmailSignature;
import com.atelie.ecommerce.infrastructure.persistence.marketing.entity.EmailSignatureEntity;

@Mapper(componentModel = "spring")
public interface EmailSignaturePersistenceMapper {
    EmailSignature toDomain(EmailSignatureEntity entity);
    EmailSignatureEntity toEntity(EmailSignature domain);
}
