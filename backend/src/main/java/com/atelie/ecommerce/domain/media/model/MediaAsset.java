package com.atelie.ecommerce.domain.media.model;

import java.time.Instant;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MediaAsset {
 private Long assetId;

 public Long getId() {
  return assetId;
 }

 public void setId(Long id) {
  this.assetId = id;
 }
 	private String storageKey;
 	private String originalFilename;
 	private String mimeType;
 	private Long sizeBytes;
 	private boolean isPublic;
 	private String type; // IMAGE, VIDEO
 	private Instant createdAt;

 public static MediaAssetBuilder builder() {
  return new MediaAssetBuilder();
 }

 public static class MediaAssetBuilder {
  public MediaAssetBuilder id(Long id) {
   this.assetId = id;
   return this;
  }
 }
}
