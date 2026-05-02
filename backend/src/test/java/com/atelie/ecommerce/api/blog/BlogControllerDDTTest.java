package com.atelie.ecommerce.api.blog;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.atelie.ecommerce.application.dto.blog.BlogCommentRequest;
import com.atelie.ecommerce.application.security.UserPrincipal;
import com.atelie.ecommerce.domain.auth.UserRepository;
import com.atelie.ecommerce.domain.auth.model.Role;
import com.atelie.ecommerce.domain.auth.model.User;
import com.atelie.ecommerce.domain.blog.model.BlogCategory;
import com.atelie.ecommerce.domain.blog.model.BlogComment;
import com.atelie.ecommerce.domain.blog.model.BlogPost;
import com.atelie.ecommerce.domain.blog.repository.BlogRepository;
import com.fasterxml.jackson.databind.ObjectMapper;

@SpringBootTest(classes = com.atelie.ecommerce.EcommerceApplication.class)
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
@DisplayName("BlogController - DDT Coverage Tests (Public)")
public class BlogControllerDDTTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private BlogRepository blogRepository;

    @Autowired
    private UserRepository userRepository;

    private User testUser;
    private BlogCategory activeCategory;
    private BlogPost activePost;

    @BeforeEach
    void setUp() {
        activeCategory = BlogCategory.builder()
                .id(UUID.randomUUID())
                .title("Tech")
                .active(true)
                .build();
        activeCategory = blogRepository.saveCategory(activeCategory);

        activePost = BlogPost.builder()
                .id(UUID.randomUUID())
                .title("Introduction to Java")
                .content("<p>Java is great</p>")
                .coverImageUrl("https://example.com/image.jpg")
                .slug("introduction-to-java")
                .categoryId(activeCategory.getId())
                .active(true)
                .build();
        activePost = blogRepository.savePost(activePost);

        testUser = new User();
        testUser.setId(UUID.randomUUID());
        testUser.setName("Test User");
        testUser.setEmail("test@example.com");
        testUser.setPassword("password123");
        testUser.setDocument("12345678901");
        testUser.setDocumentType("CPF");
        testUser.setRole(Role.CUSTOMER);
        testUser.setActive(true);
        testUser = userRepository.save(testUser);
    }

    private void mockAuthentication(User authenticatedUser) {
        UserPrincipal principal = new UserPrincipal(
                authenticatedUser.getId().toString(),
                authenticatedUser.getName(),
                authenticatedUser.getEmail(),
                authenticatedUser.getPassword(),
                authenticatedUser.getPhotoUrl(),
                true,
                List.of(new SimpleGrantedAuthority("ROLE_CUSTOMER")),
                false,
                authenticatedUser.getCellphone(),
                authenticatedUser.getDocument(),
                authenticatedUser.getDocumentType(),
                authenticatedUser.getBirthDate(),
                authenticatedUser.getGender());
        Authentication auth = new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities());
        SecurityContextHolder.getContext().setAuthentication(auth);
    }

    @Test
    @DisplayName("[CF] Listar categorias ativas retorna sucesso")
    void listActiveCategories_Success() throws Exception {
        mockMvc.perform(get("/api/blog/categories"))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
    }

    @Test
    @DisplayName("[CF] Listar posts com paginação retorna sucesso")
    void listPosts_Success() throws Exception {
        mockMvc.perform(get("/api/blog/posts")
                        .param("page", "0")
                        .param("size", "10"))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray());
    }

    @Test
    @DisplayName("[CF] Listar posts por categoria retorna sucesso")
    void listPostsByCategory_Success() throws Exception {
        mockMvc.perform(get("/api/blog/posts")
                        .param("category", activeCategory.getId().toString()))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray());
    }

    @Test
    @DisplayName("[CF] Buscar post por ID retorna sucesso")
    void getPostById_Success() throws Exception {
        mockMvc.perform(get("/api/blog/posts/{id}", activePost.getId()))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Introduction to Java"));
    }

    @Test
    @DisplayName("[FE] Buscar post por ID inexistente retorna 404")
    void getPostById_NotFound() throws Exception {
        mockMvc.perform(get("/api/blog/posts/{id}", UUID.randomUUID()))
                .andDo(print())
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("[CF] Buscar post por slug retorna sucesso")
    void getPostBySlug_Success() throws Exception {
        mockMvc.perform(get("/api/blog/posts/slug/{slug}", activePost.getSlug()))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Introduction to Java"));
    }

    @Test
    @DisplayName("[FE] Buscar post por slug inexistente retorna 404")
    void getPostBySlug_NotFound() throws Exception {
        mockMvc.perform(get("/api/blog/posts/slug/{slug}", "non-existent-slug"))
                .andDo(print())
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("[CF] Listar comentários aprovados retorna sucesso")
    void listApprovedComments_Success() throws Exception {
        BlogComment comment = BlogComment.builder()
                .id(UUID.randomUUID())
                .postId(activePost.getId())
                .userId(testUser.getId())
                .content("Great article!")
                .status("APPROVED")
                .build();
        blogRepository.saveComment(comment);

        mockMvc.perform(get("/api/blog/posts/{postId}/comments", activePost.getId())
                        .param("page", "0")
                        .param("size", "10"))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray());
    }

    @Test
    @DisplayName("[FE] Listar comentários de post inexistente retorna 404")
    void listComments_PostNotFound() throws Exception {
        mockMvc.perform(get("/api/blog/posts/{postId}/comments", UUID.randomUUID())
                        .param("page", "0")
                        .param("size", "10"))
                .andDo(print())
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("[CF] Adicionar comentário autenticado retorna sucesso")
    @WithMockUser
    void addComment_Authenticated_Success() throws Exception {
        mockAuthentication(testUser);

        BlogCommentRequest request = new BlogCommentRequest();
        request.setContent("This is a test comment");

        mockMvc.perform(post("/api/blog/posts/{postId}/comments", activePost.getId())
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").value("This is a test comment"));
    }

    @Test
    @DisplayName("[SA] Adicionar comentário não autenticado retorna 403")
    void addComment_Unauthenticated_Forbidden() throws Exception {
        BlogCommentRequest request = new BlogCommentRequest();
        request.setContent("This is a test comment");

        mockMvc.perform(post("/api/blog/posts/{postId}/comments", activePost.getId())
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andDo(print())
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("[SI] Adicionar comentário com XSS é rejeitado")
    @WithMockUser
    void addComment_XSS_Rejected() throws Exception {
        mockAuthentication(testUser);

        BlogCommentRequest request = new BlogCommentRequest();
        request.setContent("<script>alert('XSS')</script>Test comment");

        mockMvc.perform(post("/api/blog/posts/{postId}/comments", activePost.getId())
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andDo(print())
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    @DisplayName("[FE] Adicionar comentário em post inexistente retorna 404")
    @WithMockUser
    void addComment_PostNotFound() throws Exception {
        mockAuthentication(testUser);

        BlogCommentRequest request = new BlogCommentRequest();
        request.setContent("Test comment");

        mockMvc.perform(post("/api/blog/posts/{postId}/comments", UUID.randomUUID())
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andDo(print())
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("[BC] Listar posts com página vazia retorna array vazio")
    void listPosts_EmptyPage() throws Exception {
        mockMvc.perform(get("/api/blog/posts")
                        .param("page", "100")
                        .param("size", "10"))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isEmpty());
    }
}
