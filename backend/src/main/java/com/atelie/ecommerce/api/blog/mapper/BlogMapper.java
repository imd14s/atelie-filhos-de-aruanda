package com.atelie.ecommerce.api.blog.mapper;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;

import com.atelie.ecommerce.application.dto.blog.*;
import com.atelie.ecommerce.domain.blog.model.*;
import com.atelie.ecommerce.infrastructure.persistence.blog.BlogPostProductEntity;

@Component
public class BlogMapper {

public BlogCategoryResponse toResponse(BlogCategory category) {
if (category == null)
return null;
return BlogCategoryResponse.builder().id(category.getId()).title(category.getTitle()).slug(category.getSlug())
.parentId(category.getParentId()).active(category.getActive()).createdAt(category.getCreatedAt())
.updatedAt(category.getUpdatedAt()).build();
}

public List<BlogCategoryResponse> toCategoryResponseList(List<BlogCategory> categories) {
if (categories == null)
return List.of();
return categories.stream().map(this::toResponse).collect(Collectors.toList());
}

public BlogPostResponse toResponse(BlogPost post, List<BlogPostProductDto> products) {
if (post == null)
return null;
return BlogPostResponse.builder().id(post.getId()).title(post.getTitle()).slug(post.getSlug())
.content(post.getContent()).coverImageUrl(post.getCoverImageUrl()).videoUrl(post.getVideoUrl())
.categoryId(post.getCategoryId()).productId(post.getProductId()).active(post.getActive())
.createdAt(post.getCreatedAt()).updatedAt(post.getUpdatedAt()).products(products).build();
}

public BlogCommentResponse toResponse(BlogComment comment, String userName, String userPhotoUrl, String postTitle) {
if (comment == null)
return null;
return BlogCommentResponse.builder().id(comment.getId()).postId(comment.getPostId()).postTitle(postTitle)
.userId(comment.getUserId()).userName(userName).userPhotoUrl(userPhotoUrl).content(comment.getContent())
.status(comment.getStatus()).createdAt(comment.getCreatedAt()).reply(comment.getReply())
.repliedAt(comment.getRepliedAt()).build();
}

public BlogPostProductEntity toEntity(BlogPostProduct product) {
if (product == null)
return null;
BlogPostProductEntity entity = new BlogPostProductEntity();
entity.setLinkId(UUID.randomUUID());
entity.setPostId(product.getPostId());
entity.setProductId(product.getProductId());
entity.setPosition(product.getPosition());
return entity;
}

public BlogPostProduct toDomainProduct(BlogPostProductEntity entity) {
if (entity == null)
return null;
BlogPostProduct product = new BlogPostProduct();
product.setId(entity.getLinkId());
product.setPostId(entity.getPostId());
product.setProductId(entity.getProductId());
product.setPosition(entity.getPosition());
return product;
}

public List<BlogPostProduct> toDomainProductList(List<BlogPostProductEntity> entities) {
if (entities == null)
return List.of();
return entities.stream().map(this::toDomainProduct).collect(Collectors.toList());
}
}
