package com.atelie.ecommerce.domain.catalog.model;

public class ProductMedia {
    private String url;
    private String type; // IMAGE, VIDEO
    private boolean isMain;

    public ProductMedia() {}

    public ProductMedia(String url, String type, boolean isMain) {
        this.url = url;
        this.type = type;
        this.isMain = isMain;
    }

    public String getUrl() { return url; }
    public void setUrl(String url) { this.url = url; }
    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
    public boolean isMain() { return isMain; }
    public boolean getIsMain() { return isMain; }
    public void setIsMain(boolean isMain) { this.isMain = isMain; }

    public static ProductMediaBuilder builder() { return new ProductMediaBuilder(); }

    public static class ProductMediaBuilder {
        private String url;
        private String type;
        private boolean isMain;

        public ProductMediaBuilder url(String url) { this.url = url; return this; }
        public ProductMediaBuilder type(String type) { this.type = type; return this; }
        public ProductMediaBuilder isMain(boolean isMain) { this.isMain = isMain; return this; }

        public ProductMedia build() {
            return new ProductMedia(url, type, isMain);
        }
    }
}
