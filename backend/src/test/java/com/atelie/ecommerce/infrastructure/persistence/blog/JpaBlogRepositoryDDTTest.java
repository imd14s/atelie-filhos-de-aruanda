package com.atelie.ecommerce.infrastructure.persistence.blog;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.lang.reflect.Field;
import java.time.LocalDateTime;
import java.util.*;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import com.atelie.ecommerce.domain.blog.model.BlogCategory;
import com.atelie.ecommerce.domain.blog.model.BlogComment;
import com.atelie.ecommerce.domain.blog.model.BlogPost;
import com.atelie.ecommerce.domain.blog.model.BlogPostProduct;
import com.atelie.ecommerce.infrastructure.persistence.blog.mapper.BlogPersistenceMapper;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class JpaBlogRepositoryDDTTest {

	@Mock
	private SpringBlogPostRepository postRepository;

	@Mock
	private SpringBlogCategoryRepository categoryRepository;

	@Mock
	private SpringBlogPostProductRepository postProductRepository;

	@Mock
	private SpringBlogCommentRepository commentRepository;

	@Mock
	private EntityManager entityManager;

	@Mock
	private BlogPersistenceMapper blogMapper;

	private JpaBlogRepository repository;

	private UUID postId;
	private UUID categoryId;
	private UUID commentId;
	private UUID userId;
	private Pageable pageable;

	@BeforeEach
	void setUp() {
		repository = new JpaBlogRepository(postRepository, categoryRepository,
			postProductRepository, commentRepository, blogMapper);

		postId = UUID.randomUUID();
		categoryId = UUID.randomUUID();
		commentId = UUID.randomUUID();
		userId = UUID.randomUUID();
		pageable = PageRequest.of(0, 10);

		try {
			Field field = JpaBlogRepository.class.getDeclaredField("entityManager");
			field.setAccessible(true);
			field.set(repository, entityManager);
		} catch (Exception e) {
			// Ignorar - entityManager será mock
		}

		lenient().when(blogMapper.toDomain(any(BlogPostEntity.class))).thenAnswer(inv -> {
			BlogPostEntity entity = inv.getArgument(0);
			if (entity == null)
				return null;
			return BlogPost.builder().id(entity.getId()).title(entity.getTitle()).slug(entity.getSlug())
				.content(entity.getContent()).coverImageUrl(entity.getCoverImageUrl())
				.videoUrl(entity.getVideoUrl()).categoryId(entity.getCategoryId())
				.productId(entity.getProductId()).active(entity.getActive())
				.createdAt(entity.getCreatedAt()).updatedAt(entity.getUpdatedAt()).build();
		});
		lenient().when(blogMapper.toEntity(any(BlogPost.class))).thenAnswer(inv -> {
			BlogPost domain = inv.getArgument(0);
			if (domain == null)
				return null;
			BlogPostEntity entity = new BlogPostEntity();
			entity.setId(domain.getId());
			entity.setTitle(domain.getTitle());
			entity.setSlug(domain.getSlug());
			entity.setContent(domain.getContent());
			entity.setCoverImageUrl(domain.getCoverImageUrl());
			entity.setVideoUrl(domain.getVideoUrl());
			entity.setCategoryId(domain.getCategoryId());
			entity.setProductId(domain.getProductId());
			entity.setActive(domain.getActive());
			return entity;
		});
		lenient().when(blogMapper.toDomain(any(BlogCategoryEntity.class))).thenAnswer(inv -> {
			BlogCategoryEntity entity = inv.getArgument(0);
			if (entity == null)
				return null;
			return BlogCategory.builder().id(entity.getId()).title(entity.getTitle())
				.parentId(entity.getParentId()).active(entity.getActive())
				.createdAt(entity.getCreatedAt()).updatedAt(entity.getUpdatedAt()).build();
		});
		lenient().when(blogMapper.toEntity(any(BlogCategory.class))).thenAnswer(inv -> {
			BlogCategory domain = inv.getArgument(0);
			if (domain == null)
				return null;
			BlogCategoryEntity entity = new BlogCategoryEntity();
			entity.setId(domain.getId());
			entity.setTitle(domain.getTitle());
			entity.setParentId(domain.getParentId());
			entity.setActive(domain.getActive());
			return entity;
		});
		lenient().when(blogMapper.toDomain(any(BlogCommentEntity.class))).thenAnswer(inv -> {
			BlogCommentEntity entity = inv.getArgument(0);
			if (entity == null)
				return null;
			return BlogComment.builder().id(entity.getId()).postId(entity.getPostId())
				.userId(entity.getUserId()).content(entity.getContent()).status(entity.getStatus())
				.reply(entity.getReply()).repliedAt(entity.getRepliedAt())
				.createdAt(entity.getCreatedAt()).build();
		});
		lenient().when(blogMapper.toEntity(any(BlogComment.class))).thenAnswer(inv -> {
			BlogComment domain = inv.getArgument(0);
			if (domain == null)
				return null;
			BlogCommentEntity entity = new BlogCommentEntity();
			entity.setId(domain.getId());
			entity.setPostId(domain.getPostId());
			entity.setUserId(domain.getUserId());
			entity.setContent(domain.getContent());
			entity.setStatus(domain.getStatus());
			entity.setReply(domain.getReply());
			entity.setRepliedAt(domain.getRepliedAt());
			return entity;
		});
		lenient().when(blogMapper.toDomain(any(BlogPostProductEntity.class))).thenAnswer(inv -> {
			BlogPostProductEntity entity = inv.getArgument(0);
			if (entity == null)
				return null;
			return BlogPostProduct.builder().postId(entity.getPostId())
				.productId(entity.getProductId()).position(entity.getPosition()).build();
		});
		lenient().when(blogMapper.toEntity(any(BlogPostProduct.class))).thenAnswer(inv -> {
			BlogPostProduct domain = inv.getArgument(0);
			if (domain == null)
				return null;
			BlogPostProductEntity entity = new BlogPostProductEntity();
			entity.setId(UUID.randomUUID());
			entity.setPostId(domain.getPostId());
			entity.setProductId(domain.getProductId());
			entity.setPosition(domain.getPosition());
			return entity;
		});
		lenient().when(blogMapper.toDomainProductList(any())).thenAnswer(inv -> {
			List<BlogPostProductEntity> entities = inv.getArgument(0);
			if (entities == null)
				return Collections.emptyList();
			return entities.stream().map(e -> BlogPostProduct.builder().postId(e.getPostId())
				.productId(e.getProductId()).position(e.getPosition()).build()).toList();
		});
		lenient().when(blogMapper.toDomainCategoryList(any())).thenAnswer(inv -> {
			List<BlogCategoryEntity> entities = inv.getArgument(0);
			if (entities == null)
				return Collections.emptyList();
			return entities.stream().map(e -> BlogCategory.builder().id(e.getId()).title(e.getTitle())
				.active(e.getActive()).build()).toList();
		});
		lenient().when(blogMapper.toDomainPostList(any())).thenAnswer(inv -> {
			List<BlogPostEntity> entities = inv.getArgument(0);
			if (entities == null)
				return Collections.emptyList();
			return entities.stream().map(e -> BlogPost.builder().id(e.getId()).title(e.getTitle())
				.active(e.getActive()).build()).toList();
		});
	}

	private BlogPostEntity createPostEntity(String title, boolean active) {
		BlogPostEntity entity = new BlogPostEntity();
		entity.setId(postId);
		entity.setTitle(title);
		entity.setContent("Conteúdo do post " + title);
		entity.setCoverImageUrl("https://example.com/" + title.toLowerCase().replace(" ", "-") + ".jpg");
		entity.setCategoryId(categoryId);
		entity.setActive(active);
		entity.setCreatedAt(LocalDateTime.now());
		entity.setUpdatedAt(LocalDateTime.now());
		return entity;
	}

	private BlogCategoryEntity createCategoryEntity(String name, boolean active) {
		BlogCategoryEntity entity = new BlogCategoryEntity();
		entity.setId(categoryId);
		entity.setTitle(name);
		entity.setParentId(null);
		entity.setActive(active);
		entity.setCreatedAt(LocalDateTime.now());
		entity.setUpdatedAt(LocalDateTime.now());
		return entity;
	}

	private BlogCommentEntity createCommentEntity(String content, String status) {
		BlogCommentEntity entity = new BlogCommentEntity();
		entity.setId(commentId);
		entity.setPostId(postId);
		entity.setUserId(userId);
		entity.setContent(content);
		entity.setStatus(status);
		entity.setCreatedAt(LocalDateTime.now());
		return entity;
	}

	@Nested
	@DisplayName("BlogPost - Posts do Blog")
	class BlogPostTests {

		@Nested
		@DisplayName("SavePost - Salvar Post")
		class SavePost {

			@Test
			@DisplayName("[CF] T01: Criar novo post")
			void savePost_NewPost() {
				BlogPost post = BlogPost.builder().title("Novo Post").content("Conteúdo do novo post")
					.categoryId(categoryId).active(true).build();

				BlogPostEntity savedEntity = createPostEntity("Novo Post", true);
				when(entityManager.find(BlogPostEntity.class, post.getId())).thenReturn(null);
				doNothing().when(entityManager).persist(any(BlogPostEntity.class));
				when(blogMapper.toDomain(any(BlogPostEntity.class))).thenReturn(
					BlogPost.builder().id(postId).title("Novo Post").content("Conteúdo do novo post")
						.categoryId(categoryId).active(true).build());

				BlogPost result = repository.savePost(post);

				assertNotNull(result);
				assertEquals("Novo Post", result.getTitle());
				assertTrue(result.getActive());
			}

			@Test
			@DisplayName("[CF] T02: Atualizar post existente")
			void savePost_UpdateExisting() {
				BlogPost post = BlogPost.builder().id(postId).title("Post Atualizado").content("Novo conteúdo")
					.categoryId(categoryId).active(true).build();

				BlogPostEntity existingEntity = createPostEntity("Post Antigo", true);
				when(entityManager.find(BlogPostEntity.class, postId)).thenReturn(existingEntity);
				when(entityManager.merge(any(BlogPostEntity.class))).thenReturn(existingEntity);
				when(blogMapper.toDomain(any(BlogPostEntity.class))).thenReturn(
					BlogPost.builder().id(postId).title("Post Atualizado").content("Novo conteúdo")
						.categoryId(categoryId).active(true).build());

				BlogPost result = repository.savePost(post);

				assertNotNull(result);
				assertEquals("Post Atualizado", result.getTitle());
			}
		}

		@Nested
		@DisplayName("FindPostById - Buscar Post por ID")
		class FindPostById {

			@ParameterizedTest
			@MethodSource("provideFindPostByIdScenarios")
			@DisplayName("{0}")
			void findPostById_Scenarios(FindPostByIdScenario scenario) {
				if (scenario.exists()) {
					when(postRepository.findById(postId)).thenReturn(Optional.of(createPostEntity("Post Teste", true)));
				} else {
					when(postRepository.findById(postId)).thenReturn(Optional.empty());
				}

				Optional<BlogPost> result = repository.findPostById(postId);

				if (scenario.exists()) {
					assertTrue(result.isPresent());
					assertEquals(postId, result.get().getId());
					assertEquals("Post Teste", result.get().getTitle());
				} else {
					assertTrue(result.isEmpty());
				}
			}

			static java.util.stream.Stream<FindPostByIdScenario> provideFindPostByIdScenarios() {
				return java.util.stream.Stream.of(new FindPostByIdScenario("[CF] T03: Post existe", true),
					new FindPostByIdScenario("[BC] T04: Post não existe", false));
			}

			record FindPostByIdScenario(String description, boolean exists) {
			}
		}

		@Nested
		@DisplayName("FindAllPosts - Listar todos os posts")
		class FindAllPosts {

			@ParameterizedTest
			@MethodSource("provideFindAllPostsScenarios")
			@DisplayName("{0}")
			void findAllPosts_Scenarios(FindAllPostsScenario scenario) {
				if (scenario.hasPosts()) {
					List<BlogPostEntity> entities = List.of(createPostEntity("Post 1", true),
						createPostEntity("Post 2", false));
					when(postRepository.findByActive(true, pageable)).thenReturn(
						new PageImpl<>(entities.stream().filter(BlogPostEntity::getActive).toList(), pageable, 1));
					when(postRepository.findAll(pageable)).thenReturn(new PageImpl<>(entities, pageable, 2));
				} else {
					when(postRepository.findByActive(true, pageable))
						.thenReturn(new PageImpl<>(Collections.emptyList(), pageable, 0));
					when(postRepository.findAll(pageable))
						.thenReturn(new PageImpl<>(Collections.emptyList(), pageable, 0));
				}

				Page<BlogPost> result = repository.findAllPosts(scenario.activeOnly(), pageable);

				if (scenario.hasPosts()) {
					assertFalse(result.isEmpty());
					if (scenario.activeOnly()) {
						assertEquals(1, result.getTotalElements());
					} else {
						assertEquals(2, result.getTotalElements());
					}
				} else {
					assertTrue(result.isEmpty());
				}
			}

			static java.util.stream.Stream<FindAllPostsScenario> provideFindAllPostsScenarios() {
				return java.util.stream.Stream.of(
					new FindAllPostsScenario("[CF] T05: Lista com posts ativos", true, true),
					new FindAllPostsScenario("[CF] T06: Lista com posts todos", false, true),
					new FindAllPostsScenario("[BC] T07: Lista vazia", true, false));
			}

			record FindAllPostsScenario(String description, boolean activeOnly, boolean hasPosts) {
			}
		}

		@Nested
		@DisplayName("FindPostsByCategory - Buscar posts por categoria")
		class FindPostsByCategory {

			@Test
			@DisplayName("[CF] T08: Buscar posts ativos por categoria")
			void findPostsByCategory_ActiveOnly() {
				List<BlogPostEntity> entities = List.of(createPostEntity("Post na Categoria", true));
				when(postRepository.findByCategoryIdAndActive(categoryId, true, pageable))
					.thenReturn(new PageImpl<>(entities, pageable, 1));

				Page<BlogPost> result = repository.findPostsByCategory(categoryId, true, pageable);

				assertFalse(result.isEmpty());
				assertEquals(1, result.getTotalElements());
			}

			@Test
			@DisplayName("[CF] T09: Buscar todos posts por categoria")
			void findPostsByCategory_All() {
				List<BlogPostEntity> entities = List.of(createPostEntity("Post Ativo", true),
					createPostEntity("Post Inativo", false));
				when(postRepository.findByCategoryId(categoryId, pageable))
					.thenReturn(new PageImpl<>(entities, pageable, 2));

				Page<BlogPost> result = repository.findPostsByCategory(categoryId, false, pageable);

				assertFalse(result.isEmpty());
				assertEquals(2, result.getTotalElements());
			}

			@Test
			@DisplayName("[BC] T10: Categoria sem posts retorna vazio")
			void findPostsByCategory_Empty() {
				when(postRepository.findByCategoryIdAndActive(categoryId, true, pageable))
					.thenReturn(new PageImpl<>(Collections.emptyList(), pageable, 0));

				Page<BlogPost> result = repository.findPostsByCategory(categoryId, true, pageable);

				assertTrue(result.isEmpty());
			}
		}

		@Nested
		@DisplayName("DeletePost - Deletar Post")
		class DeletePost {

			@Test
			@DisplayName("[CF] T11: Deletar post por ID")
			void deletePost_Success() {
				doNothing().when(postRepository).deleteById(postId);

				repository.deletePost(postId);

				verify(postRepository).deleteById(postId);
			}
		}
	}

	@Nested
	@DisplayName("BlogCategory - Categorias do Blog")
	class BlogCategoryTests {

		@Nested
		@DisplayName("SaveCategory - Salvar Categoria")
		class SaveCategory {

			@Test
			@DisplayName("[CF] T12: Criar nova categoria")
			void saveCategory_NewCategory() {
				BlogCategory category = BlogCategory.builder().title("Nova Categoria").active(true).build();

				BlogCategoryEntity entity = createCategoryEntity("Nova Categoria", true);
				when(entityManager.find(BlogCategoryEntity.class, category.getId())).thenReturn(null);
				doNothing().when(entityManager).persist(any(BlogCategoryEntity.class));
				when(blogMapper.toDomain(any(BlogCategoryEntity.class))).thenReturn(
					BlogCategory.builder().id(categoryId).title("Nova Categoria").active(true).build());

				BlogCategory result = repository.saveCategory(category);

				assertNotNull(result);
				assertEquals("Nova Categoria", result.getTitle());
			}
		}

		@Nested
		@DisplayName("FindCategoryById - Buscar Categoria por ID")
		class FindCategoryById {

			@ParameterizedTest
			@MethodSource("provideFindCategoryByIdScenarios")
			@DisplayName("{0}")
			void findCategoryById_Scenarios(FindCategoryByIdScenario scenario) {
				if (scenario.exists()) {
					when(categoryRepository.findById(categoryId))
						.thenReturn(Optional.of(createCategoryEntity("Categoria Teste", true)));
				} else {
					when(categoryRepository.findById(categoryId)).thenReturn(Optional.empty());
				}

				Optional<BlogCategory> result = repository.findCategoryById(categoryId);

				if (scenario.exists()) {
					assertTrue(result.isPresent());
					assertEquals(categoryId, result.get().getId());
				} else {
					assertTrue(result.isEmpty());
				}
			}

			static java.util.stream.Stream<FindCategoryByIdScenario> provideFindCategoryByIdScenarios() {
				return java.util.stream.Stream.of(new FindCategoryByIdScenario("[CF] T13: Categoria existe", true),
					new FindCategoryByIdScenario("[BC] T14: Categoria não existe", false));
			}

			record FindCategoryByIdScenario(String description, boolean exists) {
			}
		}

		@Nested
		@DisplayName("DeleteCategory - Deletar Categoria")
		class DeleteCategory {

			@Test
			@DisplayName("[CF] T15: Deletar categoria por ID")
			void deleteCategory_Success() {
				doNothing().when(categoryRepository).deleteById(categoryId);

				repository.deleteCategory(categoryId);

				verify(categoryRepository).deleteById(categoryId);
			}
		}
	}

	@Nested
	@DisplayName("BlogComment - Comentários do Blog")
	class BlogCommentTests {

		@Nested
		@DisplayName("SaveComment - Salvar Comentário")
		class SaveComment {

			@Test
			@DisplayName("[CF] T16: Criar novo comentário")
			void saveComment_NewComment() {
				BlogComment comment = BlogComment.builder().postId(postId).userId(userId).content("Ótimo post!")
					.status("PENDING").build();

				BlogCommentEntity entity = createCommentEntity("Ótimo post!", "PENDING");
				when(commentRepository.save(any(BlogCommentEntity.class))).thenReturn(entity);
				when(blogMapper.toEntity(any(BlogComment.class))).thenReturn(entity);
				when(blogMapper.toDomain(any(BlogCommentEntity.class))).thenReturn(
					BlogComment.builder().id(commentId).postId(postId).userId(userId)
						.content("Ótimo post!").status("PENDING").createdAt(entity.getCreatedAt()).build());

				BlogComment result = repository.saveComment(comment);

				assertNotNull(result);
				assertEquals("Ótimo post!", result.getContent());
				assertEquals("PENDING", result.getStatus());
			}
		}

		@Nested
		@DisplayName("FindCommentById - Buscar Comentário por ID")
		class FindCommentById {

			@ParameterizedTest
			@MethodSource("provideFindCommentByIdScenarios")
			@DisplayName("{0}")
			void findCommentById_Scenarios(FindCommentByIdScenario scenario) {
				if (scenario.exists()) {
					when(commentRepository.findById(commentId))
						.thenReturn(Optional.of(createCommentEntity("Comentário Teste", "APPROVED")));
				} else {
					when(commentRepository.findById(commentId)).thenReturn(Optional.empty());
				}

				Optional<BlogComment> result = repository.findCommentById(commentId);

				if (scenario.exists()) {
					assertTrue(result.isPresent());
					assertEquals(commentId, result.get().getId());
				} else {
					assertTrue(result.isEmpty());
				}
			}

			static java.util.stream.Stream<FindCommentByIdScenario> provideFindCommentByIdScenarios() {
				return java.util.stream.Stream.of(new FindCommentByIdScenario("[CF] T17: Comentário existe", true),
					new FindCommentByIdScenario("[BC] T18: Comentário não existe", false));
			}

			record FindCommentByIdScenario(String description, boolean exists) {
			}
		}

		@Nested
		@DisplayName("FindCommentsByPost - Buscar comentários por post")
		class FindCommentsByPost {

			@ParameterizedTest
			@MethodSource("provideFindCommentsByPostScenarios")
			@DisplayName("{0}")
			void findCommentsByPost_Scenarios(FindCommentsByPostScenario scenario) {
				if (scenario.hasComments()) {
					List<BlogCommentEntity> entities = List.of(createCommentEntity("Comentário 1", "APPROVED"),
						createCommentEntity("Comentário 2", "PENDING"));
					if (scenario.filterByStatus()) {
						when(commentRepository.findByPostIdAndStatusOrderByCreatedAtDesc(postId, "APPROVED", pageable))
							.thenReturn(new PageImpl<>(
								entities.stream().filter(e -> e.getStatus().equals("APPROVED")).toList(),
								pageable, 1));
					} else {
						when(commentRepository.findByPostId(postId, pageable))
							.thenReturn(new PageImpl<>(entities, pageable, 2));
					}
				} else {
					when(commentRepository.findByPostIdAndStatusOrderByCreatedAtDesc(postId, "APPROVED", pageable))
						.thenReturn(new PageImpl<>(Collections.emptyList(), pageable, 0));
				}

				Page<BlogComment> result = repository.findCommentsByPost(postId,
					scenario.filterByStatus() ? "APPROVED" : null, pageable);

				if (scenario.hasComments()) {
					assertFalse(result.isEmpty());
				} else {
					assertTrue(result.isEmpty());
				}
			}

			static java.util.stream.Stream<FindCommentsByPostScenario> provideFindCommentsByPostScenarios() {
				return java.util.stream.Stream.of(
					new FindCommentsByPostScenario("[CF] T19: Comentários com filtro de status", true, true),
					new FindCommentsByPostScenario("[CF] T20: Todos comentários", false, true),
					new FindCommentsByPostScenario("[BC] T21: Post sem comentários", true, false));
			}

			record FindCommentsByPostScenario(String description, boolean filterByStatus, boolean hasComments) {
			}
		}

		@Nested
		@DisplayName("DeleteComment - Deletar Comentário")
		class DeleteComment {

			@Test
			@DisplayName("[CF] T22: Deletar comentário por ID")
			void deleteComment_Success() {
				doNothing().when(commentRepository).deleteById(commentId);

				repository.deleteComment(commentId);

				verify(commentRepository).deleteById(commentId);
			}
		}
	}

	@Nested
	@DisplayName("BlogPostProduct - Produtos relacionados a posts")
	class BlogPostProductTests {

		@Nested
		@DisplayName("SavePostProducts - Salvar produtos do post")
		class SavePostProducts {

			@Test
			@DisplayName("[CF] T23: Salvar produtos relacionados ao post")
			void savePostProducts_Success() {
				UUID productId = UUID.randomUUID();
				List<BlogPostProduct> products = List
					.of(BlogPostProduct.builder().postId(postId).productId(productId).position(1).build());

				doNothing().when(postProductRepository).deleteByPostId(postId);
				doNothing().when(entityManager).flush();
				when(postProductRepository.saveAll(any())).thenReturn(Collections.emptyList());

				repository.savePostProducts(postId, products);

				verify(postProductRepository).deleteByPostId(postId);
				verify(postProductRepository).saveAll(any());
			}
		}

		@Nested
		@DisplayName("FindProductsByPost - Buscar produtos por post")
		class FindProductsByPost {

			@Test
			@DisplayName("[CF] T24: Buscar produtos de um post")
			void findProductsByPost_WithProducts() {
				UUID productId = UUID.randomUUID();
				BlogPostProductEntity entity = new BlogPostProductEntity();
				entity.setId(UUID.randomUUID());
				entity.setPostId(postId);
				entity.setProductId(productId);
				entity.setPosition(1);

				when(postProductRepository.findByPostIdOrderByPositionAsc(postId)).thenReturn(List.of(entity));

				List<BlogPostProduct> result = repository.findProductsByPost(postId);

				assertFalse(result.isEmpty());
				assertEquals(1, result.size());
				assertEquals(productId, result.get(0).getProductId());
			}

			@Test
			@DisplayName("[BC] T25: Post sem produtos retorna lista vazia")
			void findProductsByPost_Empty() {
				when(postProductRepository.findByPostIdOrderByPositionAsc(postId)).thenReturn(Collections.emptyList());

				List<BlogPostProduct> result = repository.findProductsByPost(postId);

				assertTrue(result.isEmpty());
			}
		}

		@Nested
		@DisplayName("RemoveProductsFromPost - Remover produtos do post")
		class RemoveProductsFromPost {

			@Test
			@DisplayName("[CF] T26: Remover todos produtos de um post")
			void removeProductsFromPost_Success() {
				doNothing().when(postProductRepository).deleteByPostId(postId);

				repository.removeProductsFromPost(postId);

				verify(postProductRepository).deleteByPostId(postId);
			}
		}
	}
}
