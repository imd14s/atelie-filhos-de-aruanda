package com.atelie.ecommerce.domain.catalog.model;


import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProductMedia {
    private String mediaUrl;
    private String type; // IMAGE, VIDEO
    private boolean isMain;
}
