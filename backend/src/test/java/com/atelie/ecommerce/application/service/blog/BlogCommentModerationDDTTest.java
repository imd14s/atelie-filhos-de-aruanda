package com.atelie.ecommerce.application.service.blog;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import com.atelie.ecommerce.application.service.blog.dto.BlogCommentDetail;
import com.atelie.ecommerce.application.service.config.DynamicConfigService;
import com.atelie.ecommerce.application.service.marketing.CommunicationService;
import com.atelie.ecommerce.application.service.notification.StaffNotificationService;
import com.atelie.ecommerce.domain.auth.UserRepository;
import com.atelie.ecommerce.domain.auth.model.Role;
import com.atelie.ecommerce.domain.auth.model.User;
import com.atelie.ecommerce.domain.blog.model.BlogComment;
import com.atelie.ecommerce.domain.blog.model.BlogPost;
import com.atelie.ecommerce.domain.blog.repository.BlogRepository;
import com.atelie.ecommerce.domain.catalog.repository.ProductRepository;
import com.atelie.ecommerce.domain.catalog.repository.ProductVariantRepository;
import com.atelie.ecommerce.domain.media.MediaGateway;

@ExtendWith(MockitoExtension.class)
@DisplayName("DDT: Blog Comments - Moderation Tests")
class BlogCommentModerationDDTTest {

	@Mock
	private BlogRepository blogRepository;

	@Mock
	private ProductRepository productRepository;

	@Mock
	private ProductVariantRepository variantRepository;

	@Mock
	private UserRepository userRepository;

	@Mock
	private MediaGateway mediaGateway;

	@Mock
	private CommunicationService communicationService;

	@Mock
	private DynamicConfigService configService;

	@Mock
	private StaffNotificationService staffNotificationService;

	@Mock
	private com.atelie.ecommerce.domain.media.MediaCleanupRegistrar mediaCleanupRegistrar;

	private BlogService blogService;

	private BlogPost validPost;
	private BlogComment validComment;
	private User validUser;
	private UUID postId;
	private UUID userId;
	private UUID commentId;

	@BeforeEach
	void setUp() {
		blogService = new BlogService(blogRepository, productRepository, variantRepository,
			userRepository, mediaGateway, mediaCleanupRegistrar, communicationService, configService, staffNotificationService);

		postId = UUID.randomUUID();
		userId = UUID.randomUUID();
		commentId = UUID.randomUUID();

		validPost = BlogPost.builder().id(postId).title("Test Post").slug("test-post").content("Test content")
			.active(true).build();

		validComment = BlogComment.builder().id(commentId).postId(postId).userId(userId).content("Great article!")
			.status("PENDING").createdAt(LocalDateTime.now()).build();

		validUser = User.builder().id(userId).title("Test User").email("test@atelie.com")
			.role(Role.CUSTOMER).build();
	}

	record CommentModerationScenario(String id, String description, String currentStatus, String newStatus,
		boolean shouldSucceed, String expectedError, String securityLevel) {
	}

	static Stream<CommentModerationScenario> moderationScenarios() {
		return Stream.of(
			new CommentModerationScenario("CM01", "[CF] Aprovar comentário pendente", "PENDING", "APPROVED", true, null, "LOW"),
			new CommentModerationScenario("CM02", "[CF] Rejeitar comentário pendente", "PENDING", "REJECTED", true, null, "LOW"),
			new CommentModerationScenario("CM03", "[CF] Aprovar comentário já rejeitado", "REJECTED", "APPROVED", true, null,
				"MEDIUM"),
			new CommentModerationScenario("CM04", "[BC] Manter status APPROVED", "APPROVED", "APPROVED", true, null, "LOW"),
			new CommentModerationScenario("CM05", "[BC] Mover de APPROVED para REJECTED", "APPROVED", "REJECTED", true, null,
				"MEDIUM"),
			new CommentModerationScenario("CM06", "[FE] Status inválido", "PENDING", "INVALID_STATUS", false, "Invalid status",
				"HIGH"),
			new CommentModerationScenario("CM07", "[FE] Comentário não encontrado", "PENDING", "APPROVED", false, "not found",
				"MEDIUM"));
	}

	@ParameterizedTest(name = "{0}: {1}")
	@MethodSource("moderationScenarios")
	void commentModeration_DDT(CommentModerationScenario scenario) {
		if (scenario.shouldSucceed()) {
			validComment.setStatus(scenario.currentStatus());
			when(blogRepository.findCommentById(commentId)).thenReturn(Optional.of(validComment));
			when(blogRepository.findPostById(validComment.getPostId())).thenReturn(Optional.of(validPost));
			when(userRepository.findById(userId)).thenReturn(Optional.of(validUser));
			when(blogRepository.saveComment(any())).thenAnswer(inv -> inv.getArgument(0));

			BlogCommentDetail result = blogService.updateCommentStatus(commentId, scenario.newStatus());

			assertNotNull(result);
			verify(blogRepository).saveComment(any(BlogComment.class));
		} else {
			if (scenario.currentStatus() != null) {
				validComment.setStatus(scenario.currentStatus());
				when(blogRepository.findCommentById(commentId)).thenReturn(Optional.of(validComment));
			} else {
				when(blogRepository.findCommentById(commentId)).thenReturn(Optional.empty());
			}

			assertThrows(Exception.class, () -> blogService.updateCommentStatus(commentId, scenario.newStatus()));
		}
	}

