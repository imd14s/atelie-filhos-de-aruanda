package com.atelie.ecommerce.application.dto.blog;

import java.util.UUID;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import com.atelie.ecommerce.application.validator.NoMaliciousContent;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BlogCategoryRequest {
	
	public static class BlogCategoryRequestBuilder {
		public BlogCategoryRequestBuilder name(String name) {
			this.title = name;
			return this;
		}
	}

	public String getName() {
		return getTitle();
	}

	public void setName(String name) {
		setTitle(name);
	}
	@NotBlank(message = "O nome da categoria é obrigatório.")
	@Size(max = 255, message = "O nome da categoria não pode exceder 255 caracteres.")
	@NoMaliciousContent(message = "O nome da categoria contém caracteres ou padrões não permitidos")
	private String title;

	private UUID parentId;
	private Boolean active;

}