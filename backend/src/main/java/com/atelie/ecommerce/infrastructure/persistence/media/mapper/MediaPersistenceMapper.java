package com.atelie.ecommerce.infrastructure.persistence.media.mapper;

import com.atelie.ecommerce.domain.media.model.MediaAsset;
import com.atelie.ecommerce.infrastructure.persistence.media.MediaAssetEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface MediaPersistenceMapper {

    @Mapping(target = "type", expression = "java(entity.getType() != null ? entity.getType().name() : \"IMAGE\")")
    MediaAsset toDomain(MediaAssetEntity entity);

    @Mapping(target = "type", expression = "java(domain.getType() != null ? com.atelie.ecommerce.infrastructure.persistence.media.MediaAssetType.valueOf(domain.getType()) : com.atelie.ecommerce.infrastructure.persistence.media.MediaAssetType.IMAGE)")
    MediaAssetEntity toEntity(MediaAsset domain);
}
