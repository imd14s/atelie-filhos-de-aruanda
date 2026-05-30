package com.atelie.ecommerce.application.dto.catalog.product;

import com.fasterxml.jackson.annotation.JsonProperty;

public class ProductMediaResponse {
	// ID do media_asset (mesma identidade que o upload retorna e que DELETE /media/{id}
	// consome). Pode ser null para URLs legadas sem registro em media_assets.
	@JsonProperty("id")
	private String id;

	@JsonProperty("url")
	private String mediaUrl;
	private String type; // IMAGE ou VIDEO

	@JsonProperty("isMain")
	private Boolean isMain;

	public ProductMediaResponse() {}

	public ProductMediaResponse(String id, String mediaUrl, String type, Boolean isMain) {
		this.id = id;
		this.mediaUrl = mediaUrl;
		this.type = type;
		this.isMain = isMain;
	}

	public String getId() { return id; }
	public void setId(String id) { this.id = id; }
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
		private String id;
		private String mediaUrl;
		private String type;
		private Boolean isMain;

		public ProductMediaResponseBuilder id(String id) { this.id = id; return this; }
		public ProductMediaResponseBuilder mediaUrl(String mediaUrl) { this.mediaUrl = mediaUrl; return this; }
		public ProductMediaResponseBuilder type(String type) { this.type = type; return this; }
		public ProductMediaResponseBuilder isMain(Boolean isMain) { this.isMain = isMain; return this; }

		public ProductMediaResponse build() {
			return new ProductMediaResponse(id, mediaUrl, type, isMain);
		}
	}
}
