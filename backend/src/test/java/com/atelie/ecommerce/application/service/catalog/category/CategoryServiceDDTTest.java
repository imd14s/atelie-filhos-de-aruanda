package com.atelie.ecommerce.application.service.catalog.category;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import com.atelie.ecommerce.domain.catalog.category.dto.CreateCategoryRequest;
import com.atelie.ecommerce.domain.catalog.model.Category;
import com.atelie.ecommerce.domain.catalog.model.Product;
import com.atelie.ecommerce.domain.catalog.repository.CategoryRepository;
import com.atelie.ecommerce.domain.catalog.repository.ProductRepository;

@ExtendWith(MockitoExtension.class)
@DisplayName("[DDT] CategoryService - Data-Driven Tests")
class CategoryServiceDDTTest {

	@Mock
	private CategoryRepository repository;

	@Mock
	private ProductRepository productRepository;

	@InjectMocks
	private CategoryService categoryService;

	private CreateCategoryRequest validRequest;
	private Category existingCategory;

	@BeforeEach
	void setUp() {
		validRequest = new CreateCategoryRequest("Roupas", true);
		existingCategory = Category.builder()
				.id(UUID.randomUUID())
				.name("Roupas")
				.active(true)
				.build();
	}

	@Test
	@DisplayName("[CF] Create valid category should succeed")
	void create_ValidRequest_ShouldSucceed() {
		when(repository.existsByNameIgnoreCase("Roupas")).thenReturn(false);
		when(repository.save(any(Category.class))).thenAnswer(invocation -> {
			Category domain = invocation.getArgument(0);
			domain.setId(UUID.randomUUID());
			return domain;
		});

		Category result = categoryService.create(validRequest);

		assertNotNull(result);
		assertEquals("Roupas", result.getTitle());
		assertTrue(result.getActive());
		verify(repository).save(any(Category.class));
	}

	@Test
	@DisplayName("[CF] Create category with null active should default to true")
	void create_NullActive_ShouldDefaultToTrue() {
		CreateCategoryRequest request = new CreateCategoryRequest("Teste", null);
		when(repository.existsByNameIgnoreCase("Teste")).thenReturn(false);
		when(repository.save(any(Category.class))).thenAnswer(invocation -> {
			Category domain = invocation.getArgument(0);
			domain.setId(UUID.randomUUID());
			domain.setCreatedAt(LocalDateTime.now());
			return domain;
		});

		Category result = categoryService.create(request);

		assertTrue(result.getActive());
	}

	@Test
	@DisplayName("[FE] Create duplicate name should throw DuplicateResourceException")
	void create_DuplicateName_ShouldThrowException() {
		when(repository.existsByNameIgnoreCase("Roupas")).thenReturn(true);

		assertThrows(com.atelie.ecommerce.domain.exception.DuplicateResourceException.class, () -> {
			categoryService.create(validRequest);
		});
	}

	@Test
	@DisplayName("[FE] Create with null name should throw IllegalArgumentException")
	void create_NullName_ShouldThrowException() {
		CreateCategoryRequest request = new CreateCategoryRequest(null, true);

		assertThrows(IllegalArgumentException.class, () -> {
			categoryService.create(request);
		});
	}

	@Test
	@DisplayName("[FE] Create with empty name should throw IllegalArgumentException")
	void create_EmptyName_ShouldThrowException() {
		CreateCategoryRequest request = new CreateCategoryRequest("", true);

		assertThrows(IllegalArgumentException.class, () -> {
			categoryService.create(request);
		});
	}

	@Test
	@DisplayName("[SI] XSS in name should be rejected")
	void create_XSSInName_ShouldThrowException() {
		CreateCategoryRequest request = new CreateCategoryRequest("<script>alert(1)</script>", true);

		assertThrows(IllegalArgumentException.class, () -> {
			categoryService.create(request);
		});
	}

	@Test
	@DisplayName("[SI] SQL Injection in name should be rejected")
	void create_SQLInjectionInName_ShouldThrowException() {
		CreateCategoryRequest request = new CreateCategoryRequest("'; DROP TABLE categories; --", true);

		assertThrows(IllegalArgumentException.class, () -> {
			categoryService.create(request);
		});
	}

	@Test
	@DisplayName("[CF] List all categories should return all active and inactive")
	void list_AllCategories_ShouldReturnList() {
		Category cat1 = Category.builder().id(UUID.randomUUID()).name("Cat1").active(true).build();
		Category cat2 = Category.builder().id(UUID.randomUUID()).name("Cat2").active(false).build();

		when(repository.findAll()).thenReturn(List.of(cat1, cat2));

		List<Category> result = categoryService.list();

		assertEquals(2, result.size());
	}

	@Test
	@DisplayName("[CF] Find by existing ID should return category")
	void findById_ExistingId_ShouldReturnCategory() {
		when(repository.findById(existingCategory.getId())).thenReturn(Optional.of(existingCategory));

		Category result = categoryService.findById(existingCategory.getId());

		assertNotNull(result);
		assertEquals(existingCategory.getTitle(), result.getTitle());
	}

