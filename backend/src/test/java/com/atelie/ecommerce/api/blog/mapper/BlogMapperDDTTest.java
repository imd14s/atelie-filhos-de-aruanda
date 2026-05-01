package com.atelie.ecommerce.api.blog.mapper;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import com.atelie.ecommerce.application.dto.blog.BlogCategoryResponse;
import com.atelie.ecommerce.application.dto.blog.BlogCommentResponse;
import com.atelie.ecommerce.application.dto.blog.BlogPostProductDto;
import com.atelie.ecommerce.application.dto.blog.BlogPostResponse;
import com.atelie.ecommerce.domain.blog.model.BlogCategory;
import com.atelie.ecommerce.domain.blog.model.BlogComment;
import com.atelie.ecommerce.domain.blog.model.BlogPost;

class BlogMapperDDTTest {

    private final BlogMapper mapper = new BlogMapper();

    @Nested
    @DisplayName("BlogMapper - toResponse(BlogCategory) Tests")
    class ToCategoryResponseTests {

        @Test
        void toResponse_NullCategory_ReturnsNull() {
            BlogCategoryResponse result = mapper.toResponse((BlogCategory) null);
            assertNull(result);
        }

        @Test
        void toResponse_CompleteCategory_MapsAllFields() {
            UUID categoryId = UUID.randomUUID();
            UUID parentId = UUID.randomUUID();
            LocalDateTime now = LocalDateTime.now();

            BlogCategory category = BlogCategory.builder()
                    .id(categoryId)
                    .title("Fashion Category")
                    .parentId(parentId)
                    .active(true)
                    .createdAt(now)
                    .updatedAt(now)
                    .build();

            BlogCategoryResponse result = mapper.toResponse(category);

            assertNotNull(result);
            assertEquals(categoryId, result.getId());
            assertEquals("Fashion Category", result.getTitle());
            assertEquals(parentId, result.getParentId());
            assertTrue(result.getActive());
            assertNotNull(result.getCreatedAt());
            assertNotNull(result.getUpdatedAt());
        }

        @Test
        void toResponse_CategoryWithoutParent_MapsWithNullParent() {
            BlogCategory category = BlogCategory.builder()
                    .id(UUID.randomUUID())
                    .title("Root Category")
                    .parentId(null)
                    .active(true)
                    .build();

            BlogCategoryResponse result = mapper.toResponse(category);

            assertNotNull(result);
            assertNull(result.getParentId());
            assertEquals("Root Category", result.getTitle());
        }

        @Test
        void toResponse_InactiveCategory_MapsCorrectly() {
            BlogCategory category = BlogCategory.builder()
                    .id(UUID.randomUUID())
                    .title("Inactive Category")
                    .active(false)
                    .build();

            BlogCategoryResponse result = mapper.toResponse(category);

            assertNotNull(result);
            assertFalse(result.getActive());
        }

        @ParameterizedTest
        @MethodSource("provideCategoryScenarios")
        void toResponse_MappingScenarios(String description, BlogCategory category) {
            BlogCategoryResponse result = mapper.toResponse(category);

            if (category == null) {
                assertNull(result);
            } else {
                assertNotNull(result);
                assertEquals(category.getId(), result.getId());
                assertEquals(category.getTitle(), result.getTitle());
            }
        }

        static Stream<Object[]> provideCategoryScenarios() {
            return Stream.of(
                    new Object[]{"T01: [CF] Null category", null},
                    new Object[]{"T02: [CF] Category with parent", BlogCategory.builder()
                            .id(UUID.randomUUID())
                            .title("Parent Category")
                            .parentId(UUID.randomUUID())
                            .active(true)
                            .createdAt(LocalDateTime.now())
                            .updatedAt(LocalDateTime.now())
                            .build()},
                    new Object[]{"T03: [BC] Root category", BlogCategory.builder()
                            .id(UUID.randomUUID())
                            .title("Root")
                            .parentId(null)
                            .active(true)
                            .build()}
            );
        }
    }

    @Nested
    @DisplayName("BlogMapper - toCategoryResponseList Tests")
    class ToCategoryListTests {

        @Test
        void toCategoryResponseList_NullList_ReturnsEmptyList() {
            List<BlogCategoryResponse> result = mapper.toCategoryResponseList(null);
            assertNotNull(result);
            assertTrue(result.isEmpty());
        }

        @Test
        void toCategoryResponseList_EmptyList_ReturnsEmptyList() {
            List<BlogCategoryResponse> result = mapper.toCategoryResponseList(List.of());
            assertNotNull(result);
            assertTrue(result.isEmpty());
        }

