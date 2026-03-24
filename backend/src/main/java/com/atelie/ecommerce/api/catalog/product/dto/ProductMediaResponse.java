package com.atelie.ecommerce.api.catalog.product.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProductMediaResponse {
    private String url;
    private String type; // IMAGE ou VIDEO
    private boolean isMain;
}
