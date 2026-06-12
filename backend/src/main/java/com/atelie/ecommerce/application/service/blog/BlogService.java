package com.atelie.ecommerce.application.service.blog;

import java.text.Normalizer;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

import lombok.RequiredArgsConstructor;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.atelie.ecommerce.application.service.blog.dto.BlogCommentDetail;
import com.atelie.ecommerce.application.service.blog.dto.BlogPostDetail;
import com.atelie.ecommerce.application.service.config.DynamicConfigService;
import com.atelie.ecommerce.application.service.marketing.CommunicationService;
import com.atelie.ecommerce.application.service.notification.StaffNotificationService;
import com.atelie.ecommerce.domain.auth.UserRepository;
import com.atelie.ecommerce.domain.auth.model.User;
import com.atelie.ecommerce.domain.blog.model.BlogCategory;
import com.atelie.ecommerce.domain.blog.model.BlogComment;
import com.atelie.ecommerce.domain.blog.model.BlogPost;
import com.atelie.ecommerce.domain.blog.model.BlogPostProduct;
import com.atelie.ecommerce.domain.blog.repository.BlogRepository;
import com.atelie.ecommerce.domain.catalog.repository.ProductRepository;
import com.atelie.ecommerce.domain.catalog.repository.ProductVariantRepository;
import com.atelie.ecommerce.domain.exception.BusinessException;
import com.atelie.ecommerce.domain.exception.NotFoundException;
import com.atelie.ecommerce.domain.media.MediaGateway;
import com.atelie.ecommerce.domain.notification.model.StaffNotificationType;

@Service
@RequiredArgsConstructor
public class BlogService {

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(BlogService.class);

	private final BlogRepository blogRepository;
	private final ProductRepository productRepository;
	private final ProductVariantRepository variantRepository;
	private final UserRepository userRepository;
	private final MediaGateway mediaGateway;
	private final com.atelie.ecommerce.domain.media.MediaCleanupRegistrar mediaCleanupRegistrar;
	private final CommunicationService communicationService;
	private final DynamicConfigService configService;
	private final StaffNotificationService staffNotificationService;

	// --- Categorias ---
	@Transactional
	public BlogCategory createCategory(String title, UUID parentId, Boolean active) {
		if (parentId != null) {
			BlogCategory parent = blogRepository.findCategoryById(parentId)
					.orElseThrow(() -> new NotFoundException("Categoria pai não encontrada."));

			if (parent.getParentId() != null) {
				throw new BusinessException("A hierarquia de categorias do blog é limitada a 2 níveis.");
			}
		}

		BlogCategory category = BlogCategory.builder().title(title).slug(toSlug(title)).parentId(parentId)
				.active(active != null ? active : true).build();

		return blogRepository.saveCategory(category);
	}

	@Transactional
	public BlogCategory updateCategory(UUID categoryId, String title, UUID parentId, Boolean active) {
		BlogCategory category = blogRepository.findCategoryById(categoryId)
				.orElseThrow(() -> new NotFoundException("Categoria não encontrada."));

		if (parentId != null && !parentId.equals(category.getParentId())) {
			if (parentId.equals(categoryId)) {
				throw new BusinessException("Uma categoria não pode ser pai de si mesma.");
			}
			BlogCategory parent = blogRepository.findCategoryById(parentId)
					.orElseThrow(() -> new NotFoundException("Categoria pai não encontrada."));
			if (parent.getParentId() != null) {
				throw new BusinessException("A hierarquia de categorias do blog é limitada a 2 níveis.");
			}
			List<BlogCategory> children = blogRepository.findCategoriesByParent(categoryId, false);
			if (!children.isEmpty()) {
				throw new BusinessException(
						"Esta categoria já possui subcategorias, não pode se tornar filha de outra.");
			}
		}

		category.setTitle(title);
		category.setParentId(parentId);
		if (active != null) {
			category.setActive(active);
		}

		return blogRepository.saveCategory(category);
	}

