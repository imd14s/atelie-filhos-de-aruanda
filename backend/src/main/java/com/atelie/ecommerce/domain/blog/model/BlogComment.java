package com.atelie.ecommerce.domain.blog.model;

import java.time.LocalDateTime;
import java.util.UUID;

/** Entidade de domínio para Comentários de Posts do Blog. */
public class BlogComment {
    private UUID id;
    private UUID postId;
    private UUID userId;
    private String content;
    private String status; // PENDING, APPROVED, REJECTED
    private LocalDateTime createdAt;
    private String reply;
    private LocalDateTime repliedAt;

    public BlogComment() {}

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public UUID getPostId() { return postId; }
    public void setPostId(UUID postId) { this.postId = postId; }
    public UUID getUserId() { return userId; }
    public void setUserId(UUID userId) { this.userId = userId; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public String getReply() { return reply; }
    public void setReply(String reply) { this.reply = reply; }
    public LocalDateTime getRepliedAt() { return repliedAt; }
    public void setRepliedAt(LocalDateTime repliedAt) { this.repliedAt = repliedAt; }

    public static BlogCommentBuilder builder() { return new BlogCommentBuilder(); }

    public static class BlogCommentBuilder {
        private UUID id;
        private UUID postId;
        private UUID userId;
        private String content;
        private String status;
        private LocalDateTime createdAt;
        private String reply;
        private LocalDateTime repliedAt;

        public BlogCommentBuilder id(UUID id) { this.id = id; return this; }
        public BlogCommentBuilder postId(UUID postId) { this.postId = postId; return this; }
        public BlogCommentBuilder userId(UUID userId) { this.userId = userId; return this; }
        public BlogCommentBuilder content(String content) { this.content = content; return this; }
        public BlogCommentBuilder status(String status) { this.status = status; return this; }
        public BlogCommentBuilder createdAt(LocalDateTime createdAt) { this.createdAt = createdAt; return this; }
        public BlogCommentBuilder reply(String reply) { this.reply = reply; return this; }
        public BlogCommentBuilder repliedAt(LocalDateTime repliedAt) { this.repliedAt = repliedAt; return this; }

        public BlogComment build() {
            BlogComment comment = new BlogComment();
            comment.setId(id);
            comment.setPostId(postId);
            comment.setUserId(userId);
            comment.setContent(content);
            comment.setStatus(status);
            comment.setCreatedAt(createdAt);
            comment.setReply(reply);
            comment.setRepliedAt(repliedAt);
            return comment;
        }
    }
}
