package com.atelie.ecommerce.application.dto.catalog.product;

import com.fasterxml.jackson.annotation.JsonProperty;

public class ProductMediaResponse {
	@JsonProperty("url")
	private String mediaUrl;
	private String type; // IMAGE ou VIDEO

	@JsonProperty("isMain")
	private Boolean isMain;

	public ProductMediaResponse() {}

	public ProductMediaResponse(String mediaUrl, String type, Boolean isMain) {
		this.mediaUrl = mediaUrl;
		this.type = type;
		this.isMain = isMain;
	}

	public String getMediaUrl() { return mediaUrl; }
	public void setMediaUrl(String mediaUrl) { this.mediaUrl = mediaUrl; }
	public String getType() { return type; }
	public void setType(String type) { this.type = type; }
	public Boolean getIsMain() { return isMain; }
	public void setIsMain(Boolean isMain) { this.isMain = isMain; }

	public static ProductMediaResponseBuilder builder() {
		return new ProductMediaResponseBuilder();
	}

	public static class ProductMediaResponseBuilder {
		private String mediaUrl;
		private String type;
		private Boolean isMain;

		public ProductMediaResponseBuilder mediaUrl(String mediaUrl) { this.mediaUrl = mediaUrl; return this; }
		public ProductMediaResponseBuilder type(String type) { this.type = type; return this; }
		public ProductMediaResponseBuilder isMain(Boolean isMain) { this.isMain = isMain; return this; }

		public ProductMediaResponse build() {
			return new ProductMediaResponse(mediaUrl, type, isMain);
		}
	}
}
