package com.atelie.ecommerce.application.service.inventory;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import com.atelie.ecommerce.application.dto.inventory.StockAlertConfigRequest;
import com.atelie.ecommerce.application.dto.inventory.StockAlertConfigResponse;
import com.atelie.ecommerce.domain.inventory.StockAlertConfig;
import com.atelie.ecommerce.infrastructure.tenant.TenantContext;

import java.time.LocalDateTime;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
@RequiredArgsConstructor
public class StockAlertService {

    private final InventoryService inventoryService;

    private final ConcurrentHashMap<UUID, StockAlertConfig> configStore = new ConcurrentHashMap<>();

    public StockAlertConfigResponse getConfig() {
        UUID tenantId = getCurrentTenantId();
        StockAlertConfig config = configStore.getOrDefault(tenantId, StockAlertConfig.createDefault(tenantId));
        return toResponse(config);
    }

    public StockAlertConfigResponse updateConfig(StockAlertConfigRequest request) {
        UUID tenantId = getCurrentTenantId();
        
        StockAlertConfig currentConfig = configStore.getOrDefault(tenantId, StockAlertConfig.createDefault(tenantId));
        
        StockAlertConfig updatedConfig = new StockAlertConfig(
            tenantId,
            request.threshold(),
            request.enabled(),
            request.emailNotification(),
            request.sendPushNotification() != null ? request.sendPushNotification() : false
        );
        
        configStore.put(tenantId, updatedConfig);
        return toResponse(updatedConfig);
    }

    public boolean testAlert() {
        UUID tenantId = getCurrentTenantId();
        StockAlertConfig config = configStore.get(tenantId);
        
        if (config == null || !config.enabled()) {
            return false;
        }

        return true;
    }

    public boolean isLowStock(int currentStock) {
        UUID tenantId = getCurrentTenantId();
        StockAlertConfig config = configStore.getOrDefault(tenantId, StockAlertConfig.createDefault(tenantId));
        return config.isLowStock(currentStock);
    }

    private StockAlertConfigResponse toResponse(StockAlertConfig config) {
        return new StockAlertConfigResponse(
            config.tenantId(),
            config.threshold(),
            config.enabled(),
            config.emailNotification(),
            config.sendPushNotification(),
            LocalDateTime.now().toString()
        );
    }

    private UUID getCurrentTenantId() {
        String tenantId = TenantContext.getTenant();
        if (tenantId == null || tenantId.isBlank()) {
            return UUID.fromString("00000000-0000-0000-0000-000000000001");
        }
        try {
            return UUID.fromString(tenantId);
        } catch (IllegalArgumentException e) {
            return UUID.fromString("00000000-0000-0000-0000-000000000001");
        }
    }
}