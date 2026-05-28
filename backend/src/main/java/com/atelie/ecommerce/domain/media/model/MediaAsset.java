package com.atelie.ecommerce.domain.media.model;

import java.time.Instant;

public class MediaAsset {
    private Long assetId;
    private String storageKey;
    private String originalFilename;
    private String mimeType;
    private Long sizeBytes;
    private boolean isPublic;
    private String type; // IMAGE, VIDEO
    private Instant createdAt;

    public MediaAsset() {}

    public Long getId() { return assetId; }
    public Long getAssetId() { return assetId; }
    public void setId(Long id) { this.assetId = id; }
    public void setAssetId(Long assetId) { this.assetId = assetId; }
    public String getStorageKey() { return storageKey; }
    public void setStorageKey(String storageKey) { this.storageKey = storageKey; }
    public String getOriginalFilename() { return originalFilename; }
    public void setOriginalFilename(String originalFilename) { this.originalFilename = originalFilename; }
    public String getMimeType() { return mimeType; }
    public void setMimeType(String mimeType) { this.mimeType = mimeType; }
    public Long getSizeBytes() { return sizeBytes; }
    public void setSizeBytes(Long sizeBytes) { this.sizeBytes = sizeBytes; }
    public boolean isPublic() { return isPublic; }
    public boolean getIsPublic() { return isPublic; }
    public void setPublic(boolean isPublic) { this.isPublic = isPublic; }
    public void setIsPublic(boolean isPublic) { this.isPublic = isPublic; }
    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }

    public static MediaAssetBuilder builder() {
        return new MediaAssetBuilder();
    }

    public static class MediaAssetBuilder {
        private Long assetId;
        private String storageKey;
        private String originalFilename;
        private String mimeType;
        private Long sizeBytes;
        private boolean isPublic;
        private String type;
        private Instant createdAt;

        public MediaAssetBuilder id(Long id) { this.assetId = id; return this; }
        public MediaAssetBuilder assetId(Long assetId) { this.assetId = assetId; return this; }
        public MediaAssetBuilder storageKey(String storageKey) { this.storageKey = storageKey; return this; }
        public MediaAssetBuilder originalFilename(String originalFilename) { this.originalFilename = originalFilename; return this; }
        public MediaAssetBuilder mimeType(String mimeType) { this.mimeType = mimeType; return this; }
        public MediaAssetBuilder sizeBytes(Long sizeBytes) { this.sizeBytes = sizeBytes; return this; }
        public MediaAssetBuilder isPublic(boolean isPublic) { this.isPublic = isPublic; return this; }
        public MediaAssetBuilder type(String type) { this.type = type; return this; }
        public MediaAssetBuilder createdAt(Instant createdAt) { this.createdAt = createdAt; return this; }

        public MediaAsset build() {
            MediaAsset asset = new MediaAsset();
            asset.setAssetId(assetId);
            asset.setStorageKey(storageKey);
            asset.setOriginalFilename(originalFilename);
            asset.setMimeType(mimeType);
            asset.setSizeBytes(sizeBytes);
            asset.setIsPublic(isPublic);
            asset.setType(type);
            asset.setCreatedAt(createdAt);
            return asset;
        }
    }
	@Override
	public boolean equals(Object other) {
		if (this == other) return true;
		if (other == null || getClass() != other.getClass()) return false;
		MediaAsset that = (MediaAsset) other;
		return isPublic == that.isPublic &&
				java.util.Objects.equals(assetId, that.assetId) &&
				java.util.Objects.equals(storageKey, that.storageKey) &&
				java.util.Objects.equals(originalFilename, that.originalFilename) &&
				java.util.Objects.equals(mimeType, that.mimeType) &&
				java.util.Objects.equals(sizeBytes, that.sizeBytes) &&
				java.util.Objects.equals(type, that.type);
	}

	@Override
	public int hashCode() {
		return java.util.Objects.hash(assetId, storageKey, originalFilename, mimeType, sizeBytes, isPublic, type);
	}

	@Override
	public String toString() {
		return "MediaAsset{" +
				"assetId=" + assetId +
				", storageKey='" + storageKey + '\'' +
				", originalFilename='" + originalFilename + '\'' +
				", mimeType='" + mimeType + '\'' +
				", sizeBytes=" + sizeBytes +
				", isPublic=" + isPublic +
				", type='" + type + '\'' +
				", createdAt=" + createdAt +
				'}';
	}
}
