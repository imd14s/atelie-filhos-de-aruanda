package com.atelie.ecommerce.application.dto.blog;

import jakarta.validation.constraints.NotBlank;

public class BlogCommentReplyRequest {

	@NotBlank(message = "A resposta não pode estar vazia.")
	private String reply;

	public BlogCommentReplyRequest() {
	}

	public BlogCommentReplyRequest(String reply) {
		this.reply = reply;
	}

	public String getReply() {
		return reply;
	}

	public void setReply(String reply) {
		this.reply = reply;
	}

	public static BlogCommentReplyRequestBuilder builder() {
		return new BlogCommentReplyRequestBuilder();
	}

	public static class BlogCommentReplyRequestBuilder {
		private String reply;

		public BlogCommentReplyRequestBuilder reply(String reply) {
			this.reply = reply;
			return this;
		}

		public BlogCommentReplyRequest build() {
			return new BlogCommentReplyRequest(reply);
		}
	}
}
