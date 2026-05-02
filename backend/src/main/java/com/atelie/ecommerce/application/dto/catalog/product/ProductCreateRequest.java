package com.atelie.ecommerce.application.dto.catalog.product;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import com.fasterxml.jackson.annotation.JsonProperty;

public class ProductCreateRequest {

	@NotBlank(message = "O título do produto é obrigatório.")
	@Size(max = 255, message = "O título não pode exceder 255 caracteres.")
	private String title;

	private String description;

	@NotNull(message = "O preço é obrigatório.")
	@PositiveOrZero(message = "O preço não pode ser negativo.")
	private BigDecimal price;

	@PositiveOrZero(message = "O preço original não pode ser negativo.")
	private BigDecimal originalPrice;

	@NotNull(message = "A categoria é obrigatória.")
	@JsonProperty("category")
	private UUID categoryId;

	@NotNull(message = "O peso é obrigatório.")
	@PositiveOrZero(message = "O peso não pode ser negativo.")
	private BigDecimal weight;

	@NotNull(message = "A altura é obrigatória.")
	@PositiveOrZero(message = "A altura não pode ser negativo.")
	private BigDecimal height;

	@NotNull(message = "A largura é obrigatória.")
	@PositiveOrZero(message = "A largura não pode ser negativa.")
	private BigDecimal width;

	@NotNull(message = "O comprimento é obrigatório.")
	@PositiveOrZero(message = "O comprimento não pode ser negativo.")
	private BigDecimal length;

	@NotNull(message = "O campo ativo é obrigatório.")
	private Boolean active;

	@Valid
	private List<VariantRequest> variants;

	private UUID parentVariantId;
	private Boolean alertEnabled;

	public ProductCreateRequest() {
	}

	public ProductCreateRequest(String title, String description, BigDecimal price, BigDecimal originalPrice,
			UUID categoryId, BigDecimal weight, BigDecimal height, BigDecimal width, BigDecimal length, Boolean active,
			List<VariantRequest> variants, UUID parentVariantId, Boolean alertEnabled) {
		this.title = title;
		this.description = description;
		this.price = price;
		this.originalPrice = originalPrice;
		this.categoryId = categoryId;
		this.weight = weight;
		this.height = height;
		this.width = width;
		this.length = length;
		this.active = active;
		this.variants = variants;
		this.parentVariantId = parentVariantId;
		this.alertEnabled = alertEnabled;
	}

	public String getTitle() {
		return title;
	}

	public void setTitle(String title) {
		this.title = title;
	}

	public String getDescription() {
		return description;
	}

	public void setDescription(String description) {
		this.description = description;
	}

	public BigDecimal getPrice() {
		return price;
	}

	public void setPrice(BigDecimal price) {
		this.price = price;
	}

	public BigDecimal getOriginalPrice() {
		return originalPrice;
	}

	public void setOriginalPrice(BigDecimal originalPrice) {
		this.originalPrice = originalPrice;
	}

	public UUID getCategoryId() {
		return categoryId;
	}

	public void setCategoryId(UUID categoryId) {
		this.categoryId = categoryId;
	}

	public BigDecimal getWeight() {
		return weight;
	}

	public void setWeight(BigDecimal weight) {
		this.weight = weight;
	}

	public BigDecimal getHeight() {
		return height;
	}

	public void setHeight(BigDecimal height) {
		this.height = height;
	}

	public BigDecimal getWidth() {
		return width;
	}

	public void setWidth(BigDecimal width) {
		this.width = width;
	}

	public BigDecimal getLength() {
		return length;
	}

	public void setLength(BigDecimal length) {
		this.length = length;
	}

	public Boolean getActive() {
		return active;
	}

	public void setActive(Boolean active) {
		this.active = active;
	}

	public List<VariantRequest> getVariants() {
		return variants;
	}

	public void setVariants(List<VariantRequest> variants) {
		this.variants = variants;
	}

	public UUID getParentVariantId() {
		return parentVariantId;
	}

	public void setParentVariantId(UUID parentVariantId) {
		this.parentVariantId = parentVariantId;
	}

	public Boolean getAlertEnabled() {
		return alertEnabled;
	}

	public void setAlertEnabled(Boolean alertEnabled) {
		this.alertEnabled = alertEnabled;
	}

	public static ProductCreateRequestBuilder builder() {
		return new ProductCreateRequestBuilder();
	}

	public static class ProductCreateRequestBuilder {
		private String title;
		private String description;
		private BigDecimal price;
		private BigDecimal originalPrice;
		private UUID categoryId;
		private BigDecimal weight;
		private BigDecimal height;
		private BigDecimal width;
		private BigDecimal length;
		private Boolean active;
		private List<VariantRequest> variants;
		private UUID parentVariantId;
		private Boolean alertEnabled;

