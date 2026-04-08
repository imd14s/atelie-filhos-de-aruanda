package com.atelie.ecommerce.application.service.blog;

import com.atelie.ecommerce.application.dto.blog.BlogPostRequest;
import com.atelie.ecommerce.domain.blog.model.BlogCategory;
import com.atelie.ecommerce.domain.blog.model.BlogPost;
import com.atelie.ecommerce.domain.blog.repository.BlogRepository;
import com.atelie.ecommerce.domain.auth.UserRepository;
import com.atelie.ecommerce.domain.catalog.repository.ProductRepository;
import com.atelie.ecommerce.infrastructure.service.media.MediaStorageService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * DDT Suite for Blog Post management.
 * Verifies creation, persistence, validation, update sequences, and media cleanup.
 */
@ExtendWith(MockitoExtension.class)
class BlogPostDDTTest {

    @Mock
    private BlogRepository blogRepository;

    @Mock
    private ProductRepository productRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private MediaStorageService mediaStorageService;

    @InjectMocks
    private BlogService blogService;

    record PostScenario(
        String description,
        BlogPostRequest request,
        Optional<BlogCategory> mockCategory,
        Class<? extends Exception> expectedException,
        String expectedMessage
    ) {}

    @ParameterizedTest(name = "{0}")
    @MethodSource("postScenarios")
    @DisplayName("DDT: Validação e Criação de Artigos")
    void postValidationDDT(PostScenario scenario) {
        // Arrange
        if (scenario.request.getCategoryId() != null) {
            lenient().when(blogRepository.findCategoryById(scenario.request.getCategoryId()))
                .thenReturn(scenario.mockCategory);
        }

        if (scenario.expectedException == null) {
            when(blogRepository.savePost(any())).thenAnswer(i -> {
                BlogPost p = i.getArgument(0);
                if (p.getId() == null) p.setId(UUID.randomUUID());
                return p;
            });
            
            // Act
            var res = blogService.createPost(
                BlogPost.builder()
                    .title(scenario.request.getTitle())
                    .coverImageUrl(scenario.request.getCoverImageUrl())
                    .content(scenario.request.getContent())
                    .categoryId(scenario.request.getCategoryId())
                    .active(scenario.request.getActive())
                    .build(),
                java.util.Collections.emptyList()
            );
            
            // Assert
            assertNotNull(res);
            assertEquals(scenario.request.getTitle(), res.post().getTitle());
        } else {
            // Act & Assert
            assertThrows(scenario.expectedException, () -> 
                blogService.createPost(
                    BlogPost.builder()
                        .title(scenario.request.getTitle())
                        .categoryId(scenario.request.getCategoryId())
                        .build(),
                    java.util.Collections.emptyList()
                )
            );
        }
    }

    static Stream<PostScenario> postScenarios() {
        UUID catId = UUID.randomUUID();
        BlogCategory cat = BlogCategory.builder().id(catId).name("Tech").build();

        return Stream.of(
            new PostScenario(
                "Sucesso: Criar artigo completo",
                BlogPostRequest.builder()
                    .title("Java 21 is out")
                    .coverImageUrl("https://cdn.com/cover.jpg")
                    .content("<h1>Content</h1>")
                    .categoryId(catId)
                    .active(true)
                    .build(),
                Optional.of(cat),
                null, null
            ),
            new PostScenario(
                "Falha: Categoria não encontrada",
                BlogPostRequest.builder()
                    .title("Lost Category")
                    .coverImageUrl("img.jpg")
                    .categoryId(UUID.randomUUID())
                    .build(),
                Optional.empty(),
                com.atelie.ecommerce.domain.exception.NotFoundException.class, "Categoria não encontrada"
            )
        );
    }

    @Test
    @DisplayName("Fluxo: Atualização e Deleção com Limpeza de Mídia")
    void shouldExecuteProfessionalUpdateAndDeleteFlow() {
        // Arrange
        UUID postId = UUID.randomUUID();
        UUID catId = UUID.randomUUID();
        String coverUrl = "https://cloudinary.com/old-cover.jpg";
        
        BlogPost post = BlogPost.builder()
                .id(postId)
                .title("Original Title")
                .coverImageUrl(coverUrl)
                .categoryId(catId)
                .build();

        when(blogRepository.findPostById(postId)).thenReturn(Optional.of(post));
        lenient().when(blogRepository.findCategoryById(catId)).thenReturn(Optional.of(BlogCategory.builder().id(catId).build()));
        when(blogRepository.savePost(any())).thenAnswer(i -> i.getArgument(0));

        // 1. Modificar Título
        var updatedDetail = blogService.updatePost(postId, 
            BlogPost.builder().title("New Title").coverImageUrl(coverUrl).categoryId(catId).build(),
            java.util.Collections.emptyList()
        );
        assertEquals("New Title", updatedDetail.post().getTitle());

        // 2. Modificar Produtos
        UUID prodId = UUID.randomUUID();
        blogService.updatePost(postId, 
            BlogPost.builder().title("New Title").coverImageUrl(coverUrl).categoryId(catId).build(),
            List.of(com.atelie.ecommerce.domain.blog.model.BlogPostProduct.builder().productId(prodId).position(1).build())
        );
        verify(blogRepository, atLeastOnce()).savePostProducts(eq(postId), anyList());

        // 3. Excluir e Verificar Limpeza de Mídia
        blogService.deletePost(postId);
        
        verify(mediaStorageService).delete(coverUrl);
        verify(blogRepository).deletePost(postId);
    }
}
