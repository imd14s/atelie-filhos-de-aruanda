package com.atelie.ecommerce.application.dto.shipping;

import java.util.List;

public record MelhorEnvioSearchResponse(List<MelhorEnvioOrderSummary> data, int total) {
    public record MelhorEnvioOrderSummary(String id, String protocol, String status, String tracking,
                                           String createdAt, String paidAt, String generatedAt) {
    }
}