	@Transactional(readOnly = true)
	public Page<BlogCategory> listCategories(boolean activeOnly, Pageable pageable) {
		return blogRepository.findAllCategories(activeOnly, pageable);
	}

	@Transactional(readOnly = true)
	public List<BlogCategory> listCategories(boolean activeOnly) {
		return blogRepository.findAllCategories(activeOnly);
	}

	@Transactional
	public void deleteCategory(UUID categoryId) {
		blogRepository.findCategoryById(categoryId)
				.orElseThrow(() -> new NotFoundException("Categoria não encontrada."));

		List<BlogPost> posts = blogRepository.findPostsByCategoryList(categoryId, false);
		if (!posts.isEmpty()) {
			BlogCategory others = getOrCreateOthersCategory();
			for (BlogPost post : posts) {
				post.setCategoryId(others.getId());
				blogRepository.savePost(post);
			}
		}

		List<BlogCategory> children = blogRepository.findCategoriesByParent(categoryId, false);
		for (BlogCategory child : children) {
			child.setParentId(null);
			blogRepository.saveCategory(child);
		}

		blogRepository.deleteCategory(categoryId);
	}

  private BlogCategory getOrCreateOthersCategory() {
    return blogRepository.findAllCategories(true).stream().filter(category -> "Outros".equalsIgnoreCase(category.getTitle()))
        .findFirst().orElseGet(() -> {
					BlogCategory others = BlogCategory.builder().title("Outros").active(true).build();
					return blogRepository.saveCategory(others);
				});
	}

	// --- Posts ---
	@Transactional
	public BlogPostDetail createPost(BlogPost postDetails, List<BlogPostProduct> linkedProducts) {
		blogRepository.findCategoryById(postDetails.getCategoryId())
			.orElseThrow(() -> new NotFoundException("Categoria não encontrada."));

		String slug = generateUniquePostSlug(postDetails.getName());

		BlogPost post = BlogPost.builder().name(postDetails.getName()).slug(slug).content(postDetails.getContent())
				.coverImageUrl(postDetails.getCoverImageUrl()).videoUrl(postDetails.getVideoUrl())
				.categoryId(postDetails.getCategoryId()).productId(postDetails.getProductId())
				.active(postDetails.getActive() != null ? postDetails.getActive() : true).build();

		BlogPost savedPost = blogRepository.savePost(post);

    if (linkedProducts != null && !linkedProducts.isEmpty()) {
      linkedProducts.forEach(blogPost -> blogPost.setPostId(savedPost.getId()));
      blogRepository.savePostProducts(savedPost.getId(), linkedProducts);
    }

		return getPostDetail(savedPost);
	}

	@Transactional
	public BlogPostDetail updatePost(UUID postId, BlogPost details, List<BlogPostProduct> linkedProducts) {
		BlogPost post = blogRepository.findPostById(postId)
				.orElseThrow(() -> new NotFoundException("Artigo não encontrado."));

		if (!post.getCategoryId().equals(details.getCategoryId())) {
			blogRepository.findCategoryById(details.getCategoryId())
				.orElseThrow(() -> new NotFoundException("Categoria não encontrada."));
		}

		post.setName(details.getName());
		post.setContent(details.getContent());
		post.setCoverImageUrl(details.getCoverImageUrl());
		post.setVideoUrl(details.getVideoUrl());
		post.setCategoryId(details.getCategoryId());
		post.setProductId(details.getProductId());
		if (details.getActive() != null) {
			post.setActive(details.getActive());
		}

		BlogPost savedPost = blogRepository.savePost(post);

    if (linkedProducts != null) {
      linkedProducts.forEach(blogPost -> blogPost.setPostId(savedPost.getId()));
      blogRepository.savePostProducts(savedPost.getId(), linkedProducts);
    }

		return getPostDetail(savedPost);
	}

