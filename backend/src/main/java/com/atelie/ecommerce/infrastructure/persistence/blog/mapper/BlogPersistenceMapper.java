package com.atelie.ecommerce.infrastructure.persistence.blog.mapper;

import java.util.List;
import java.util.stream.Collectors;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.springframework.data.domain.Page;

import com.atelie.ecommerce.domain.blog.model.BlogCategory;
import com.atelie.ecommerce.domain.blog.model.BlogComment;
import com.atelie.ecommerce.domain.blog.model.BlogPost;
import com.atelie.ecommerce.domain.blog.model.BlogPostProduct;
import com.atelie.ecommerce.infrastructure.persistence.blog.BlogCategoryEntity;
import com.atelie.ecommerce.infrastructure.persistence.blog.BlogCommentEntity;
import com.atelie.ecommerce.infrastructure.persistence.blog.BlogPostEntity;
import com.atelie.ecommerce.infrastructure.persistence.blog.BlogPostProductEntity;

@Mapper(componentModel = "spring")
public interface BlogPersistenceMapper {

BlogPost toDomain(BlogPostEntity entity);

BlogPostEntity toEntity(BlogPost domain);

BlogCategory toDomain(BlogCategoryEntity entity);

BlogCategoryEntity toEntity(BlogCategory domain);

// O dominio chama de "id" o que a entidade expoe como "linkId" (coluna "id").
@Mapping(target = "id", source = "linkId")
BlogPostProduct toDomain(BlogPostProductEntity entity);

@Mapping(target = "linkId", ignore = true)
BlogPostProductEntity toEntity(BlogPostProduct domain);

BlogComment toDomain(BlogCommentEntity entity);

BlogCommentEntity toEntity(BlogComment domain);

	default Page<BlogPost> toDomainPostPage(Page<BlogPostEntity> entities) {
		return entities.map(this::toDomain);
	}

	default Page<BlogCategory> toDomainCategoryPage(Page<BlogCategoryEntity> entities) {
		return entities.map(this::toDomain);
	}

	default Page<BlogComment> toDomainCommentPage(Page<BlogCommentEntity> entities) {
		return entities.map(this::toDomain);
	}

	default List<BlogPostProduct> toDomainProductList(List<BlogPostProductEntity> entities) {
		return entities.stream().map(this::toDomain).collect(Collectors.toList());
	}
	
	default List<BlogCategory> toDomainCategoryList(List<BlogCategoryEntity> entities) {
		return entities.stream().map(this::toDomain).collect(Collectors.toList());
	}
	
	default List<BlogPost> toDomainPostList(List<BlogPostEntity> entities) {
		return entities.stream().map(this::toDomain).collect(Collectors.toList());
	}
}
