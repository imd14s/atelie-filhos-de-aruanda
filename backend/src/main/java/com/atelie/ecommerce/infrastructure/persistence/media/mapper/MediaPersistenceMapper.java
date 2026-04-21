package com.atelie.ecommerce.infrastructure.persistence.media.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;
import com.atelie.ecommerce.domain.media.model.MediaAsset;
import com.atelie.ecommerce.infrastructure.persistence.media.MediaAssetEntity;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface MediaPersistenceMapper {

    @Mapping(target = "type", expression = "java(entity.getType() != null ? entity.getType().name() : \"IMAGE\")")
    MediaAsset toDomain(MediaAssetEntity entity);

    @Mapping(target = "type", expression = "java(domain.getType() != null ? com.atelie.ecommerce.infrastructure.persistence.media.MediaAssetType.valueOf(domain.getType()) : com.atelie.ecommerce.infrastructure.persistence.media.MediaAssetType.IMAGE)")
    MediaAssetEntity toEntity(MediaAsset domain);
}