	@Transactional(readOnly = true)
	public Page<BlogPostDetail> listPosts(String categoryParam, boolean activeOnly, Pageable pageable) {
		if (categoryParam != null && !categoryParam.trim().isEmpty()) {
			UUID categoryId = resolveCategoryId(categoryParam.trim());
			if (categoryId == null) {
				return Page.empty(pageable);
			}
			return blogRepository.findPostsByCategory(categoryId, activeOnly, pageable).map(this::getPostDetail);
		}
		return blogRepository.findAllPosts(activeOnly, pageable).map(this::getPostDetail);
	}

	private UUID resolveCategoryId(String param) {
		try {
			return UUID.fromString(param);
		} catch (IllegalArgumentException ignored) {
			return blogRepository.findCategoryBySlug(param).map(BlogCategory::getId).orElse(null);
		}
	}

	@Transactional(readOnly = true)
	public BlogPostDetail getPostById(UUID postId) {
		BlogPost post = blogRepository.findPostById(postId)
				.orElseThrow(() -> new NotFoundException("Artigo não encontrado."));
		return getPostDetail(post);
	}

	@Transactional(readOnly = true)
	public BlogPostDetail getPostBySlug(String slug) {
		BlogPost post = blogRepository.findPostBySlug(slug)
				.orElseThrow(() -> new NotFoundException("Artigo não encontrado."));
		return getPostDetail(post);
	}

	@Transactional
	public void deletePost(UUID postId) {
		BlogPost post = blogRepository.findPostById(postId)
				.orElseThrow(() -> new NotFoundException("Artigo não encontrado."));

		// Coleta mídias incrustadas no HTML do post + capa + qualquer mídia
		// dentro de comentários (incluindo replies). Tudo será removido do
		// storage após o delete em cascata do banco.
		java.util.Set<String> mediaUrls = new java.util.HashSet<>(
				com.atelie.ecommerce.domain.media.RichTextMediaCollector.collect(post.getContent()));
		if (post.getCoverImageUrl() != null && !post.getCoverImageUrl().isEmpty()) {
			mediaUrls.add(post.getCoverImageUrl());
		}
		blogRepository.findCommentsByPost(postId, null, org.springframework.data.domain.Pageable.unpaged())
				.forEach(comment -> mediaUrls.addAll(com.atelie.ecommerce.domain.media.RichTextMediaCollector
						.collectAll(java.util.List.of(
								comment.getContent() != null ? comment.getContent() : "",
								comment.getReply() != null ? comment.getReply() : ""))));

		blogRepository.deletePost(postId);

		// Cleanup de storage roda APÓS o commit — ver MediaCleanupRegistrar.
		mediaCleanupRegistrar.scheduleCleanup(mediaUrls);
	}

	// --- Comentários ---
	@Transactional
	public BlogCommentDetail addComment(UUID userId, UUID postId, String content) {
		BlogPost post = blogRepository.findPostById(postId)
				.orElseThrow(() -> new NotFoundException("Artigo não encontrado."));

		BlogComment comment = BlogComment.builder().postId(postId).userId(userId).content(content).status("PENDING")
				.build();

		BlogComment savedComment = blogRepository.saveComment(comment);

		try {
			User author = userRepository.findById(userId).orElse(null);
			var emailContext = com.atelie.ecommerce.domain.marketing.dto.EmailContext.forBlogComment(
					author != null ? author.getName() : "Anônimo", post.getName(), comment.getContent(), null, null);
			staffNotificationService.notifyStaff(StaffNotificationType.NEW_BLOG_COMMENT, emailContext);
		} catch (Exception exception) {
			log.error("Erro ao notificar staff sobre novo comentário: {}", exception.getMessage());
		}

		return mapToCommentDetail(savedComment);
	}

