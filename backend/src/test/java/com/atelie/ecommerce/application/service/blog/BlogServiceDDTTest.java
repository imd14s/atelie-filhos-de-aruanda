package com.atelie.ecommerce.application.service.blog;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.atelie.ecommerce.application.dto.blog.BlogCategoryRequest;
import com.atelie.ecommerce.domain.auth.UserRepository;
import com.atelie.ecommerce.domain.blog.model.BlogCategory;
import com.atelie.ecommerce.domain.blog.model.BlogPost;
import com.atelie.ecommerce.domain.blog.repository.BlogRepository;
import com.atelie.ecommerce.domain.catalog.repository.ProductRepository;
import com.atelie.ecommerce.domain.exception.BusinessException;

@ExtendWith(MockitoExtension.class)
class BlogServiceDDTTest {

	@Mock
	private BlogRepository blogRepository;

	@Mock
	private ProductRepository productRepository;

	@Mock
	private UserRepository userRepository;

	@InjectMocks
	private BlogService blogService;

	record CategoryScenario(String description, BlogCategoryRequest request, Optional<BlogCategory> mockParent,
			Class<? extends Exception> expectedException, String expectedMessage) {
	}

	@ParameterizedTest(name = "{0}")
	@MethodSource("categoryCreationScenarios")
	@DisplayName("DDT: Criação de Categorias")
	void createCategoryDDT(CategoryScenario scenario) {
		// Arrange
		if (scenario.request.getParentId() != null) {
			when(blogRepository.findCategoryById(scenario.request.getParentId())).thenReturn(scenario.mockParent);
		}

		if (scenario.expectedException == null) {
			when(blogRepository.saveCategory(any())).thenAnswer(i -> i.getArgument(0));

			// Act
			var res = blogService.createCategory(scenario.request.getTitle(), scenario.request.getParentId(),
					scenario.request.getActive());

			// Assert
			assertNotNull(res);
			assertEquals(scenario.request.getTitle(), res.getTitle());
			assertEquals(scenario.request.getParentId(), res.getParentId());
		} else {
			// Act & Assert
			var ex = assertThrows(scenario.expectedException,
					() -> blogService.createCategory(scenario.request.getTitle(), scenario.request.getParentId(),
							scenario.request.getActive()));
			if (scenario.expectedMessage != null) {
				assertTrue(ex.getMessage().contains(scenario.expectedMessage));
			}
		}
	}

	static Stream<CategoryScenario> categoryCreationScenarios() {
		UUID parentId = UUID.randomUUID();
		BlogCategory parent = BlogCategory.builder().id(parentId).title("Parent").build();
		BlogCategory parentIsChild = BlogCategory.builder().id(parentId).title("Child").parentId(UUID.randomUUID())
				.build();

		return Stream.of(
				new CategoryScenario("Sucesso: Categoria principal",
						BlogCategoryRequest.builder().title("Tech").active(true).build(), Optional.empty(), null, null),
				new CategoryScenario("Sucesso: Subcategoria nível 2",
						BlogCategoryRequest.builder().title("Java").parentId(parentId).active(true).build(),
						Optional.of(parent), null, null),
				new CategoryScenario("Falha: Pai não encontrado",
						BlogCategoryRequest.builder().title("Java").parentId(UUID.randomUUID()).build(),
						Optional.empty(), com.atelie.ecommerce.domain.exception.NotFoundException.class,
						"Categoria pai não encontrada"),
				new CategoryScenario("Falha: Hierarquia nível 3 (Pai já é filho)",
						BlogCategoryRequest.builder().title("Spring").parentId(parentId).build(),
						Optional.of(parentIsChild), BusinessException.class, "limitada a 2 níveis"));
	}

	record DeletionScenario(String description, UUID categoryId, List<BlogPost> linkedPosts,
			List<BlogCategory> childCategories, boolean othersCategoryExists, int expectedPostMoves,
			int expectedChildOrphaned) {
	}

