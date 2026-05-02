package com.atelie.ecommerce.application.dto.blog;

import java.util.UUID;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import com.atelie.ecommerce.application.validator.NoMaliciousContent;

public class BlogCategoryRequest {

	@NotBlank(message = "O nome da categoria é obrigatório.")
	@Size(max = 255, message = "O nome da categoria não pode exceder 255 caracteres.")
	@NoMaliciousContent(message = "O nome da categoria contém caracteres ou padrões não permitidos")
	private String title;

	private UUID parentId;
	private Boolean active;

	public BlogCategoryRequest() {
	}

	public BlogCategoryRequest(String title, UUID parentId, Boolean active) {
		this.title = title;
		this.parentId = parentId;
		this.active = active;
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

	public UUID getParentId() {
		return parentId;
	}

	public void setParentId(UUID parentId) {
		this.parentId = parentId;
	}

	public Boolean getActive() {
		return active;
	}

	public void setActive(Boolean active) {
		this.active = active;
	}

	public static BlogCategoryRequestBuilder builder() {
		return new BlogCategoryRequestBuilder();
	}

	public static class BlogCategoryRequestBuilder {
		private String title;
		private UUID parentId;
		private Boolean active;

		public BlogCategoryRequestBuilder title(String title) {
			this.title = title;
			return this;
		}

		public BlogCategoryRequestBuilder name(String name) {
			this.title = name;
			return this;
		}

		public BlogCategoryRequestBuilder parentId(UUID parentId) {
			this.parentId = parentId;
			return this;
		}

		public BlogCategoryRequestBuilder active(Boolean active) {
			this.active = active;
			return this;
		}

		public BlogCategoryRequest build() {
			return new BlogCategoryRequest(title, parentId, active);
		}
	}
}