	@Transactional
	public BlogCommentDetail updateCommentStatus(UUID commentId, String status) {
		BlogComment comment = blogRepository.findCommentById(commentId)
				.orElseThrow(() -> new NotFoundException("Comentário não encontrado."));

		String previousStatus = comment.getStatus();
		comment.setStatus(status);

		BlogComment savedComment = blogRepository.saveComment(comment);

		if (!status.equals(previousStatus)) {
			notifyUserAboutModeration(savedComment, status);
		}

		return mapToCommentDetail(savedComment);
	}

	private void notifyUserAboutModeration(BlogComment comment, String newStatus) {
		try {
			var userOpt = userRepository.findById(comment.getUserId());
			if (userOpt.isEmpty()) {
				return;
			}

			User user = userOpt.get();
		var postOpt = blogRepository.findPostById(comment.getPostId());
			if (postOpt.isEmpty()) {
				return;
			}

			String postTitle = postOpt.get().getName();

			if ("APPROVED".equals(newStatus) || "REJECTED".equals(newStatus)) {
				var emailContext = com.atelie.ecommerce.domain.marketing.dto.EmailContext.forCommentModeration(
						user.getName(), postTitle, comment.getContent(), newStatus,
						newStatus.equals("APPROVED")
								? "Seu comentário foi aprovado!"
								: "Seu comentário não foi aprovado.");

				communicationService.sendAutomation(
						com.atelie.ecommerce.domain.marketing.model.AutomationType.BLOG_COMMENT_REPLY, user.getEmail(),
						emailContext);

				log.info("[BlogService] Notificação de moderação enviada para usuário {} sobre comentário {}",
						user.getEmail(), comment.getId());
			}

		} catch (Exception exception) {
			log.error("[BlogService] Erro ao enviar notificação de moderação: {}", exception.getMessage());
		}
	}

	public Page<BlogCommentDetail> listCommentsByPost(UUID postId, boolean approvedOnly, Pageable pageable) {
		String status = approvedOnly ? "APPROVED" : null;
		return blogRepository.findCommentsByPost(postId, status, pageable).map(this::mapToCommentDetail);
	}

	public Page<BlogCommentDetail> listAllComments(String status, Pageable pageable) {
		return blogRepository.findAllComments(status, pageable).map(this::mapToCommentDetail);
	}

	@Transactional
	public void deleteComment(UUID commentId) {
		BlogComment comment = blogRepository.findCommentById(commentId)
				.orElseThrow(() -> new NotFoundException("Comentário não encontrado."));

		java.util.Set<String> mediaUrls = com.atelie.ecommerce.domain.media.RichTextMediaCollector.collectAll(java.util.List.of(
				comment.getContent() != null ? comment.getContent() : "",
				comment.getReply() != null ? comment.getReply() : ""));

		blogRepository.deleteComment(commentId);

		mediaCleanupRegistrar.scheduleCleanup(mediaUrls);
	}

	@Transactional
	public BlogCommentDetail replyComment(UUID commentId, String reply) {
		BlogComment comment = blogRepository.findCommentById(commentId)
				.orElseThrow(() -> new NotFoundException("Comentário não encontrado."));

		BlogPost post = blogRepository.findPostById(comment.getPostId())
			.orElseThrow(() -> new NotFoundException("Artigo relacionado não encontrado."));

		comment.setReply(reply);
		comment.setRepliedAt(java.time.LocalDateTime.now());
		comment.setStatus("APPROVED");

		BlogComment savedComment = blogRepository.saveComment(comment);

		try {
			User user = userRepository.findById(comment.getUserId()).orElse(null);
			if (user != null && user.getEmail() != null) {
				String frontendUrl = configService.requireString("app.frontend-url");
				String articleLink = frontendUrl + "/blog/" + post.getId();

				java.util.Map<String, Object> context = new java.util.HashMap<>();
				context.put("user_name", user.getName());
				context.put("article_title", post.getName());
				context.put("article_link", articleLink);
				context.put("comment_content", comment.getContent());
				context.put("reply_content", reply);

				communicationService.sendAutomation(
						com.atelie.ecommerce.domain.marketing.model.AutomationType.BLOG_COMMENT_REPLY, user.getEmail(),
						context);
			}
		} catch (Exception exception) {
			log.error("Erro ao enviar e-mail de resposta de comentário: {}", exception.getMessage());
		}

		return mapToCommentDetail(savedComment);
	}

