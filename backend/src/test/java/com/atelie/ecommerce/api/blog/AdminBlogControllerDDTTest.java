package com.atelie.ecommerce.api.blog;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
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

import com.atelie.ecommerce.application.dto.blog.BlogCategoryRequest;
import com.atelie.ecommerce.application.dto.blog.BlogCommentReplyRequest;
import com.atelie.ecommerce.application.dto.blog.BlogCommentStatusUpdateRequest;
import com.atelie.ecommerce.application.dto.blog.BlogPostProductDto;
import com.atelie.ecommerce.application.dto.blog.BlogPostRequest;
import com.atelie.ecommerce.application.security.UserPrincipal;
import com.atelie.ecommerce.domain.auth.UserRepository;
import com.atelie.ecommerce.domain.auth.model.Role;
import com.atelie.ecommerce.domain.auth.model.User;
import com.atelie.ecommerce.domain.blog.model.BlogCategory;
import com.atelie.ecommerce.domain.blog.model.BlogComment;
import com.atelie.ecommerce.domain.blog.model.BlogPost;
import com.atelie.ecommerce.domain.blog.repository.BlogRepository;
import com.atelie.ecommerce.domain.catalog.model.Product;
import com.atelie.ecommerce.domain.catalog.repository.ProductRepository;
import com.fasterxml.jackson.databind.ObjectMapper;

