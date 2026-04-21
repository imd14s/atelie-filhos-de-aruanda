package com.atelie.ecommerce.api.marketing;

import com.atelie.ecommerce.application.dto.marketing.AbandonedCartConfigResponse;
import com.atelie.ecommerce.application.dto.marketing.AbandonedCartRequest;
import com.atelie.ecommerce.application.service.marketing.AbandonedCartService;
import com.atelie.ecommerce.domain.marketing.model.AbandonedCartConfig;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;




/**
 * Controller para gestão de configurações de recuperação de carrinho abandonado.
 */
@RestController
@RequestMapping("/api/marketing/abandoned-carts")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN') or hasRole('EMPLOYEE')")
public class AbandonedCartController {

    private final AbandonedCartService abandonedCartService;

    @GetMapping
    public AbandonedCartConfigResponse getConfig() {
        return AbandonedCartConfigResponse.fromDomain(abandonedCartService.getConfig());
    }

    @PutMapping
    public AbandonedCartConfigResponse updateConfig(@Valid @RequestBody AbandonedCartRequest request) {
        AbandonedCartConfig config = AbandonedCartConfig.builder()
                .enabled(request.enabled())
                .build();
        return AbandonedCartConfigResponse.fromDomain(abandonedCartService.updateConfig(config));
    }
}
