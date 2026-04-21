package com.atelie.ecommerce.api.admin;

import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.atelie.ecommerce.application.dto.admin.FeatureFlagRequest;
import com.atelie.ecommerce.application.dto.admin.FeatureFlagResponse;
import com.atelie.ecommerce.application.service.feature.FeatureFlagService;
import com.atelie.ecommerce.domain.feature.model.FeatureFlag;







@RestController
@RequestMapping("/api/admin/features")
@PreAuthorize("hasRole('ADMIN')")
public class AdminFeatureFlagController {

    private final FeatureFlagService featureFlagService;

    public AdminFeatureFlagController(FeatureFlagService featureFlagService) {
        this.featureFlagService = featureFlagService;
    }

    @GetMapping
    public Page<FeatureFlagResponse> listAll(Pageable pageable) {
        return featureFlagService.listAll(pageable).map(FeatureFlagResponse::fromModel);
    }

    @PostMapping
    public FeatureFlagResponse createOrUpdate(@Valid @RequestBody FeatureFlagRequest dto) {
        FeatureFlag flag = featureFlagService.createOrUpdate(dto.getFlagKey(), dto.isEnabled(), dto.getValueJson());
        return FeatureFlagResponse.fromModel(flag);
    }
}