	// --- Private Detail Helpers (Application Layer) ---
	private BlogPostDetail getPostDetail(BlogPost post) {
		List<BlogPostProduct> dbProducts = blogRepository.findProductsByPost(post.getId());
		List<BlogPostDetail.BlogPostProductDetail> products = dbProducts.stream().map(product -> {
			String name = null, imageUrl = null, slug = null;
			java.math.BigDecimal price = null;
			UUID parentProductId = null;
			var prod = productRepository.findById(product.getProductId()).orElse(null);
			if (prod != null) {
				parentProductId = prod.getId();
				var mainVariant = prod.getMainVariant();
				name = mainVariant != null ? mainVariant.getTitle() : "Produto";
				price = mainVariant != null ? mainVariant.getPrice() : java.math.BigDecimal.ZERO;
				slug = mainVariant != null ? mainVariant.getSlug() : null;
				imageUrl = prod.getImageUrl();
			} else {
				var variant = variantRepository.findById(product.getProductId()).orElse(null);
				if (variant != null) {
					parentProductId = variant.getProductId();
					name = variant.getTitle();
					price = variant.getPrice();
					slug = variant.getSlug();
					imageUrl = variant.getImageUrl();
				}
			}
			return new BlogPostDetail.BlogPostProductDetail(product.getProductId(), parentProductId, product.getPosition(), name, slug, price, imageUrl);
		}).collect(Collectors.toList());

		return BlogPostDetail.builder().post(post).products(products).build();
	}

	private BlogCommentDetail mapToCommentDetail(BlogComment comment) {
		var userOpt = userRepository.findById(comment.getUserId());
		String userName = userOpt.map(User::getName).orElse("Usuário Anonimo");
		String userPhotoUrl = userOpt.map(User::getPhotoUrl).orElse(null);

		var postOpt = blogRepository.findPostById(comment.getPostId());
		String postTitle = postOpt.map(BlogPost::getName).orElse("Artigo não encontrado");

		return BlogCommentDetail.builder().comment(comment).userName(userName).userPhotoUrl(userPhotoUrl)
				.postTitle(postTitle).build();
	}

	private String toSlug(String input) {
		if (input == null || input.isBlank())
			return "";
		String normalized = Normalizer.normalize(input, Normalizer.Form.NFD);
		String slug = normalized.replaceAll("\\p{InCombiningDiacriticalMarks}+", "");
		slug = slug.toLowerCase();
		slug = slug.replaceAll("[^a-z0-9\\s-]", "");
		slug = slug.trim().replaceAll("\\s+", "-");
		slug = slug.replaceAll("-+", "-");
		return slug;
	}

	/**
	 * Gera um slug ÚNICO para o post a partir do nome. O slug de post tem constraint
	 * única no banco; quando dois títulos geram o mesmo slug (ex.: "astral"), anexa um
	 * sufixo numérico ({@code -2}, {@code -3}, …) até achar um livre — evitando o 409
	 * no salvar. Se o nome não produzir nenhum caractere de slug, usa "artigo".
	 *
	 * @param name nome/título do artigo.
	 * @return slug único ainda não usado por outro post.
	 */
	private String generateUniquePostSlug(String name) {
		String baseSlug = toSlug(name);
		if (baseSlug.isBlank()) {
			baseSlug = "artigo";
		}
		String candidate = baseSlug;
		int suffix = 2;
		while (blogRepository.findPostBySlug(candidate).isPresent()) {
			candidate = baseSlug + "-" + suffix;
			suffix++;
		}
		return candidate;
	}
}
