package com.atelie.ecommerce.domain.order.model;

import java.math.BigDecimal;

public class OrderItem {
    public OrderItem() {}
	private String id;
	private String productId;
	private String variantId;
	private String slug;
	private String productTitle;
	private String productImage;
	private String sku;
	private Integer quantity;
	private BigDecimal price;
	private BigDecimal discount;
	private String color;
	private String size;
	public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getProductId() { return productId; }
    public void setProductId(String productId) { this.productId = productId; }
    public String getVariantId() { return variantId; }
    public void setVariantId(String variantId) { this.variantId = variantId; }
    public String getSlug() { return slug; }
    public void setSlug(String slug) { this.slug = slug; }
    public String getProductTitle() { return productTitle; }
    public void setProductTitle(String productTitle) { this.productTitle = productTitle; }
    public String getProductName() { return getProductTitle(); }
    public void setProductName(String productName) { setProductTitle(productName); }
    public String getProductImage() { return productImage; }
    public void setProductImage(String productImage) { this.productImage = productImage; }
    public String getSku() { return sku; }
    public void setSku(String sku) { this.sku = sku; }
    public Integer getQuantity() { return quantity; }
    public void setQuantity(Integer quantity) { this.quantity = quantity; }
    public BigDecimal getPrice() { return price; }
    public void setPrice(BigDecimal price) { this.price = price; }
    public BigDecimal getDiscount() { return discount; }
	public void setDiscount(BigDecimal discount) { this.discount = discount; }
	public String getColor() { return color; }
	public void setColor(String color) { this.color = color; }
	public String getSize() { return size; }
	public void setSize(String size) { this.size = size; }

	public static OrderItemBuilder builder() { return new OrderItemBuilder(); }

    public static class OrderItemBuilder {
        private String id; private String productId; private String variantId; private String slug; private String productTitle; private String productImage; private String sku; 	private Integer quantity; private BigDecimal price; private BigDecimal discount; private String color; private String size;

        public OrderItemBuilder id(String id) { this.id = id; return this; }
        public OrderItemBuilder productId(String productId) { this.productId = productId; return this; }
        public OrderItemBuilder variantId(String variantId) { this.variantId = variantId; return this; }
        public OrderItemBuilder slug(String slug) { this.slug = slug; return this; }
        public OrderItemBuilder productTitle(String productTitle) { this.productTitle = productTitle; return this; }
        public OrderItemBuilder productName(String productName) { return productTitle(productName); }
        public OrderItemBuilder productImage(String productImage) { this.productImage = productImage; return this; }
        public OrderItemBuilder sku(String sku) { this.sku = sku; return this; }
        public OrderItemBuilder quantity(Integer quantity) { this.quantity = quantity; return this; }
        public OrderItemBuilder price(BigDecimal price) { this.price = price; return this; }
		public OrderItemBuilder discount(BigDecimal discount) { this.discount = discount; return this; }
		public OrderItemBuilder color(String color) { this.color = color; return this; }
		public OrderItemBuilder size(String size) { this.size = size; return this; }

		public OrderItem build() {
            OrderItem item = new OrderItem();
            item.setId(id);
            item.setProductId(productId);
            item.setVariantId(variantId);
            item.setSlug(slug);
            item.setProductTitle(productTitle);
            item.setProductImage(productImage);
            item.setSku(sku);
            item.setQuantity(quantity);
            item.setPrice(price);
			item.setDiscount(discount);
			item.setColor(color);
			item.setSize(size);
			return item;
        }
    }
}
