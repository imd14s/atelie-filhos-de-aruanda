package com.atelie.ecommerce.application.dto.catalog.product;


import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProductMediaResponse {
    private String mediaUrl;
    private String type; // IMAGE ou VIDEO
    private boolean isMain;
}
