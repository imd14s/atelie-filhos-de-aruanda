package com.atelie.ecommerce.infrastructure.persistence.marketing.mapper;

import com.atelie.ecommerce.domain.marketing.model.EmailSignature;
import com.atelie.ecommerce.infrastructure.persistence.marketing.entity.EmailSignatureEntity;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface EmailSignaturePersistenceMapper {
    EmailSignature toDomain(EmailSignatureEntity entity);
    EmailSignatureEntity toEntity(EmailSignature domain);
}
