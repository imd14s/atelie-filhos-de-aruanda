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

class BlogCommentDDTTest {

    @Nested
    @DisplayName("Criação e Estados de Comentário")
    class CommentLifecycle {

        @ParameterizedTest
        @MethodSource("provideStatusScenarios")
        @DisplayName("[CF] {0}")
        void commentStatusTests(CommentScenario scenario) {
            BlogComment comment = BlogComment.builder()
                    .id(scenario.id())
                    .postId(scenario.postId())
                    .userId(scenario.userId())
                    .content(scenario.content())
                    .status(scenario.status())
                    .createdAt(scenario.createdAt())
                    .build();

            assertEquals(scenario.status(), comment.getStatus());
            assertEquals(scenario.content(), comment.getContent());
        }

        static Stream<CommentScenario> provideStatusScenarios() {
            LocalDateTime now = LocalDateTime.now();
            UUID postId = UUID.randomUUID();
            UUID userId = UUID.randomUUID();
            return Stream.of(
                    new CommentScenario("T01: Comentário pendente", UUID.randomUUID(), postId, userId, "Ótimo post!", "PENDING", now),
                    new CommentScenario("T02: Comentário aprovado", UUID.randomUUID(), postId, userId, "Muito bom!", "APPROVED", now),
                    new CommentScenario("T03: Comentário rejeitado", UUID.randomUUID(), postId, userId, "Conteúdo impróprio", "REJECTED", now)
            );
        }

        record CommentScenario(String description, UUID id, UUID postId, UUID userId, String content, String status, LocalDateTime createdAt) {}
    }

    @Nested
    @DisplayName("Respostas (Replies)")
    class ReplyTests {

        @Test
        @DisplayName("[CF] T04: Adicionar resposta ao comentário")
        void addReply() {
            LocalDateTime now = LocalDateTime.now();
            BlogComment comment = BlogComment.builder()
                    .content("Pergunta?")
                    .build();

            comment.setReply("Resposta!");
            comment.setRepliedAt(now);

            assertEquals("Resposta!", comment.getReply());
            assertEquals(now, comment.getRepliedAt());
        }
    }

    @Nested
    @DisplayName("Segurança - XSS e Content Injection")
    class SecurityValidation {

        @ParameterizedTest
        @MethodSource("provideSecurityScenarios")
        @DisplayName("[SI] {0}")
        void securityTests(SecurityScenario scenario) {
            BlogComment comment = BlogComment.builder()
                    .content(scenario.value())
                    .reply(scenario.value())
                    .build();

            assertEquals(scenario.value(), comment.getContent());
            assertEquals(scenario.value(), comment.getReply());
        }

        static Stream<SecurityScenario> provideSecurityScenarios() {
            return Stream.of(
                    new SecurityScenario("T05: XSS script tag", "<script>alert('hack')</script>"),
                    new SecurityScenario("T06: HTML Injection", "<div style='color:red'>texto</div>"),
                    new SecurityScenario("T07: SQLi character", "'--"),
                    new SecurityScenario("T08: Unicode malicioso", "\u0000\u0001")
            );
        }

        record SecurityScenario(String description, String value) {}
    }

    @Nested
    @DisplayName("Boundary Cases")
    class BoundaryTests {

        @ParameterizedTest
        @MethodSource("provideBoundaryScenarios")
        @DisplayName("[BC] {0}")
        void boundaryTests(BoundaryScenario scenario) {
            BlogComment comment = BlogComment.builder()
                    .content(scenario.content())
                    .build();

            assertEquals(scenario.content(), comment.getContent());
        }

        static Stream<BoundaryScenario> provideBoundaryScenarios() {
            return Stream.of(
                    new BoundaryScenario("T09: Conteúdo vazio", ""),
                    new BoundaryScenario("T10: Conteúdo muito longo", "a".repeat(2000)),
                    new BoundaryScenario("T11: Conteúdo nulo", null)
            );
        }

        record BoundaryScenario(String description, String content) {}
    }
}
