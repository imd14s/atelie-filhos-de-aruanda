package com.atelie.ecommerce.domain.blog.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.time.LocalDateTime;
import java.util.UUID;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class BlogPostDDTTest {

    @Nested
    @DisplayName("Criação de BlogPost")
    class CreateBlogPost {

        @ParameterizedTest
        @MethodSource("provideValidScenarios")
        @DisplayName("[CF] {0}")
        void createValidBlogPost(PostScenario scenario) {
            BlogPost post = BlogPost.builder()
                    .id(scenario.id())
                    .title(scenario.title())
                    .content(scenario.content())
                    .coverImageUrl(scenario.coverImageUrl())
                    .videoUrl(scenario.videoUrl())
                    .categoryId(scenario.categoryId())
                    .productId(scenario.productId())
                    .active(scenario.active())
                    .createdAt(scenario.createdAt())
                    .updatedAt(scenario.updatedAt())
                    .build();

            assertEquals(scenario.id(), post.getId());
            assertEquals(scenario.title(), post.getTitle());
            assertEquals(scenario.content(), post.getContent());
            assertEquals(scenario.coverImageUrl(), post.getCoverImageUrl());
            assertEquals(scenario.videoUrl(), post.getVideoUrl());
            assertEquals(scenario.categoryId(), post.getCategoryId());
            assertEquals(scenario.productId(), post.getProductId());
            assertEquals(scenario.active(), post.getActive());
            assertEquals(scenario.createdAt(), post.getCreatedAt());
            assertEquals(scenario.updatedAt(), post.getUpdatedAt());
        }

        static Stream<PostScenario> provideValidScenarios() {
            LocalDateTime now = LocalDateTime.now();
            UUID catId = UUID.randomUUID();
            return Stream.of(
                    new PostScenario("T01: Post completo ativo",
                            UUID.randomUUID(), "Título do Post", "Conteúdo rico em HTML",
                            "https://cdn.com/img.jpg", "https://youtube.com/v123", catId,
                            UUID.randomUUID(), true, now, now),

                    new PostScenario("T02: Post apenas com título e conteúdo",
                            UUID.randomUUID(), "Apenas Título", "Conteúdo básico",
                            null, null, catId, null, true, now, now),

                    new PostScenario("T03: Post inativo",
                            UUID.randomUUID(), "Post Rascunho", "Ainda escrevendo...",
                            null, null, catId, null, false, now, now)
            );
        }

        record PostScenario(String description, UUID id, String title, String content,
                             String coverImageUrl, String videoUrl, UUID categoryId,
                             UUID productId, Boolean active, LocalDateTime createdAt,
                             LocalDateTime updatedAt) {}
    }

    @Nested
    @DisplayName("Segurança - XSS e Injection")
    class SecurityValidation {

        @ParameterizedTest
        @MethodSource("provideSecurityScenarios")
        @DisplayName("[SI] {0}")
        void securityTests(SecurityScenario scenario) {
            BlogPost post = BlogPost.builder()
                    .title(scenario.value())
                    .content(scenario.value())
                    .coverImageUrl(scenario.value())
                    .videoUrl(scenario.value())
                    .build();

            assertEquals(scenario.value(), post.getTitle());
            assertEquals(scenario.value(), post.getContent());
            assertEquals(scenario.value(), post.getCoverImageUrl());
            assertEquals(scenario.value(), post.getVideoUrl());
        }

        static Stream<SecurityScenario> provideSecurityScenarios() {
            return Stream.of(
                    new SecurityScenario("T04: XSS script tag no título/conteúdo", "<script>alert('xss')</script>"),
                    new SecurityScenario("T05: XSS img onerror", "<img src=x onerror=alert(1)>"),
                    new SecurityScenario("T06: SQL injection OR", "'; OR '1'='1"),
                    new SecurityScenario("T07: HTML entities", "&lt;script&gt;alert(1)&lt;/script&gt;"),
                    new SecurityScenario("T08: Path traversal", "../../../etc/passwd"),
                    new SecurityScenario("T09: JavaScript protocol", "javascript:alert(1)")
            );
        }

        record SecurityScenario(String description, String value) {}
    }

    @Nested
    @DisplayName("Edge Cases e Boundary Cases")
    class EdgeCases {

        @ParameterizedTest
        @MethodSource("provideBoundaryScenarios")
        @DisplayName("[BC] {0}")
        void boundaryTests(BoundaryScenario scenario) {
            BlogPost post = BlogPost.builder()
                    .title(scenario.title())
                    .content(scenario.content())
                    .build();

            assertEquals(scenario.title(), post.getTitle());
            assertEquals(scenario.content(), post.getContent());
        }

        static Stream<BoundaryScenario> provideBoundaryScenarios() {
            return Stream.of(
                    new BoundaryScenario("T10: Título vazio", "", "Conteúdo"),
                    new BoundaryScenario("T11: Conteúdo vazio", "Título", ""),
                    new BoundaryScenario("T12: Título muito longo", "x".repeat(500), "Conteúdo"),
                    new BoundaryScenario("T13: Conteúdo muito longo", "Título", "x".repeat(50000)),
                    new BoundaryScenario("T14: Título com emojis", "🚀 Novidades no blog! 🔥", "Conteúdo"),
                    new BoundaryScenario("T15: Título nulo", null, "Conteúdo")
            );
        }

        record BoundaryScenario(String description, String title, String content) {}

        @Test
        @DisplayName("[BC] T16: Todos os campos nulos")
        void allFieldsNull() {
            BlogPost post = BlogPost.builder().build();
            assertNull(post.getId());
            assertNull(post.getTitle());
            assertNull(post.getContent());
            assertNull(post.getActive());
        }
    }

    @Nested
    @DisplayName("Teste de Imutabilidade e Métodos Básicos")
    class BasicMethods {

        @Test
        @DisplayName("[CF] T17: Builder cria objetos independentes")
        void builderCreatesIndependentObjects() {
            BlogPost post1 = BlogPost.builder().title("Post A").build();
            BlogPost post2 = BlogPost.builder().title("Post B").build();
            assertNotEquals(post1.getTitle(), post2.getTitle());
        }

        @Test
        @DisplayName("[CF] T18: toString não lança exceção")
        void toStringWorks() {
            BlogPost post = BlogPost.builder().title("Test Blog").build();
            assertNotNull(post.toString());
            assertTrue(post.toString().contains("Test Blog"));
        }

        @Test
        @DisplayName("[CF] T19: equals e hashCode funcionam")
        void equalsAndHashCode() {
            UUID id = UUID.randomUUID();
            BlogPost post1 = BlogPost.builder().id(id).title("A").build();
            BlogPost post2 = BlogPost.builder().id(id).title("A").build();
            assertEquals(post1, post2);
            assertEquals(post1.hashCode(), post2.hashCode());
        }
    }
}
