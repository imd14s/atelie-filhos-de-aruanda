package com.atelie.ecommerce.application.dto.blog;

public class BlogCommentStatusUpdateRequest {
	private String status; // PENDING, APPROVED, REJECTED

	public BlogCommentStatusUpdateRequest() {
	}

	public BlogCommentStatusUpdateRequest(String status) {
		this.status = status;
	}

	public String getStatus() {
		return status;
	}

	public void setStatus(String status) {
		this.status = status;
	}

	public static BlogCommentStatusUpdateRequestBuilder builder() {
		return new BlogCommentStatusUpdateRequestBuilder();
	}

	public static class BlogCommentStatusUpdateRequestBuilder {
		private String status;

		public BlogCommentStatusUpdateRequestBuilder status(String status) {
			this.status = status;
			return this;
		}

		public BlogCommentStatusUpdateRequest build() {
			return new BlogCommentStatusUpdateRequest(status);
		}
	}
}
