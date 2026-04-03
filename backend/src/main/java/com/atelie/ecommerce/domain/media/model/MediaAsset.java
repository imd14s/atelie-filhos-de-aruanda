package com.atelie.ecommerce.domain.media.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MediaAsset {
    private Long id;
    private String storageKey;
    private String originalFilename;
    private String mimeType;
    private Long sizeBytes;
    private boolean isPublic;
    private String type; // IMAGE, VIDEO
    private Instant createdAt;
}