        @Test
        void toCategoryResponseList_MultipleCategories_MapsAll() {
            BlogCategory cat1 = BlogCategory.builder()
                    .id(UUID.randomUUID())
                    .title("Category 1")
                    .active(true)
                    .build();

            BlogCategory cat2 = BlogCategory.builder()
                    .id(UUID.randomUUID())
                    .title("Category 2")
                    .active(false)
                    .build();

            BlogCategory cat3 = BlogCategory.builder()
                    .id(UUID.randomUUID())
                    .title("Category 3")
                    .active(true)
                    .build();

            List<BlogCategoryResponse> result = mapper.toCategoryResponseList(List.of(cat1, cat2, cat3));

            assertEquals(3, result.size());
            assertEquals("Category 1", result.get(0).getTitle());
            assertEquals("Category 2", result.get(1).getTitle());
            assertEquals("Category 3", result.get(2).getTitle());
        }
    }

    @Nested
    @DisplayName("BlogMapper - toResponse(BlogPost, List) Tests")
    class ToPostResponseTests {

        @Test
        void toResponse_NullPost_ReturnsNull() {
            BlogPostResponse result = mapper.toResponse((BlogPost) null, null);
            assertNull(result);
        }

        @Test
        void toResponse_PostWithProducts_MapsAllFields() {
            UUID postId = UUID.randomUUID();
            UUID categoryId = UUID.randomUUID();
            UUID productId = UUID.randomUUID();
            LocalDateTime now = LocalDateTime.now();

            BlogPost post = BlogPost.builder()
                    .id(postId)
                    .title("Summer Collection 2026")
                    .slug("summer-collection-2026")
                    .content("<p>Summer content here</p>")
                    .coverImageUrl("https://example.com/cover.jpg")
                    .videoUrl("https://youtube.com/watch?v=abc")
                    .categoryId(categoryId)
                    .productId(productId)
                    .active(true)
                    .createdAt(now)
                    .updatedAt(now)
                    .build();

            BlogPostProductDto product = BlogPostProductDto.builder()
                    .productId(productId)
                    .title("Summer Product")
                    .price(new BigDecimal("129.90"))
                    .build();

            BlogPostResponse result = mapper.toResponse(post, List.of(product));

            assertNotNull(result);
            assertEquals(postId, result.getId());
            assertEquals("Summer Collection 2026", result.getTitle());
            assertEquals("summer-collection-2026", result.getSlug());
            assertEquals("<p>Summer content here</p>", result.getContent());
            assertEquals("https://example.com/cover.jpg", result.getCoverImageUrl());
            assertEquals("https://youtube.com/watch?v=abc", result.getVideoUrl());
            assertEquals(categoryId, result.getCategoryId());
            assertEquals(productId, result.getProductId());
            assertTrue(result.getActive());
            assertNotNull(result.getProducts());
            assertEquals(1, result.getProducts().size());
            assertEquals("Summer Product", result.getProducts().get(0).getTitle());
        }

        @Test
        void toResponse_PostWithoutProducts_NullList() {
            BlogPost post = BlogPost.builder()
                    .id(UUID.randomUUID())
                    .title("Post Without Products")
                    .slug("post-without-products")
                    .content("Content")
                    .active(true)
                    .build();

            BlogPostResponse result = mapper.toResponse(post, null);

            assertNotNull(result);
            assertNull(result.getProducts());
        }

        @Test
        void toResponse_NullPostWithProducts_ReturnsNull() {
            BlogPostResponse result = mapper.toResponse(null, List.of(BlogPostProductDto.builder()
                    .productId(UUID.randomUUID())
                    .build()));

            assertNull(result);
        }

        @ParameterizedTest
        @MethodSource("providePostScenarios")
        void toResponse_PostScenarios(String description, BlogPost post, List<BlogPostProductDto> products) {
            BlogPostResponse result = mapper.toResponse(post, products);

            if (post == null) {
                assertNull(result);
            } else {
                assertNotNull(result);
                assertEquals(post.getId(), result.getId());
            }
        }

        static Stream<Object[]> providePostScenarios() {
            return Stream.of(
                    new Object[]{"T01: [CF] Null post", null, null},
                    new Object[]{"T02: [CF] Post with products", BlogPost.builder()
                            .id(UUID.randomUUID())
                            .title("Full Post")
                            .slug("full-post")
                            .content("Content")
                            .active(true)
                            .build(),
                            List.of(BlogPostProductDto.builder()
                                    .productId(UUID.randomUUID())
                                    .title("Product")
                                    .price(new BigDecimal("100.00"))
                                    .build())},
                    new Object[]{"T03: [BC] Post without products", BlogPost.builder()
                            .id(UUID.randomUUID())
                            .title("Minimal Post")
                            .slug("minimal-post")
                            .content("Content")
                            .active(true)
                            .build(), null}
            );
        }
    }