		public ProductCreateRequestBuilder title(String title) {
			this.title = title;
			return this;
		}

		public ProductCreateRequestBuilder description(String description) {
			this.description = description;
			return this;
		}

		public ProductCreateRequestBuilder price(BigDecimal price) {
			this.price = price;
			return this;
		}

		public ProductCreateRequestBuilder originalPrice(BigDecimal originalPrice) {
			this.originalPrice = originalPrice;
			return this;
		}

		public ProductCreateRequestBuilder categoryId(UUID categoryId) {
			this.categoryId = categoryId;
			return this;
		}

		public ProductCreateRequestBuilder weight(BigDecimal weight) {
			this.weight = weight;
			return this;
		}

		public ProductCreateRequestBuilder height(BigDecimal height) {
			this.height = height;
			return this;
		}

		public ProductCreateRequestBuilder width(BigDecimal width) {
			this.width = width;
			return this;
		}

		public ProductCreateRequestBuilder length(BigDecimal length) {
			this.length = length;
			return this;
		}

		public ProductCreateRequestBuilder active(Boolean active) {
			this.active = active;
			return this;
		}

		public ProductCreateRequestBuilder variants(List<VariantRequest> variants) {
			this.variants = variants;
			return this;
		}

		public ProductCreateRequestBuilder parentVariantId(UUID parentVariantId) {
			this.parentVariantId = parentVariantId;
			return this;
		}

		public ProductCreateRequestBuilder alertEnabled(Boolean alertEnabled) {
			this.alertEnabled = alertEnabled;
			return this;
		}

		public ProductCreateRequest build() {
			return new ProductCreateRequest(title, description, price, originalPrice, categoryId, weight, height,
					width, length, active, variants, parentVariantId, alertEnabled);
		}
	}

	public static class MediaItem {
		@JsonProperty("url")
		private String url;
		private String type;
		private Boolean isMain;

		public MediaItem() {
		}

		public MediaItem(String url, String type, Boolean isMain) {
			this.url = url;
			this.type = type;
			this.isMain = isMain;
		}

		public String getUrl() {
			return url;
		}

		public void setUrl(String url) {
			this.url = url;
		}

		public String getType() {
			return type;
		}

		public void setType(String type) {
			this.type = type;
		}

		public Boolean getIsMain() {
			return isMain != null && isMain;
		}

		public void setIsMain(Boolean isMain) {
			this.isMain = isMain;
		}

		public static MediaItemBuilder builder() {
			return new MediaItemBuilder();
		}

		public static class MediaItemBuilder {
			private String url;
			private String type;
			private Boolean isMain;

			public MediaItemBuilder url(String url) {
				this.url = url;
				return this;
			}

			public MediaItemBuilder type(String type) {
				this.type = type;
				return this;
			}

			public MediaItemBuilder isMain(Boolean isMain) {
				this.isMain = isMain;
				return this;
			}

			public MediaItem build() {
				return new MediaItem(url, type, isMain);
			}
		}
	}

	public static class VariantRequest {
		@JsonProperty("sku")
		private String sku;

		@NotBlank(message = "O título da variante é obrigatório.")
		@Size(max = 255, message = "O título da variante não pode exceder 255 caracteres.")
		private String title;

		private String description;

		@NotNull(message = "O preço da variante é obrigatório.")
		@PositiveOrZero(message = "O preço da variante não pode ser negativo.")
		private BigDecimal price;

		@PositiveOrZero(message = "O preço original da variante não pode ser negativo.")
		private BigDecimal originalPrice;

		@NotNull(message = "O estoque da variante é obrigatório.")
		@PositiveOrZero(message = "O estoque não pode ser negativo.")
		private Integer stock;

		@NotNull(message = "O peso da variante é obrigatório.")
		@PositiveOrZero(message = "O peso da variante não pode ser negativo.")
		private BigDecimal weight;

		@NotNull(message = "A altura da variante é obrigatória.")
		@PositiveOrZero(message = "A altura da variante não pode ser negativa.")
		private BigDecimal height;

		@NotNull(message = "A largura da variante é obrigatória.")
		@PositiveOrZero(message = "A largura da variante não pode ser negativa.")
		private BigDecimal width;

		@NotNull(message = "O comprimento da variante é obrigatório.")
		@PositiveOrZero(message = "O comprimento da variante não pode ser negativo.")
		private BigDecimal length;

		private String color;
		private String size;
		private String imageUrl;
		private List<MediaItem> media;
		private Boolean isMain;

		public VariantRequest() {
		}

