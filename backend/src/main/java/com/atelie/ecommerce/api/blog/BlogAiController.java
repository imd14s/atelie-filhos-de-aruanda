package com.atelie.ecommerce.api.blog;

import lombok.RequiredArgsConstructor;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.atelie.ecommerce.application.dto.blog.AiGenerateBlogContentRequest;
import com.atelie.ecommerce.application.dto.blog.AiGenerateBlogCoverRequest;
import com.atelie.ecommerce.application.dto.blog.AiGeneratedBlogContentResponse;
import com.atelie.ecommerce.application.dto.blog.AiGeneratedBlogCoverResponse;
import com.atelie.ecommerce.application.service.ai.VertexBlogContentService;
import com.atelie.ecommerce.application.service.ai.VertexImageGenerationService;

/**
 * Endpoints de IA para a criação/edição de artigos de blog (Vertex AI). Stateless:
 * não exigem um post já salvo. Restritos a ADMIN, espelhando o controller de blog
 * administrativo.
 */
@RestController
@RequestMapping("/api/admin/blog")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class BlogAiController {

	private final VertexBlogContentService vertexBlogContentService;
	private final VertexImageGenerationService vertexImageGenerationService;

	/**
	 * Gera/melhora o título e o artigo a partir do título (e do conteúdo atual, se
	 * houver), respeitando o pré-prompt de blog configurado em Configurações → IA.
	 *
	 * @param request título atual, conteúdo atual (opcional) e instrução extra (opcional).
	 * @return título e artigo gerados (HTML), com as imagens originais preservadas.
	 */
	@PostMapping("/ai/generate-content")
	public ResponseEntity<AiGeneratedBlogContentResponse> generateContent(
			@RequestBody AiGenerateBlogContentRequest request) {
		VertexBlogContentService.GeneratedBlogContent generated = vertexBlogContentService.generate(request.title(),
				request.content(), request.instrucaoExtra());
		return ResponseEntity.ok(new AiGeneratedBlogContentResponse(generated.title(), generated.content()));
	}

	/**
	 * Gera a imagem de capa do artigo a partir do título (e instrução extra opcional),
	 * respeitando o pré-prompt de capa configurado em Configurações → IA. A imagem é
	 * armazenada e a URL pública é devolvida para uso como capa.
	 *
	 * @param request título, conteúdo do artigo e instrução extra (opcional).
	 * @return URL pública da capa gerada e já armazenada.
	 */
	@PostMapping("/ai/generate-cover")
	public ResponseEntity<AiGeneratedBlogCoverResponse> generateCover(
			@RequestBody AiGenerateBlogCoverRequest request) {
		String imageUrl = vertexImageGenerationService.generateCover(request.title(), request.content(),
				request.instrucaoExtra());
		return ResponseEntity.ok(new AiGeneratedBlogCoverResponse(imageUrl));
	}
}
