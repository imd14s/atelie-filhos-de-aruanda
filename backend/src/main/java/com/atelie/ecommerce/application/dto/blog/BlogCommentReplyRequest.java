package com.atelie.ecommerce.application.dto.blog;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.NotBlank;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BlogCommentReplyRequest {
	@NotBlank(message = "A resposta não pode estar vazia.")
	private String reply;
}
