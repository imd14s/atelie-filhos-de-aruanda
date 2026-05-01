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
import com.atelie.ecommerce.domain.exception.BusinessException;
import com.atelie.ecommerce.domain.exception.DuplicateResourceException;
import com.atelie.ecommerce.domain.exception.NotFoundException;
import com.atelie.ecommerce.infrastructure.persistence.category.CategoryEntity;
import com.atelie.ecommerce.infrastructure.persistence.category.JpaCategoryRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductRepository;

@ExtendWith(MockitoExtension.class)
@DisplayName("[DDT] CategoryService - Data-Driven Tests")
class CategoryServiceDDTTest {

	@Mock
	private JpaCategoryRepository repository;

	@Mock
	private JpaProductRepository productRepository;

	@InjectMocks
	private CategoryService categoryService;

	private CreateCategoryRequest validRequest;
	private CategoryEntity existingCategory;

	@BeforeEach
	void setUp() {
		validRequest = new CreateCategoryRequest("Roupas", true);
		existingCategory = new CategoryEntity("Roupas", true);
		existingCategory.setId(UUID.randomUUID());
	}

	@Test
	@DisplayName("[CF] Create valid category should succeed")
	void create_ValidRequest_ShouldSucceed() {
		when(repository.existsByNameIgnoreCase("Roupas")).thenReturn(false);
		when(repository.save(any(CategoryEntity.class))).thenAnswer(invocation -> {
			CategoryEntity entity = invocation.getArgument(0);
			entity.setId(UUID.randomUUID());
			entity.setCreatedAt(LocalDateTime.now());
			return entity;
		});

		Category result = categoryService.create(validRequest);

		assertNotNull(result);
		assertEquals("Roupas", result.getTitle());
		assertTrue(result.getActive());
		verify(repository).save(any(CategoryEntity.class));
	}

	@Test
	@DisplayName("[CF] Create category with null active should default to true")
	void create_NullActive_ShouldDefaultToTrue() {
		CreateCategoryRequest request = new CreateCategoryRequest("Teste", null);
		when(repository.existsByNameIgnoreCase("Teste")).thenReturn(false);
		when(repository.save(any(CategoryEntity.class))).thenAnswer(invocation -> {
			CategoryEntity entity = invocation.getArgument(0);
			entity.setId(UUID.randomUUID());
			entity.setCreatedAt(LocalDateTime.now());
			return entity;
		});

		Category result = categoryService.create(request);

		assertTrue(result.getActive());
	}

	@Test
	@DisplayName("[FE] Create duplicate name should throw DuplicateResourceException")
	void create_DuplicateName_ShouldThrowException() {
		when(repository.existsByNameIgnoreCase("Roupas")).thenReturn(true);

		assertThrows(DuplicateResourceException.class, () -> {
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
		CategoryEntity cat1 = new CategoryEntity("Cat1", true);
		cat1.setId(UUID.randomUUID());
		CategoryEntity cat2 = new CategoryEntity("Cat2", false);
		cat2.setId(UUID.randomUUID());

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

		assertThrows(NotFoundException.class, () -> {
			categoryService.findById(randomId);
		});
	}

@Test
    @DisplayName("[CF] Delete non-protected category should succeed")
    void delete_NonProtectedCategory_ShouldSucceed() {
        CategoryEntity category = new CategoryEntity("Teste", true);
        category.setId(UUID.randomUUID());
        when(repository.findById(category.getId())).thenReturn(Optional.of(category));
        when(productRepository.findByCategoryId(category.getId())).thenReturn(List.of());

        assertDoesNotThrow(() -> categoryService.delete(category.getId()));
        verify(repository).delete(category);
    }

    @Test
    @DisplayName("[FE] Delete category with products should move products to Others and succeed")
    void delete_CategoryWithProducts_ShouldMoveToOthersAndSucceed() {
        CategoryEntity category = new CategoryEntity("Roupas", true);
        category.setId(UUID.randomUUID());
        
        CategoryEntity othersCategory = new CategoryEntity("Outros", true);
        othersCategory.setId(UUID.randomUUID());
        
        com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity product = 
            new com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity();
        product.setId(UUID.randomUUID());
        product.setTitle("Produto Teste");
        product.setCategory(category);

        when(repository.findById(category.getId())).thenReturn(Optional.of(category));
        when(productRepository.findByCategoryId(category.getId())).thenReturn(List.of(product));
        when(repository.findByNameIgnoreCase("Outros")).thenReturn(Optional.of(othersCategory));
        when(productRepository.saveAll(any())).thenReturn(List.of(product));

        assertDoesNotThrow(() -> categoryService.delete(category.getId()));
        verify(productRepository).saveAll(any());
        verify(repository).delete(category);
    }

	@Test
	@DisplayName("[FE] Delete 'Outros' category should throw BusinessException")
	void delete_OthersCategory_ShouldThrowException() {
		CategoryEntity others = new CategoryEntity("Outros", true);
		others.setId(UUID.randomUUID());
		when(repository.findById(others.getId())).thenReturn(Optional.of(others));

		assertThrows(BusinessException.class, () -> {
			categoryService.delete(others.getId());
		});
	}

	@Test
	@DisplayName("[FE] Delete non-existing category should throw NotFoundException")
	void delete_NonExistingCategory_ShouldThrowException() {
		UUID randomId = UUID.randomUUID();
		when(repository.findById(randomId)).thenReturn(Optional.empty());

		assertThrows(NotFoundException.class, () -> {
			categoryService.delete(randomId);
		});
	}

	@Test
	@DisplayName("[CF] Update category should succeed")
	void update_ValidRequest_ShouldSucceed() {
		CategoryEntity category = new CategoryEntity("Old Name", true);
		category.setId(UUID.randomUUID());
		when(repository.findById(category.getId())).thenReturn(Optional.of(category));
		when(repository.existsByNameIgnoreCase("New Name")).thenReturn(false);
		when(repository.save(any(CategoryEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));

		CreateCategoryRequest request = new CreateCategoryRequest("New Name", false);
		Category result = categoryService.update(category.getId(), request);

		assertEquals("New Name", result.getTitle());
		assertFalse(result.getActive());
	}

	@Test
	@DisplayName("[FE] Update to duplicate name should throw DuplicateResourceException")
	void update_DuplicateName_ShouldThrowException() {
		CategoryEntity category = new CategoryEntity("Cat1", true);
		category.setId(UUID.randomUUID());
		CategoryEntity otherCategory = new CategoryEntity("Cat2", true);
		otherCategory.setId(UUID.randomUUID());

		when(repository.findById(category.getId())).thenReturn(Optional.of(category));
		when(repository.existsByNameIgnoreCase("Cat2")).thenReturn(true);

		CreateCategoryRequest request = new CreateCategoryRequest("Cat2", true);

		assertThrows(DuplicateResourceException.class, () -> {
			categoryService.update(category.getId(), request);
		});
	}

	@Test
	@DisplayName("[BC] List with pagination should return paged results")
	void list_Pageable_ShouldReturnPagedResults() {
		PageRequest pageable = PageRequest.of(0, 10);
		Page<CategoryEntity> page = new PageImpl<>(List.of(existingCategory));
		when(repository.findAll(pageable)).thenReturn(page);

		Page<Category> result = categoryService.list(pageable);

		assertEquals(1, result.getTotalElements());
	}
}