	@Test
	@DisplayName("[FE] Find by non-existing ID should throw NotFoundException")
	void findById_NonExistingId_ShouldThrowException() {
		UUID randomId = UUID.randomUUID();
		when(repository.findById(randomId)).thenReturn(Optional.empty());

		assertThrows(com.atelie.ecommerce.domain.exception.NotFoundException.class, () -> {
			categoryService.findById(randomId);
		});
	}

    @Test
    @DisplayName("[CF] Delete non-protected category should succeed")
    void delete_NonProtectedCategory_ShouldSucceed() {
        Category category = Category.builder().id(UUID.randomUUID()).name("Teste").active(true).build();
        when(repository.findById(category.getId())).thenReturn(Optional.of(category));
        when(productRepository.findByCategoryId(category.getId())).thenReturn(List.of());

        assertDoesNotThrow(() -> categoryService.delete(category.getId()));
        verify(repository).delete(category);
    }

    @Test
    @DisplayName("[FE] Delete category with products should move products to Others and succeed")
    void delete_CategoryWithProducts_ShouldMoveToOthersAndSucceed() {
        Category category = Category.builder().id(UUID.randomUUID()).name("Roupas").active(true).build();
        
        Category othersCategory = Category.builder().id(UUID.randomUUID()).name("Outros").active(true).build();
        
        Product product = Product.builder()
            .id(UUID.randomUUID())
            .title("Produto Teste")
            .categoryId(category.getId())
            .build();

        when(repository.findById(category.getId())).thenReturn(Optional.of(category));
        when(productRepository.findByCategoryId(category.getId())).thenReturn(List.of(product));
        when(repository.findByNameIgnoreCase("Outros")).thenReturn(Optional.of(othersCategory));
        doNothing().when(productRepository).saveAll(any());

        assertDoesNotThrow(() -> categoryService.delete(category.getId()));
        verify(productRepository).saveAll(any());
        verify(repository).delete(category);
    }

	@Test
	@DisplayName("[FE] Delete 'Outros' category should throw BusinessException")
	void delete_OthersCategory_ShouldThrowException() {
		Category others = Category.builder().id(UUID.randomUUID()).name("Outros").active(true).build();
		when(repository.findById(others.getId())).thenReturn(Optional.of(others));

		assertThrows(com.atelie.ecommerce.domain.exception.BusinessException.class, () -> {
			categoryService.delete(others.getId());
		});
	}

	@Test
	@DisplayName("[FE] Delete non-existing category should throw NotFoundException")
	void delete_NonExistingCategory_ShouldThrowException() {
		UUID randomId = UUID.randomUUID();
		when(repository.findById(randomId)).thenReturn(Optional.empty());

		assertThrows(com.atelie.ecommerce.domain.exception.NotFoundException.class, () -> {
			categoryService.delete(randomId);
		});
	}

	@Test
	@DisplayName("[CF] Update category should succeed")
	void update_ValidRequest_ShouldSucceed() {
		Category category = Category.builder().id(UUID.randomUUID()).name("Old Name").active(true).build();
		when(repository.findById(category.getId())).thenReturn(Optional.of(category));
		when(repository.existsByNameIgnoreCase("New Name")).thenReturn(false);
		when(repository.save(any(Category.class))).thenAnswer(invocation -> invocation.getArgument(0));

		CreateCategoryRequest request = new CreateCategoryRequest("New Name", false);
		Category result = categoryService.update(category.getId(), request);

		assertEquals("New Name", result.getTitle());
		assertFalse(result.getActive());
	}

	@Test
	@DisplayName("[FE] Update to duplicate name should throw DuplicateResourceException")
	void update_DuplicateName_ShouldThrowException() {
		Category category = Category.builder().id(UUID.randomUUID()).name("Cat1").active(true).build();
		Category otherCategory = Category.builder().id(UUID.randomUUID()).name("Cat2").active(true).build();

		when(repository.findById(category.getId())).thenReturn(Optional.of(category));
		when(repository.existsByNameIgnoreCase("Cat2")).thenReturn(true);

		CreateCategoryRequest request = new CreateCategoryRequest("Cat2", true);

		assertThrows(com.atelie.ecommerce.domain.exception.DuplicateResourceException.class, () -> {
			categoryService.update(category.getId(), request);
		});
	}

	@Test
	@DisplayName("[BC] List with pagination should return paged results")
	void list_Pageable_ShouldReturnPagedResults() {
		PageRequest pageable = PageRequest.of(0, 10);
		Page<Category> page = new PageImpl<>(List.of(existingCategory));
		when(repository.findAll(pageable)).thenReturn(page);

		Page<Category> result = categoryService.list(pageable);

		assertEquals(1, result.getTotalElements());
	}
}
