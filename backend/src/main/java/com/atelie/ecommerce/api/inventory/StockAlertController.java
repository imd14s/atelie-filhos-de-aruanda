package com.atelie.ecommerce.api.inventory;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.atelie.ecommerce.application.dto.inventory.StockAlertConfigRequest;
import com.atelie.ecommerce.application.dto.inventory.StockAlertConfigResponse;
import com.atelie.ecommerce.application.service.inventory.StockAlertService;



@RestController
@RequestMapping("/api/admin/stock-alerts")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class StockAlertController {

    private final StockAlertService stockAlertService;

    @GetMapping("/config")
    public ResponseEntity<StockAlertConfigResponse> getConfig() {
        return ResponseEntity.ok(stockAlertService.getConfig());
    }

    @PutMapping("/config")
    public ResponseEntity<StockAlertConfigResponse> updateConfig(
            @Valid @RequestBody StockAlertConfigRequest request) {
        return ResponseEntity.ok(stockAlertService.updateConfig(request));
    }

    @PostMapping("/test")
    public ResponseEntity<Void> testAlert() {
        boolean success = stockAlertService.testAlert();
        return success ? ResponseEntity.ok().build() : ResponseEntity.badRequest().build();
    }
}