		public VariantRequest(String sku, String title, String description, BigDecimal price, BigDecimal originalPrice,
				Integer stock, BigDecimal weight, BigDecimal height, BigDecimal width, BigDecimal length, String color,
				String size, String imageUrl, List<MediaItem> media, Boolean isMain) {
			this.sku = sku;
			this.title = title;
			this.description = description;
			this.price = price;
			this.originalPrice = originalPrice;
			this.stock = stock;
			this.weight = weight;
			this.height = height;
			this.width = width;
			this.length = length;
			this.color = color;
			this.size = size;
			this.imageUrl = imageUrl;
			this.media = media;
			this.isMain = isMain;
		}

		public String getSku() {
			return sku;
		}

		public void setSku(String sku) {
			this.sku = sku;
		}

		public String getTitle() {
			return title;
		}

		public void setTitle(String title) {
			this.title = title;
		}

		public String getDescription() {
			return description;
		}

		public void setDescription(String description) {
			this.description = description;
		}

		public BigDecimal getPrice() {
			return price;
		}

		public void setPrice(BigDecimal price) {
			this.price = price;
		}

		public BigDecimal getOriginalPrice() {
			return originalPrice;
		}

		public void setOriginalPrice(BigDecimal originalPrice) {
			this.originalPrice = originalPrice;
		}

		public Integer getStock() {
			return stock;
		}

		public void setStock(Integer stock) {
			this.stock = stock;
		}

		public BigDecimal getWeight() {
			return weight;
		}

		public void setWeight(BigDecimal weight) {
			this.weight = weight;
		}

		public BigDecimal getHeight() {
			return height;
		}

		public void setHeight(BigDecimal height) {
			this.height = height;
		}

		public BigDecimal getWidth() {
			return width;
		}

		public void setWidth(BigDecimal width) {
			this.width = width;
		}

		public BigDecimal getLength() {
			return length;
		}

		public void setLength(BigDecimal length) {
			this.length = length;
		}

		public String getColor() {
			return color;
		}

		public void setColor(String color) {
			this.color = color;
		}

		public String getSize() {
			return size;
		}

		public void setSize(String size) {
			this.size = size;
		}

		public String getImageUrl() {
			return imageUrl;
		}

		public void setImageUrl(String imageUrl) {
			this.imageUrl = imageUrl;
		}

		public List<MediaItem> getMedia() {
			return media;
		}

		public void setMedia(List<MediaItem> media) {
			this.media = media;
		}

		public Boolean getIsMain() {
			return isMain;
		}

		public void setIsMain(Boolean isMain) {
			this.isMain = isMain;
		}

		public UUID getId() {
			return null;
		}

		public static VariantRequestBuilder builder() {
			return new VariantRequestBuilder();
		}

		public static class VariantRequestBuilder {
			private String sku;
			private String title;
			private String description;
			private BigDecimal price;
			private BigDecimal originalPrice;
			private Integer stock;
			private BigDecimal weight;
			private BigDecimal height;
			private BigDecimal width;
			private BigDecimal length;
			private String color;
			private String size;
			private String imageUrl;
			private List<MediaItem> media;
			private Boolean isMain;

			public VariantRequestBuilder sku(String sku) {
				this.sku = sku;
				return this;
			}

			public VariantRequestBuilder title(String title) {
				this.title = title;
				return this;
			}

			public VariantRequestBuilder description(String description) {
				this.description = description;
				return this;
			}

			public VariantRequestBuilder price(BigDecimal price) {
				this.price = price;
				return this;
			}

			public VariantRequestBuilder originalPrice(BigDecimal originalPrice) {
				this.originalPrice = originalPrice;
				return this;
			}

			public VariantRequestBuilder stock(Integer stock) {
				this.stock = stock;
				return this;
			}

			public VariantRequestBuilder weight(BigDecimal weight) {
				this.weight = weight;
				return this;
			}

			public VariantRequestBuilder height(BigDecimal height) {
				this.height = height;
				return this;
			}

			public VariantRequestBuilder width(BigDecimal width) {
				this.width = width;
				return this;
			}

			public VariantRequestBuilder length(BigDecimal length) {
				this.length = length;
				return this;
			}

			public VariantRequestBuilder color(String color) {
				this.color = color;
				return this;
			}

			public VariantRequestBuilder size(String size) {
				this.size = size;
				return this;
			}

			public VariantRequestBuilder imageUrl(String imageUrl) {
				this.imageUrl = imageUrl;
				return this;
			}

			public VariantRequestBuilder media(List<MediaItem> media) {
				this.media = media;
				return this;
			}

			public VariantRequestBuilder isMain(Boolean isMain) {
				this.isMain = isMain;
				return this;
			}

			public VariantRequest build() {
				return new VariantRequest(sku, title, description, price, originalPrice, stock, weight, height,
						width, length, color, size, imageUrl, media, isMain);
			}
		}
	}
}