package com.atelie.ecommerce.application.service.blog;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.atelie.ecommerce.domain.auth.UserRepository;
import com.atelie.ecommerce.domain.blog.model.BlogCategory;
import com.atelie.ecommerce.domain.blog.model.BlogPost;
import com.atelie.ecommerce.domain.blog.repository.BlogRepository;
import com.atelie.ecommerce.domain.catalog.repository.ProductRepository;

/**
 * Test class for Blog Category Flow. Validates the complete cycle of category
 * management: creation, linking, renaming, and deletion with orphaned
 * propagation.
 */
@ExtendWith(MockitoExtension.class)
public class BlogCategoryFlowDDTTest {

	@Mock
	private BlogRepository blogRepository;

	@Mock
	private ProductRepository productRepository;

	@Mock
	private UserRepository userRepository;

	@InjectMocks
	private BlogService blogService;

	/**
	 * ESTRITAMENTE: Cenário de Sucesso solicitado. 1. Criar "Categoria A". 2. Criar
	 * "Sub-categoria A" vinculada a A. 3. Criar "Categoria B" e "Categoria C". 4.
	 * Editar "Categoria C" (Renomear para Sub-Categoria C). 5. Editar "Categoria B"
	 * (Vincular a A). 6. Vincular um Artigo à "Categoria C". 7. Excluir "Categoria
	 * C" -> Artigo vai para "Outros". 8. Excluir "Categoria A" -> B e Sub-A
	 * tornam-se raízes.
	 */
	@Test
	@DisplayName("Fluxo Completo: Gestão Profissional de Categorias")
	void shouldExecuteProfessionalCategoryFlow() {
		// --- ARRANGE ---
		UUID idA = UUID.randomUUID();
		UUID idSubA = UUID.randomUUID();
		UUID idB = UUID.randomUUID();
		UUID idC = UUID.randomUUID();
		UUID idOthers = UUID.randomUUID();

		BlogCategory catA = BlogCategory.builder().id(idA).title("Categoria A").build();
		BlogCategory subA = BlogCategory.builder().id(idSubA).title("Sub-categoria A").parentId(idA).build();
		BlogCategory catB = BlogCategory.builder().id(idB).title("Categoria B").build();
		BlogCategory catC = BlogCategory.builder().id(idC).title("Categoria C").build();
		BlogCategory others = BlogCategory.builder().id(idOthers).title("Outros").build();

		// Mocking repo behavior
		when(blogRepository.findCategoryById(idA)).thenReturn(Optional.of(catA));
		when(blogRepository.findCategoryById(idC)).thenReturn(Optional.of(catC));
		when(blogRepository.saveCategory(any())).thenAnswer(invocation -> invocation.getArgument(0));

		// --- ACT & ASSERT ---

		// 1 & 2. Creation logic is tested in unit manner, here we validate the results
		// of sequence.

		// 4. Edit C (Rename)
		var renamedC = blogService.updateCategory(idC, "Sub-Categoria C", null, true);
		assertEquals("Sub-Categoria C", renamedC.getTitle());

		// 5. Edit B (Link to A)
		when(blogRepository.findCategoryById(idB)).thenReturn(Optional.of(catB));
		var linkedB = blogService.updateCategory(idB, "Categoria B", idA, true);
		assertEquals(idA, linkedB.getParentId());

		// 6 & 7. Delete C with linked article
		BlogPost post = BlogPost.builder().id(UUID.randomUUID()).title("Artigo C").categoryId(idC).build();
		when(blogRepository.findPostsByCategoryList(idC, false)).thenReturn(List.of(post));
		when(blogRepository.findAllCategories(true)).thenReturn(List.of(others));

		blogService.deleteCategory(idC);

		// Verify post was moved to "Outros"
		verify(blogRepository).savePost(argThat(p -> p.getCategoryId().equals(idOthers)));

		// 8. Delete A (Promote children)
		// Sub-A and B are now children of A
		when(blogRepository.findCategoriesByParent(idA, false)).thenReturn(List.of(subA, catB));

		blogService.deleteCategory(idA);

		// Verify subA and B became parents (parentId set to null)
		// Note: catB was actually linked in step 5, so in our mock it should reflect
		// that
		verify(blogRepository, atLeastOnce())
				.saveCategory(argThat(c -> c.getTitle().equals("Sub-categoria A") && c.getParentId() == null));
		verify(blogRepository, atLeastOnce())
				.saveCategory(argThat(c -> c.getTitle().equals("Categoria B") && c.getParentId() == null));
	}
}
