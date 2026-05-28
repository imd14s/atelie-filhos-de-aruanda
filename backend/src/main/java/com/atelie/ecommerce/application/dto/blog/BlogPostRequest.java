package com.atelie.ecommerce.application.dto.blog;

import java.util.List;
import java.util.UUID;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import com.atelie.ecommerce.application.validator.NoMaliciousContent;

public class BlogPostRequest {

	@NotBlank(message = "O título do artigo é obrigatório.")
	@NoMaliciousContent(message = "O título contém caracteres ou padrões não permitidos")
	private String title;

	private String content; // Rich Text

	@NotBlank(message = "A imagem de capa é obrigatória.")
	private String coverImageUrl; // Cover image URL (uploaded via /api/media/upload)

	private String videoUrl; // YouTube

	@NotNull(message = "A categoria do artigo é obrigatória.")
	private UUID categoryId;

	private UUID productId; // Main Product (Optional)
	private Boolean active;
	private List<BlogPostProductDto> products;

	public BlogPostRequest() {
	}

	public BlogPostRequest(String title, String content, String coverImageUrl, String videoUrl, UUID categoryId,
			UUID productId, Boolean active, List<BlogPostProductDto> products) {
		this.title = title;
		this.content = content;
		this.coverImageUrl = coverImageUrl;
		this.videoUrl = videoUrl;
		this.categoryId = categoryId;
		this.productId = productId;
		this.active = active;
		this.products = products;
	}

	public String getTitle() {
		return title;
	}

	public void setTitle(String title) {
		this.title = title;
	}

	public String getName() {
		return title;
	}

	public void setName(String name) {
		this.title = name;
	}

	public String getContent() {
		return content;
	}

	public void setContent(String content) {
		this.content = content;
	}

	public String getCoverImageUrl() {
		return coverImageUrl;
	}

	public void setCoverImageUrl(String coverImageUrl) {
		this.coverImageUrl = coverImageUrl;
	}

	public String getVideoUrl() {
		return videoUrl;
	}

	public void setVideoUrl(String videoUrl) {
		this.videoUrl = videoUrl;
	}

	public UUID getCategoryId() {
		return categoryId;
	}

	public void setCategoryId(UUID categoryId) {
		this.categoryId = categoryId;
	}

	public UUID getProductId() {
		return productId;
	}

	public void setProductId(UUID productId) {
		this.productId = productId;
	}

	public Boolean getActive() {
		return active;
	}

	public void setActive(Boolean active) {
		this.active = active;
	}

	public List<BlogPostProductDto> getProducts() {
		return products;
	}

	public void setProducts(List<BlogPostProductDto> products) {
		this.products = products;
	}

	public static BlogPostRequestBuilder builder() {
		return new BlogPostRequestBuilder();
	}

	public static class BlogPostRequestBuilder {
		private String title;
		private String content;
		private String coverImageUrl;
		private String videoUrl;
		private UUID categoryId;
		private UUID productId;
		private Boolean active;
		private List<BlogPostProductDto> products;

		public BlogPostRequestBuilder title(String title) {
			this.title = title;
			return this;
		}

		public BlogPostRequestBuilder name(String name) {
			this.title = name;
			return this;
		}

		public BlogPostRequestBuilder content(String content) {
			this.content = content;
			return this;
		}

		public BlogPostRequestBuilder coverImageUrl(String coverImageUrl) {
			this.coverImageUrl = coverImageUrl;
			return this;
		}

		public BlogPostRequestBuilder videoUrl(String videoUrl) {
			this.videoUrl = videoUrl;
			return this;
		}

		public BlogPostRequestBuilder categoryId(UUID categoryId) {
			this.categoryId = categoryId;
			return this;
		}

		public BlogPostRequestBuilder productId(UUID productId) {
			this.productId = productId;
			return this;
		}

		public BlogPostRequestBuilder active(Boolean active) {
			this.active = active;
			return this;
		}

		public BlogPostRequestBuilder products(List<BlogPostProductDto> products) {
			this.products = products;
			return this;
		}

		public BlogPostRequest build() {
			return new BlogPostRequest(title, content, coverImageUrl, videoUrl, categoryId, productId, active,
					products);
		}
	}
}