package com.atelie.ecommerce.infrastructure.persistence.review.mapper;

import com.atelie.ecommerce.domain.catalog.model.Review;
import com.atelie.ecommerce.infrastructure.persistence.review.ReviewEntity;
import com.atelie.ecommerce.infrastructure.persistence.review.ReviewMediaEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

import java.util.List;
import java.util.stream.Collectors;

@Mapper(componentModel = "spring")
public interface ReviewPersistenceMapper {

    @Mapping(target = "userId", expression = "java(entity.getUser().getId().toString())")
    @Mapping(target = "productId", expression = "java(entity.getProduct().getId().toString())")
    @Mapping(target = "orderId", expression = "java(entity.getOrderId() != null ? entity.getOrderId().toString() : null)")
    @Mapping(target = "mediaUrls", source = "media", qualifiedByName = "mapReviewMediaToUrls")
    @Mapping(target = "approved", expression = "java(\"APPROVED\".equals(entity.getStatus()))")
    Review toDomain(ReviewEntity entity);

    @Named("mapReviewMediaToUrls")
    default List<String> mapReviewMediaToUrls(List<ReviewMediaEntity> media) {
        if (media == null) return List.of();
        return media.stream()
                .map(ReviewMediaEntity::getUrl)
                .collect(Collectors.toList());
    }
}
