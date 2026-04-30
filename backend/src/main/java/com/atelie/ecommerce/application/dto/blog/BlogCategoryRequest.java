package com.atelie.ecommerce.application.dto.blog;

import java.util.UUID;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.NotBlank;

import com.atelie.ecommerce.application.validator.NoMaliciousContent;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BlogCategoryRequest {
	
	public static class BlogCategoryRequestBuilder {
		public BlogCategoryRequestBuilder title(String title) {
			this.name = title;
			return this;
		}
	}

	public String getTitle() {
		return getName();
	}

	public void setTitle(String title) {
		setName(title);
	}
	@NotBlank(message = "O nome da categoria é obrigatório.")
	@NoMaliciousContent(message = "O nome da categoria contém caracteres ou padrões não permitidos")
	private String name;

	private UUID parentId;
	private Boolean active;

    

}