    @Nested
    @DisplayName("BlogMapper - toResponse(BlogComment, String, String, String) Tests")
    class ToCommentResponseTests {

        @Test
        void toResponse_NullComment_ReturnsNull() {
            BlogCommentResponse result = mapper.toResponse(null, "User", "url", "Post Title");
            assertNull(result);
        }

        @Test
        void toResponse_CompleteComment_MapsAllFields() {
            UUID commentId = UUID.randomUUID();
            UUID postId = UUID.randomUUID();
            UUID userId = UUID.randomUUID();
            LocalDateTime now = LocalDateTime.now();

            BlogComment comment = BlogComment.builder()
                    .id(commentId)
                    .postId(postId)
                    .userId(userId)
                    .content("Great article!")
                    .status("APPROVED")
                    .createdAt(now)
                    .reply("Thank you!")
                    .repliedAt(now.plusHours(1))
                    .build();

            BlogCommentResponse result = mapper.toResponse(comment, "John Doe", "https://example.com/photo.jpg", "Post Title");

            assertNotNull(result);
            assertEquals(commentId, result.getId());
            assertEquals(postId, result.getPostId());
            assertEquals("Post Title", result.getPostTitle());
            assertEquals(userId, result.getUserId());
            assertEquals("John Doe", result.getUserName());
            assertEquals("https://example.com/photo.jpg", result.getUserPhotoUrl());
            assertEquals("Great article!", result.getContent());
            assertEquals("APPROVED", result.getStatus());
            assertEquals("Thank you!", result.getReply());
            assertNotNull(result.getRepliedAt());
        }

        @Test
        void toResponse_CommentWithoutReply_MapsCorrectly() {
            BlogComment comment = BlogComment.builder()
                    .id(UUID.randomUUID())
                    .postId(UUID.randomUUID())
                    .userId(UUID.randomUUID())
                    .content("Nice post!")
                    .status("PENDING")
                    .createdAt(LocalDateTime.now())
                    .reply(null)
                    .repliedAt(null)
                    .build();

            BlogCommentResponse result = mapper.toResponse(comment, "Jane", null, "Original Post");

            assertNotNull(result);
            assertEquals("Nice post!", result.getContent());
            assertEquals("PENDING", result.getStatus());
            assertNull(result.getReply());
            assertNull(result.getRepliedAt());
            assertEquals("Jane", result.getUserName());
            assertNull(result.getUserPhotoUrl());
        }

        @Test
        void toResponse_RejectedComment_MapsStatus() {
            BlogComment comment = BlogComment.builder()
                    .id(UUID.randomUUID())
                    .postId(UUID.randomUUID())
                    .userId(UUID.randomUUID())
                    .content("Spam comment")
                    .status("REJECTED")
                    .createdAt(LocalDateTime.now())
                    .build();

            BlogCommentResponse result = mapper.toResponse(comment, "Spammer", null, "Post");

            assertNotNull(result);
            assertEquals("REJECTED", result.getStatus());
        }

        @ParameterizedTest
        @MethodSource("provideCommentScenarios")
        void toResponse_CommentScenarios(String description, BlogComment comment, String userName, String userPhotoUrl, String postTitle) {
            BlogCommentResponse result = mapper.toResponse(comment, userName, userPhotoUrl, postTitle);

            if (comment == null) {
                assertNull(result);
            } else {
                assertNotNull(result);
                assertEquals(comment.getId(), result.getId());
            }
        }

        static Stream<Object[]> provideCommentScenarios() {
            return Stream.of(
                    new Object[]{"T01: [CF] Null comment", null, "User", "url", "Post"},
                    new Object[]{"T02: [CF] Full comment", BlogComment.builder()
                            .id(UUID.randomUUID())
                            .postId(UUID.randomUUID())
                            .userId(UUID.randomUUID())
                            .content("Great!")
                            .status("APPROVED")
                            .createdAt(LocalDateTime.now())
                            .reply("Thanks!")
                            .repliedAt(LocalDateTime.now())
                            .build(), "Author", "https://example.com/photo.jpg", "Post Title"},
                    new Object[]{"T03: [BC] Minimal comment", BlogComment.builder()
                            .id(UUID.randomUUID())
                            .postId(UUID.randomUUID())
                            .userId(UUID.randomUUID())
                            .content("Hello")
                            .status("PENDING")
                            .createdAt(LocalDateTime.now())
                            .build(), "User", null, "Post"}
            );
        }
    }
}