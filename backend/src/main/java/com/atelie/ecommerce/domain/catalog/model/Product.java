package com.atelie.ecommerce.domain.catalog.model;

import lombok.Builder;
import lombok.Data;
import java.util.List;

@Data
@Builder
public class Product {
    private String id;
    private String name;
    private String description;
    private String price;
    private List<String> images;
}
