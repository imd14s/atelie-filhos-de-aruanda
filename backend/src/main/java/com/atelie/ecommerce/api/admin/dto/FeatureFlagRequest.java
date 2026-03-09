package com.atelie.ecommerce.api.admin.dto;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class FeatureFlagRequest {
    private String flagKey;
    private boolean enabled;
    private String valueJson;
}
