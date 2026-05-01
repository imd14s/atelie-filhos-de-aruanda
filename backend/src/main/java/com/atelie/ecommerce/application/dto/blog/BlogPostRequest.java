package com.atelie.ecommerce.application.dto.blog;

import java.util.List;
import java.util.UUID;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import com.atelie.ecommerce.application.validator.NoMaliciousContent;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BlogPostRequest {
	
	public static class BlogPostRequestBuilder {
		public BlogPostRequestBuilder name(String name) {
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
}