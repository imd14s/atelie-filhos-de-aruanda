package com.atelie.ecommerce.domain.marketing.dto;

import java.math.BigDecimal;

public record EmailContext(String name, String code, String resetLink, String orderId, String customerName,
		String productName, BigDecimal totalAmount, String trackingUrl, String reason, String subject,
		String customerMessage, String replyContent, String statusMessage, String checkoutLink, String userName,
		String articleTitle, String commentContent, String authorName, String rating, String productLink,
		BigDecimal discountPercentage, BigDecimal newPrice) {
	public static EmailContext forVerification(String name, String code) {
		return new EmailContext(name, code, null, null, null, null, null, null, null, null, null, null, null, null,
				null, null, null, null, null, null, null, null);
	}

	public static EmailContext forPasswordReset(String name, String resetLink) {
		return new EmailContext(name, null, resetLink, null, null, null, null, null, null, null, null, null, null, null,
				null, null, null, null, null, null, null, null);
	}

	public static EmailContext forOrderConfirmation(String orderId, String customerName, String productName,
			BigDecimal totalAmount) {
		return new EmailContext(null, null, null, orderId, customerName, productName, totalAmount, null, null, null,
				null, null, null, null, null, null, null, null, null, null, null, null);
	}

	public static EmailContext forOrderShipped(String orderId, String customerName, String trackingUrl) {
		return new EmailContext(null, null, null, orderId, customerName, null, null, trackingUrl, null, null, null,
				null, null, null, null, null, null, null, null, null, null, null);
	}

	public static EmailContext forPaymentRejected(String orderId, String customerName, String statusMessage,
			String checkoutLink) {
		return new EmailContext(null, null, null, orderId, customerName, null, null, null, null, null, null, null,
				statusMessage, checkoutLink, null, null, null, null, null, null, null, null);
	}

	public static EmailContext forCrmReply(String subject, String customerName, String customerMessage,
			String replyContent) {
		return new EmailContext(null, null, null, null, customerName, null, null, null, null, subject, customerMessage,
				replyContent, null, null, null, null, null, null, null, null, null, null);
	}

	public static EmailContext forBlogComment(String userName, String articleTitle, String commentContent,
			String replyContent, String articleLink) {
		return new EmailContext(null, null, null, null, null, null, null, null, null, null, null, replyContent, null,
				null, userName, articleTitle, commentContent, null, null, null, null, null);
	}

	public static EmailContext forStaffAlert(String orderId, String customerName, BigDecimal totalAmount,
			String reason) {
		return new EmailContext(null, null, null, orderId, customerName, null, totalAmount, null, reason, null, null,
				null, null, null, null, null, null, null, null, null, null, null);
	}

	public static EmailContext forProductReview(String productName, String customerName, String rating,
			String commentContent) {
		return new EmailContext(null, null, null, null, customerName, null, null, null, null, null, null, null, null,
				null, null, commentContent, null, rating, null, null, null, null);
	}

	public static EmailContext forPriceDrop(String customerName, String productName, BigDecimal discountPercentage,
			BigDecimal newPrice, String productLink) {
		return new EmailContext(null, null, null, null, customerName, productName, null, null, null, null, null, null,
				null, null, null, null, null, null, null, productLink, discountPercentage, newPrice);
	}

	public static EmailContext forNewsletter(String name) {
		return new EmailContext(name, null, null, null, null, null, null, null, null, null, null, null, null, null,
				null, null, null, null, null, null, null, null);
	}

	public static EmailContext forCommentModeration(String userName, String articleTitle, String commentContent,
			String status, String statusMessage) {
		return new EmailContext(null, null, null, null, null, null, null, null, null, null, null, null, statusMessage,
				null, userName, articleTitle, commentContent, null, null, status, null, null);
	}

	public static EmailContext forContactMessage(String customerName, String customerEmail, String subject,
	String customerMessage) {
	return new EmailContext(customerName, null, null, null, customerName, null, null, null, null, subject,
	customerMessage, null, null, null, null, null, null, null, null, null, null, null);
}

public static EmailContext empty() {
		return new EmailContext(null, null, null, null, null, null, null, null, null, null, null, null, null, null,
				null, null, null, null, null, null, null, null);
	}
}
