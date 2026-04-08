package com.atelie.ecommerce.api.admin;

import com.atelie.ecommerce.application.dto.admin.FeatureFlagRequest;
import com.atelie.ecommerce.application.dto.admin.FeatureFlagResponse;
import com.atelie.ecommerce.application.service.feature.FeatureFlagService;
import com.atelie.ecommerce.domain.feature.model.FeatureFlag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;

@RestController
@RequestMapping("/api/admin/features")
@PreAuthorize("hasRole('ADMIN')")
public class AdminFeatureFlagController {

    private final FeatureFlagService featureFlagService;

    public AdminFeatureFlagController(FeatureFlagService featureFlagService) {
        this.featureFlagService = featureFlagService;
    }

    @GetMapping
    public Page<FeatureFlagResponse> list(Pageable pageable) {
        return featureFlagService.listAll(pageable).map(FeatureFlagResponse::fromModel);
    }

    @PostMapping
    public FeatureFlagResponse createOrUpdate(@Valid @RequestBody FeatureFlagRequest dto) {
        FeatureFlag flag = featureFlagService.createOrUpdate(dto.getFlagKey(), dto.isEnabled(), dto.getValueJson());
        return FeatureFlagResponse.fromModel(flag);
    }
}
