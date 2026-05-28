package com.atelie.ecommerce.application.dto.blog;

import java.util.UUID;

import jakarta.validation.constraints.NotBlank;

import com.atelie.ecommerce.application.validator.NoMaliciousContent;

public class BlogCommentRequest {
    private UUID postId;
    @NotBlank(message = "O conteúdo do comentário é obrigatório.")
    @NoMaliciousContent(message = "O comentário contém conteúdo não permitido.")
    private String content;

    public BlogCommentRequest() {}

    public UUID getPostId() { return postId; }
    public void setPostId(UUID postId) { this.postId = postId; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }

    public static BlogCommentRequestBuilder builder() { return new BlogCommentRequestBuilder(); }

    public static class BlogCommentRequestBuilder {
        private UUID postId;
        private String content;

        public BlogCommentRequestBuilder postId(UUID postId) { this.postId = postId; return this; }
        public BlogCommentRequestBuilder content(String content) { this.content = content; return this; }

        public BlogCommentRequest build() {
            BlogCommentRequest request = new BlogCommentRequest();
            request.setPostId(postId);
            request.setContent(content);
            return request;
        }
    }
}