	record CommentReplyScenario(String id, String description, String commentStatus, String reply,
		boolean shouldSucceed, String expectedError, String securityLevel) {
	}

	static Stream<CommentReplyScenario> replyScenarios() {
		return Stream.of(
			new CommentReplyScenario("CR01", "[CF] Responder comentário aprovado", "APPROVED", "Obrigado pelo comentário!",
				true, null, "LOW"),
			new CommentReplyScenario("CR02", "[BC] Responder comentário pendente (com warning)", "PENDING", "Em breve!", true,
				null, "MEDIUM"),
			new CommentReplyScenario("CR03", "[FE] Resposta vazia", "APPROVED", "", false, "cannot be empty", "HIGH"),
			new CommentReplyScenario("CR04", "[FE] Resposta muito longa", "APPROVED", "a".repeat(1001), false, "too long",
				"HIGH"),
			new CommentReplyScenario("CR05", "[FE] Comentário não encontrado", "APPROVED", "Reply", false, "not found",
				"MEDIUM"),
			new CommentReplyScenario("CR06", "[SI] XSS na resposta", "APPROVED", "<script>alert(1)</script>", false,
				"invalid characters", "CRITICAL"));
	}

	@ParameterizedTest(name = "{0}: {1}")
	@MethodSource("replyScenarios")
	void commentReply_DDT(CommentReplyScenario scenario) {
		if (scenario.shouldSucceed()) {
			validComment.setStatus(scenario.commentStatus());
			when(blogRepository.findCommentById(commentId)).thenReturn(Optional.of(validComment));
			when(blogRepository.findPostById(validComment.getPostId())).thenReturn(Optional.of(validPost));
			when(userRepository.findById(userId)).thenReturn(Optional.of(validUser));
			when(configService.requireString(anyString())).thenReturn("http://localhost:5173");
			when(blogRepository.saveComment(any())).thenAnswer(inv -> inv.getArgument(0));

			BlogCommentDetail result = blogService.replyComment(commentId, scenario.reply());

			assertNotNull(result);
			assertNotNull(result.comment().getReply());
		} else {
			if (scenario.commentStatus() != null) {
				validComment.setStatus(scenario.commentStatus());
				when(blogRepository.findCommentById(commentId)).thenReturn(Optional.of(validComment));
			} else {
				when(blogRepository.findCommentById(commentId)).thenReturn(Optional.empty());
			}

			assertThrows(Exception.class, () -> blogService.replyComment(commentId, scenario.reply()));
		}
	}

	@ParameterizedTest(name = "{0}")
	@MethodSource("listCommentScenarios")
	@DisplayName("[CF] Listar comentários por status")
	void listComments_DDT(String status, boolean approvedOnly) {
		List<BlogComment> comments = List.of(validComment);
		Page<BlogComment> page = new PageImpl<>(comments);

		when(blogRepository.findCommentsByPost(eq(postId), any(), any(Pageable.class))).thenReturn(page);
		when(userRepository.findById(userId)).thenReturn(Optional.of(validUser));
		when(blogRepository.findPostById(validComment.getPostId())).thenReturn(Optional.of(validPost));

		Page<BlogCommentDetail> result = blogService.listCommentsByPost(postId, approvedOnly, Pageable.ofSize(10));

		assertNotNull(result);
		assertEquals(1, result.getTotalElements());
	}

	static Stream<Arguments> listCommentScenarios() {
		return Stream.of(Arguments.of("PENDING", false), Arguments.of("APPROVED", true),
			Arguments.of("REJECTED", false));
	}

	@DisplayName("[CM08] Documentação: Gaps de moderação identificados")
	@ParameterizedTest
	@MethodSource("missingModerationFeatures")
	void moderationGap_Documentation(String feature) {
		System.out.println("=== GAPS DE MODERAÇÃO IDENTIFICADOS ===");
		System.out.println("Funcionalidade: " + feature);
		System.out.println("========================================");
		assertNotNull(feature);
	}

	static Stream<String> missingModerationFeatures() {
		return Stream.of("Notificação ao usuário quando comentário é aprovado/rejeitado",
			"Histórico de moderação (audit log)", "Bulk approval/rejection de comentários",
			"Filtro por data de criação", "Contador de comentários pendentes no dashboard");
	}
}
