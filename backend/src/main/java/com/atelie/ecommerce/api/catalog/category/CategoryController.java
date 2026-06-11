package com.atelie.ecommerce.api.catalog.category;

import jakarta.validation.Valid;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.atelie.ecommerce.application.dto.catalog.category.CategoryResponse;
import com.atelie.ecommerce.application.dto.catalog.category.CreateCategoryRequest;
import com.atelie.ecommerce.application.dto.common.ErrorResponse;
import com.atelie.ecommerce.application.service.catalog.category.CategoryService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/api/categories")
@Tag(name = "Categorias", description = "Gestão de categorias de produtos")
public class CategoryController {

	private final CategoryService service;

	public CategoryController(CategoryService service) {
		this.service = service;
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	@PreAuthorize("hasRole('ADMIN')")
	@Operation(summary = "Criar categoria", description = "Cria uma nova categoria de produtos")
	@ApiResponses({@ApiResponse(responseCode = "201", description = "Categoria criada com sucesso"),
			@ApiResponse(responseCode = "400", description = "Dados inválidos", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
			@ApiResponse(responseCode = "409", description = "Categoria com este nome já existe", content = @Content(schema = @Schema(implementation = ErrorResponse.class)))})
	public CategoryResponse create(@Valid @RequestBody CreateCategoryRequest request) {
		var domain = new com.atelie.ecommerce.domain.catalog.category.dto.CreateCategoryRequest(request.getName(),
				request.getActive());
		com.atelie.ecommerce.domain.catalog.model.Category category = service.create(domain);
		return mapToResponse(category);
	}

	@GetMapping
	@Operation(summary = "Listar categorias", description = "Retorna categorias cadastradas com paginação")
	@ApiResponse(responseCode = "200", description = "Página de categorias retornada com sucesso")
	public Page<CategoryResponse> listAll(@PageableDefault(size = 20) Pageable pageable) {
		return service.listAll(pageable).map(this::mapToResponse);
	}

	@GetMapping("/{id}")
	@Operation(summary = "Buscar categoria por ID", description = "Retorna uma categoria específica (público)")
	@ApiResponses({@ApiResponse(responseCode = "200", description = "Categoria encontrada"),
			@ApiResponse(responseCode = "404", description = "Categoria não encontrada")})
	public CategoryResponse getById(@PathVariable java.util.UUID id) {
		com.atelie.ecommerce.domain.catalog.model.Category category = service.findById(id);
		return mapToResponse(category);
	}

	@GetMapping("/slug/{slug}")
	@Operation(summary = "Buscar categoria por slug", description = "Retorna uma categoria pelo slug público (ex.: /api/categories/slug/velas)")
	@ApiResponses({@ApiResponse(responseCode = "200", description = "Categoria encontrada"),
			@ApiResponse(responseCode = "404", description = "Categoria não encontrada")})
	public CategoryResponse getBySlug(@PathVariable String slug) {
		com.atelie.ecommerce.domain.catalog.model.Category category = service.findBySlug(slug);
		return mapToResponse(category);
	}

	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	@PreAuthorize("hasRole('ADMIN')")
	@Operation(summary = "Deletar categoria", description = "Remove uma categoria pelo ID")
	@ApiResponses({@ApiResponse(responseCode = "204", description = "Categoria removida com sucesso"),
			@ApiResponse(responseCode = "400", description = "Categoria padrão não pode ser excluída"),
			@ApiResponse(responseCode = "404", description = "Categoria não encontrada")})
	public void delete(@PathVariable java.util.UUID id) {
		service.delete(id);
	}

	@PutMapping("/{id}")
	@PreAuthorize("hasRole('ADMIN')")
	@Operation(summary = "Atualizar categoria", description = "Atualiza os dados de uma categoria existente")
	@ApiResponses({@ApiResponse(responseCode = "200", description = "Categoria atualizada com sucesso"),
			@ApiResponse(responseCode = "404", description = "Categoria não encontrada"),
			@ApiResponse(responseCode = "409", description = "Nome de categoria já em uso")})
	public CategoryResponse update(@PathVariable java.util.UUID id,
			@Valid @RequestBody CreateCategoryRequest request) {
		var domain = new com.atelie.ecommerce.domain.catalog.category.dto.CreateCategoryRequest(request.getName(),
				request.getActive());
		com.atelie.ecommerce.domain.catalog.model.Category category = service.update(id, domain);
		return mapToResponse(category);
	}

	private CategoryResponse mapToResponse(com.atelie.ecommerce.domain.catalog.model.Category category) {
		return new CategoryResponse(category.getId(), category.getName(), category.getSlug(), category.getActive());
	}
}