@SpringBootTest(classes = com.atelie.ecommerce.EcommerceApplication.class)
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
@DisplayName("AdminBlogController - DDT Coverage Tests")
public class AdminBlogControllerDDTTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private BlogRepository blogRepository;

    @Autowired
    private UserRepository userRepository;
    
    @Autowired
    private ProductRepository productRepository;

    private User adminUser;
    private BlogCategory activeCategory;
    private BlogPost activePost;
    private BlogComment existingComment;
    private Product testProduct;

    @BeforeEach
    void setUp() {
        adminUser = new User();
        adminUser.setId(UUID.randomUUID());
        adminUser.setName("Admin User");
        adminUser.setEmail("admin@atelie.com");
        adminUser.setPassword("password123");
        adminUser.setDocument("12345678901");
        adminUser.setDocumentType("CPF");
        adminUser.setRole(Role.ADMIN);
        adminUser.setActive(true);
        adminUser = userRepository.save(adminUser);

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

        existingComment = BlogComment.builder()
                .id(UUID.randomUUID())
                .postId(activePost.getId())
                .userId(adminUser.getId())
                .content("Test comment")
                .status("PENDING")
                .build();
        existingComment = blogRepository.saveComment(existingComment);
        
        testProduct = Product.builder()
                .id(UUID.randomUUID())
                .title("Test Product")
                .description("Description")
                .price(new java.math.BigDecimal("100.00"))
                .active(true)
                .build();
        testProduct = productRepository.save(testProduct);
    }

    private void mockAdminAuthentication() {
        UserPrincipal principal = new UserPrincipal(
                adminUser.getId().toString(),
                adminUser.getName(),
                adminUser.getEmail(),
                adminUser.getPassword(),
                adminUser.getPhotoUrl(),
                true,
                List.of(new SimpleGrantedAuthority("ROLE_ADMIN")),
                false,
                adminUser.getCellphone(),
                adminUser.getDocument(),
                adminUser.getDocumentType(),
                adminUser.getBirthDate(),
                adminUser.getGender());
        Authentication auth = new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities());
        SecurityContextHolder.getContext().setAuthentication(auth);
    }

    @Test
    @DisplayName("[CF] Criar categoria retorna sucesso")
    @WithMockUser(roles = "ADMIN")
    void createCategory_Success() throws Exception {
        BlogCategoryRequest request = BlogCategoryRequest.builder()
                .title("New Category")
                .active(true)
                .build();

        mockMvc.perform(post("/api/admin/blog/categories")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andDo(print())
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title").value("New Category"));
    }

    @Test
    @DisplayName("[CF] Criar subcategoria retorna sucesso")
    @WithMockUser(roles = "ADMIN")
    void createSubcategory_Success() throws Exception {
        BlogCategoryRequest request = BlogCategoryRequest.builder()
                .title("Java")
                .parentId(activeCategory.getId())
                .active(true)
                .build();

        mockMvc.perform(post("/api/admin/blog/categories")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andDo(print())
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title").value("Java"));
    }

    @Test
    @DisplayName("[CF] Listar todas as categorias (incluindo inativas) retorna sucesso")
    @WithMockUser(roles = "ADMIN")
    void listAllCategories_Success() throws Exception {
        mockMvc.perform(get("/api/admin/blog/categories")
                        .param("activeOnly", "false")
                        .param("page", "0")
                        .param("size", "10"))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray());
    }

    @Test
    @DisplayName("[CF] Atualizar categoria retorna sucesso")
    @WithMockUser(roles = "ADMIN")
    void updateCategory_Success() throws Exception {
        BlogCategoryRequest request = BlogCategoryRequest.builder()
                .title("Updated Category")
                .active(true)
                .build();

        mockMvc.perform(put("/api/admin/blog/categories/{id}", activeCategory.getId())
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Updated Category"));
    }

    @Test
    @DisplayName("[FE] Atualizar categoria inexistente retorna 404")
    @WithMockUser(roles = "ADMIN")
    void updateCategory_NotFound() throws Exception {
        BlogCategoryRequest request = BlogCategoryRequest.builder()
                .title("Updated Category")
                .active(true)
                .build();

        mockMvc.perform(put("/api/admin/blog/categories/{id}", UUID.randomUUID())
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andDo(print())
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("[CF] Deletar categoria retorna sucesso")
    @WithMockUser(roles = "ADMIN")
    void deleteCategory_Success() throws Exception {
        BlogCategory newCategory = BlogCategory.builder()
                .id(UUID.randomUUID())
                .title("To Delete")
                .active(true)
                .build();
        newCategory = blogRepository.saveCategory(newCategory);

        mockMvc.perform(delete("/api/admin/blog/categories/{id}", newCategory.getId())
                        .with(csrf()))
                .andDo(print())
                .andExpect(status().isNoContent());
    }

    @Test
    @DisplayName("[FE] Deletar categoria inexistente retorna 404")
    @WithMockUser(roles = "ADMIN")
    void deleteCategory_NotFound() throws Exception {
        mockMvc.perform(delete("/api/admin/blog/categories/{id}", UUID.randomUUID())
                        .with(csrf()))
                .andDo(print())
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("[CF] Criar post retorna sucesso")
    @WithMockUser(roles = "ADMIN")
    void createPost_Success() throws Exception {
        BlogPostRequest request = BlogPostRequest.builder()
                .title("New Post")
                .content("<p>Content</p>")
                .coverImageUrl("https://example.com/cover.jpg")
                .categoryId(activeCategory.getId())
                .active(true)
                .build();

        mockMvc.perform(post("/api/admin/blog/posts")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andDo(print())
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title").value("New Post"));
    }

    @Test
    @DisplayName("[CF] Criar post com produtos retorna sucesso")
    @WithMockUser(roles = "ADMIN")
    void createPostWithProducts_Success() throws Exception {
        BlogPostRequest request = BlogPostRequest.builder()
                .title("Post with Products")
                .content("<p>Content</p>")
                .coverImageUrl("https://example.com/cover.jpg")
                .categoryId(activeCategory.getId())
                .active(true)
                .products(List.of(BlogPostProductDto.builder()
                        .productId(testProduct.getId())
                        .position(1)
                        .build()))
                .build();

        mockMvc.perform(post("/api/admin/blog/posts")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andDo(print())
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title").value("Post with Products"));
    }

    @Test
    @DisplayName("[CF] Listar todos os posts retorna sucesso")
    @WithMockUser(roles = "ADMIN")
    void listAllPosts_Success() throws Exception {
        mockMvc.perform(get("/api/admin/blog/posts")
                        .param("activeOnly", "false")
                        .param("page", "0")
                        .param("size", "10"))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray());
    }

    @Test
    @DisplayName("[CF] Atualizar post retorna sucesso")
    @WithMockUser(roles = "ADMIN")
    void updatePost_Success() throws Exception {
        BlogPostRequest request = BlogPostRequest.builder()
                .title("Updated Post")
                .content("<p>Updated Content</p>")
                .coverImageUrl("https://example.com/cover.jpg")
                .categoryId(activeCategory.getId())
                .active(true)
                .build();

        mockMvc.perform(put("/api/admin/blog/posts/{id}", activePost.getId())
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Updated Post"));
    }

    @Test
    @DisplayName("[FE] Atualizar post inexistente retorna 404")
    @WithMockUser(roles = "ADMIN")
    void updatePost_NotFound() throws Exception {
        BlogPostRequest request = BlogPostRequest.builder()
                .title("Updated Post")
                .content("<p>Content</p>")
                .coverImageUrl("https://example.com/cover.jpg")
                .categoryId(activeCategory.getId())
                .active(true)
                .build();

        mockMvc.perform(put("/api/admin/blog/posts/{id}", UUID.randomUUID())
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andDo(print())
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("[CF] Deletar post retorna sucesso")
    @WithMockUser(roles = "ADMIN")
    void deletePost_Success() throws Exception {
        BlogPost newPost = BlogPost.builder()
                .id(UUID.randomUUID())
                .title("To Delete")
                .content("<p>Content</p>")
                .coverImageUrl("https://example.com/image.jpg")
                .categoryId(activeCategory.getId())
                .active(true)
                .build();
        newPost = blogRepository.savePost(newPost);

        mockMvc.perform(delete("/api/admin/blog/posts/{id}", newPost.getId())
                        .with(csrf()))
                .andDo(print())
                .andExpect(status().isNoContent());
    }

    @Test
    @DisplayName("[FE] Deletar post inexistente retorna 404")
    @WithMockUser(roles = "ADMIN")
    void deletePost_NotFound() throws Exception {
        mockMvc.perform(delete("/api/admin/blog/posts/{id}", UUID.randomUUID())
                        .with(csrf()))
                .andDo(print())
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("[CF] Listar todos os comentários retorna sucesso")
    @WithMockUser(roles = "ADMIN")
    void listAllComments_Success() throws Exception {
        mockMvc.perform(get("/api/admin/blog/comments")
                        .param("page", "0")
                        .param("size", "10"))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray());
    }

    @Test
    @DisplayName("[CF] Listar comentários filtrados por status retorna sucesso")
    @WithMockUser(roles = "ADMIN")
    void listCommentsByStatus_Success() throws Exception {
        mockMvc.perform(get("/api/admin/blog/comments")
                        .param("status", "PENDING")
                        .param("page", "0")
                        .param("size", "10"))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray());
    }

    @Test
    @DisplayName("[CF] Atualizar status do comentário para APPROVED retorna sucesso")
    @WithMockUser(roles = "ADMIN")
    void approveComment_Success() throws Exception {
        BlogCommentStatusUpdateRequest request = BlogCommentStatusUpdateRequest.builder()
                .status("APPROVED")
                .build();

        mockMvc.perform(patch("/api/admin/blog/comments/{id}/status", existingComment.getId())
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andDo(print())
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("[CF] Atualizar status do comentário para REJECTED retorna sucesso")
    @WithMockUser(roles = "ADMIN")
    void rejectComment_Success() throws Exception {
        BlogCommentStatusUpdateRequest request = BlogCommentStatusUpdateRequest.builder()
                .status("REJECTED")
                .build();

        mockMvc.perform(patch("/api/admin/blog/comments/{id}/status", existingComment.getId())
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andDo(print())
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("[FE] Atualizar status de comentário inexistente retorna 404")
    @WithMockUser(roles = "ADMIN")
    void updateCommentStatus_NotFound() throws Exception {
        BlogCommentStatusUpdateRequest request = BlogCommentStatusUpdateRequest.builder()
                .status("APPROVED")
                .build();

        mockMvc.perform(patch("/api/admin/blog/comments/{id}/status", UUID.randomUUID())
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andDo(print())
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("[CF] Deletar comentário retorna sucesso")
    @WithMockUser(roles = "ADMIN")
    void deleteComment_Success() throws Exception {
        BlogComment newComment = BlogComment.builder()
                .id(UUID.randomUUID())
                .postId(activePost.getId())
                .userId(adminUser.getId())
                .content("To Delete")
                .status("PENDING")
                .build();
        newComment = blogRepository.saveComment(newComment);

        mockMvc.perform(delete("/api/admin/blog/comments/{id}", newComment.getId())
                        .with(csrf()))
                .andDo(print())
                .andExpect(status().isNoContent());
    }

    @Test
    @DisplayName("[FE] Deletar comentário inexistente retorna 404")
    @WithMockUser(roles = "ADMIN")
    void deleteComment_NotFound() throws Exception {
        mockMvc.perform(delete("/api/admin/blog/comments/{id}", UUID.randomUUID())
                        .with(csrf()))
                .andDo(print())
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("[CF] Responder comentário retorna sucesso")
    @WithMockUser(roles = "ADMIN")
    void replyComment_Success() throws Exception {
        BlogCommentReplyRequest request = BlogCommentReplyRequest.builder()
                .reply("This is a reply")
                .build();

        mockMvc.perform(post("/api/admin/blog/comments/{id}/replies", existingComment.getId())
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andDo(print())
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("[FE] Responder comentário inexistente retorna 404")
    @WithMockUser(roles = "ADMIN")
    void replyComment_NotFound() throws Exception {
        BlogCommentReplyRequest request = BlogCommentReplyRequest.builder()
                .reply("Reply")
                .build();

        mockMvc.perform(post("/api/admin/blog/comments/{id}/replies", UUID.randomUUID())
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andDo(print())
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("[SA] Usuário não admin acessando endpoints retorna 403")
    @WithMockUser(roles = "CUSTOMER")
    void accessWithNonAdminRole_Forbidden() throws Exception {
        mockMvc.perform(get("/api/admin/blog/categories"))
                .andDo(print())
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("[SI] Criar categoria com XSS no nome é rejeitado")
    @WithMockUser(roles = "ADMIN")
    void createCategory_XSS_Rejected() throws Exception {
        BlogCategoryRequest request = BlogCategoryRequest.builder()
                .title("<script>alert('XSS')</script>Category")
                .active(true)
                .build();

        mockMvc.perform(post("/api/admin/blog/categories")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andDo(print())
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    @DisplayName("[SI] Criar post com XSS no título é rejeitado")
    @WithMockUser(roles = "ADMIN")
    void createPost_XSS_Rejected() throws Exception {
        BlogPostRequest request = BlogPostRequest.builder()
                .title("<img src=x onerror=alert(1)>Title")
                .content("<p>Content</p>")
                .coverImageUrl("https://example.com/cover.jpg")
                .categoryId(activeCategory.getId())
                .active(true)
                .build();

        mockMvc.perform(post("/api/admin/blog/posts")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andDo(print())
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("[BC] Criar categoria com nome muito longo retorna erro")
    @WithMockUser(roles = "ADMIN")
    void createCategory_NameTooLong() throws Exception {
        String longName = "A".repeat(300);
        BlogCategoryRequest request = BlogCategoryRequest.builder()
                .title(longName)
                .active(true)
                .build();

        mockMvc.perform(post("/api/admin/blog/categories")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andDo(print())
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    @DisplayName("[FE] Categoria pai não encontrada retorna 404")
    @WithMockUser(roles = "ADMIN")
    void createSubcategory_ParentNotFound() throws Exception {
        BlogCategoryRequest request = BlogCategoryRequest.builder()
                .title("Subcategory")
                .parentId(UUID.randomUUID())
                .active(true)
                .build();

        mockMvc.perform(post("/api/admin/blog/categories")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andDo(print())
                .andExpect(status().isNotFound());
    }
}
