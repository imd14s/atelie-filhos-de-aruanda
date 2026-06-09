package com.atelie.ecommerce.application.service.catalog.category;

import java.util.List;
import java.util.UUID;
import java.util.regex.Pattern;

import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.atelie.ecommerce.core.util.SlugUtil;
import com.atelie.ecommerce.domain.catalog.category.dto.CreateCategoryRequest;
import com.atelie.ecommerce.domain.catalog.model.Category;
import com.atelie.ecommerce.domain.catalog.model.Product;
import com.atelie.ecommerce.domain.catalog.repository.CategoryRepository;
import com.atelie.ecommerce.domain.catalog.repository.ProductRepository;
import com.atelie.ecommerce.domain.exception.DuplicateResourceException;

@Service
@lombok.RequiredArgsConstructor
public class CategoryService {

	private static final Pattern XSS_PATTERN = Pattern.compile("<[^>]*>|script|javascript|onerror|onload|onclick",
			Pattern.CASE_INSENSITIVE);

	private static final Pattern SQL_INJECTION_PATTERN = Pattern.compile(
			"(\\b(SELECT|INSERT|UPDATE|DELETE|DROP|UNION|ALTER|CREATE|TRUNCATE)\\b|;|--|\\bxp_\\b)",
			Pattern.CASE_INSENSITIVE);

	private final CategoryRepository repository;
	private final ProductRepository productRepository;

	@CacheEvict(value = "categories", allEntries = true)
	public Category create(CreateCategoryRequest request) {
		// Validar entrada para segurança
		validateCategoryName(request.name());

		if (repository.existsByNameIgnoreCase(request.name())) {
			throw new DuplicateResourceException("Já existe uma categoria com o nome '" + request.name() + "'");
		}

		String slug = SlugUtil.slugify(request.name());
		if (slug.isBlank()) {
			throw new IllegalArgumentException("Nome da categoria não pode gerar um slug vazio");
		}
		if (repository.existsBySlug(slug)) {
			throw new DuplicateResourceException("Já existe uma categoria com o slug '" + slug + "'");
		}

		Category category = Category.builder()
				.name(request.name())
				.slug(slug)
				.active(request.active() != null ? request.active() : true)
				.build();

		return repository.save(category);
	}

	private void validateCategoryName(String name) {
		if (name == null || name.isBlank()) {
			throw new IllegalArgumentException("O nome da categoria é obrigatório");
		}

		if (name.length() < 1 || name.length() > 100) {
			throw new IllegalArgumentException("O nome deve ter entre 1 e 100 caracteres");
		}

		// Verificação de XSS
		if (XSS_PATTERN.matcher(name).find()) {
			throw new IllegalArgumentException("Nome contém caracteres inválidos (XSS detectada)");
		}

		// Verificação de SQL Injection
		if (SQL_INJECTION_PATTERN.matcher(name).find()) {
			throw new IllegalArgumentException("Nome contém caracteres inválidos (SQL Injection detectada)");
		}
	}

	@Cacheable("categories")
	public List<Category> listAll() {
		return repository.findAll();
	}

	public List<Category> list() {
		return listAll();
	}

	public Page<Category> list(Pageable pageable) {
		return listAll(pageable);
	}

	public Page<Category> listAll(Pageable pageable) {
		return repository.findAll(pageable);
	}

	public Category findById(UUID categoryId) {
		return repository.findById(categoryId).orElseThrow(
				() -> new com.atelie.ecommerce.domain.exception.NotFoundException("Categoria não encontrada."));
	}

	public Category findBySlug(String slug) {
		return repository.findBySlug(slug).orElseThrow(
				() -> new com.atelie.ecommerce.domain.exception.NotFoundException("Categoria não encontrada com slug: " + slug));
	}

	@CacheEvict(value = "categories", allEntries = true)
	@Transactional
	public void delete(UUID categoryId) {
		Category category = repository.findById(categoryId).orElseThrow(
				() -> new com.atelie.ecommerce.domain.exception.NotFoundException("Categoria não encontrada."));

		// Se for a própria categoria 'Outros', não permite deletar para manter a
		// integridade do sistema
		if ("Outros".equalsIgnoreCase(category.getName())) {
			throw new com.atelie.ecommerce.domain.exception.BusinessException(
					"A categoria padrão 'Outros' não pode ser excluída.");
		}

		// Se houver produtos vinculados (ativos ou deletados), move para 'Outros'
		List<Product> allProducts = productRepository.findByCategoryId(categoryId);
		if (!allProducts.isEmpty()) {
			Category othersCategory = repository.findByNameIgnoreCase("Outros").orElseGet(() -> {
				Category newCategory = Category.builder().name("Outros").active(true).build();
				return repository.save(newCategory);
			});

			allProducts.forEach(product -> product.setCategoryId(othersCategory.getId()));
			productRepository.saveAll(allProducts);
			productRepository.flush(); // Garante a atualização antes da deleção da categoria
		}

		try {
			repository.delete(category);
			repository.flush();
		} catch (Exception exception) {
			throw new com.atelie.ecommerce.domain.exception.BusinessException(
					"Não foi possível excluir a categoria: existem restrições de integridade pendentes.");
		}
	}

	@CacheEvict(value = "categories", allEntries = true)
	@Transactional
	public Category update(UUID categoryId, CreateCategoryRequest request) {
		Category category = repository.findById(categoryId).orElseThrow(
				() -> new com.atelie.ecommerce.domain.exception.NotFoundException("Categoria não encontrada."));

		// Validar nome duplicado (se mudou o nome)
		if (!category.getName().equalsIgnoreCase(request.name()) && repository.existsByNameIgnoreCase(request.name())) {
			throw new DuplicateResourceException("Já existe uma categoria com o nome '" + request.name() + "'");
		}

		// Se nome mudou, regenera o slug
		if (!category.getName().equals(request.name())) {
			String newSlug = SlugUtil.slugify(request.name());
			if (newSlug.isBlank()) {
				throw new IllegalArgumentException("Nome da categoria não pode gerar um slug vazio");
			}
			if (!newSlug.equals(category.getSlug()) && repository.existsBySlug(newSlug)) {
				throw new DuplicateResourceException("Já existe uma categoria com o slug '" + newSlug + "'");
			}
			category.setSlug(newSlug);
		}

		category.setName(request.name());
		if (request.active() != null) {
			category.setActive(request.active());
		}
		category.setUpdatedAt(java.time.LocalDateTime.now());

		return repository.save(category);
	}
}