	@ParameterizedTest(name = "{0}")
	@MethodSource("deletionScenarios")
	@DisplayName("DDT: Exclusão de Categorias")
	void deleteCategoryDDT(DeletionScenario scenario) {
		// Arrange
		BlogCategory category = BlogCategory.builder().id(scenario.categoryId).title("To Delete").build();
		when(blogRepository.findCategoryById(scenario.categoryId)).thenReturn(Optional.of(category));

		when(blogRepository.findPostsByCategoryList(scenario.categoryId, false)).thenReturn(scenario.linkedPosts);
		when(blogRepository.findCategoriesByParent(scenario.categoryId, false)).thenReturn(scenario.childCategories);

		UUID othersId = UUID.randomUUID();
		if (!scenario.linkedPosts.isEmpty()) {
			if (scenario.othersCategoryExists) {
				when(blogRepository.findAllCategories(true))
						.thenReturn(List.of(BlogCategory.builder().id(othersId).title("Outros").build()));
			} else {
				when(blogRepository.findAllCategories(true)).thenReturn(Collections.emptyList());
				when(blogRepository.saveCategory(any())).thenAnswer(i -> {
					BlogCategory c = i.getArgument(0);
					c.setId(othersId);
					return c;
				});
			}
		}

		// Act
		blogService.deleteCategory(scenario.categoryId);

		// Assert
		if (scenario.expectedPostMoves > 0) {
			verify(blogRepository, times(scenario.expectedPostMoves)).savePost(any());
		}
		if (scenario.expectedChildOrphaned > 0) {
			verify(blogRepository, times(scenario.expectedChildOrphaned)).saveCategory(any());
		}
		verify(blogRepository).deleteCategory(scenario.categoryId);
	}

	static Stream<DeletionScenario> deletionScenarios() {
		UUID catId = UUID.randomUUID();
		BlogPost post = BlogPost.builder().id(UUID.randomUUID()).title("Post 1").categoryId(catId).build();
		BlogCategory child = BlogCategory.builder().id(UUID.randomUUID()).title("Child").parentId(catId).build();

		return Stream.of(
				new DeletionScenario("Sucesso: Excluir categoria vazia", catId, Collections.emptyList(),
						Collections.emptyList(), true, 0, 0),
				new DeletionScenario("Sucesso: Excluir com posts (move para Outros existente)", catId, List.of(post),
						Collections.emptyList(), true, 1, 0),
				new DeletionScenario("Sucesso: Excluir com posts (cria Outros)", catId, List.of(post),
						Collections.emptyList(), false, 1, 0),
				new DeletionScenario("Sucesso: Excluir com subcategorias (filhos tornam-se pais)", catId,
						Collections.emptyList(), List.of(child), true, 0, 1));
	}

	@org.junit.jupiter.api.Test
	@DisplayName("[REGRESSÃO] createPost deduplica o slug quando já existe (anexa -2) — evita o 409")
	void createPost_DuplicateSlug_AppendsSuffix() {
		UUID categoryId = UUID.randomUUID();
		when(blogRepository.findCategoryById(categoryId)).thenReturn(Optional.of(BlogCategory.builder().build()));
		// "astral" já existe; "astral-2" está livre.
		when(blogRepository.findPostBySlug("astral")).thenReturn(Optional.of(BlogPost.builder().build()));
		when(blogRepository.findPostBySlug("astral-2")).thenReturn(Optional.empty());
		when(blogRepository.savePost(any())).thenAnswer(invocation -> invocation.getArgument(0));
		when(blogRepository.findProductsByPost(any())).thenReturn(Collections.emptyList());

		BlogPost input = BlogPost.builder().name("Astral").content("<p>Texto</p>").categoryId(categoryId).active(true)
				.build();
		blogService.createPost(input, null);

		org.mockito.ArgumentCaptor<BlogPost> captor = org.mockito.ArgumentCaptor.forClass(BlogPost.class);
		verify(blogRepository).savePost(captor.capture());
		assertEquals("astral-2", captor.getValue().getSlug(),
				"deve anexar -2 ao slug em colisão em vez de estourar a constraint única");
	}
}
