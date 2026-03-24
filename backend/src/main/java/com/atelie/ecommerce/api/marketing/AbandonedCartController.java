package com.atelie.ecommerce.api.marketing;

import com.atelie.ecommerce.application.service.marketing.AbandonedCartService;
import com.atelie.ecommerce.domain.marketing.model.AbandonedCartConfig;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/marketing/abandoned-carts")
@RequiredArgsConstructor
public class AbandonedCartController {

    private final AbandonedCartService abandonedCartService;

    @GetMapping
    public ResponseEntity<AbandonedCartConfig> getConfig() {
        return ResponseEntity.ok(abandonedCartService.getConfig());
    }

    @PutMapping
    public ResponseEntity<AbandonedCartConfig> updateConfig(@RequestBody AbandonedCartConfig config) {
        return ResponseEntity.ok(abandonedCartService.updateConfig(config));
    }
}
