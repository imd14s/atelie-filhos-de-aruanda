package com.atelie.ecommerce.api.admin;

import com.atelie.ecommerce.api.admin.dto.FeatureFlagRequest;
import com.atelie.ecommerce.api.admin.dto.FeatureFlagResponse;
import com.atelie.ecommerce.infrastructure.persistence.feature.FeatureFlagEntity;
import com.atelie.ecommerce.infrastructure.persistence.feature.JpaFeatureFlagRepository;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/features")
public class AdminFeatureFlagController {

    private final JpaFeatureFlagRepository repository;

    public AdminFeatureFlagController(JpaFeatureFlagRepository repository) {
        this.repository = repository;
    }

    @GetMapping
    public List<FeatureFlagResponse> list() {
        return repository.findAll().stream().map(FeatureFlagResponse::fromEntity).toList();
    }

    @PostMapping
    public FeatureFlagResponse createOrUpdate(@RequestBody FeatureFlagRequest dto) {
        FeatureFlagEntity entity = repository.findByFlagKey(dto.getFlagKey())
                .map(existing -> {
                    existing.setEnabled(dto.isEnabled());
                    existing.setValueJson(dto.getValueJson());
                    return repository.save(existing);
                })
                .orElseGet(() -> {
                    FeatureFlagEntity newEntity = new FeatureFlagEntity();
                    newEntity.setFlagKey(dto.getFlagKey());
                    newEntity.setEnabled(dto.isEnabled());
                    newEntity.setValueJson(dto.getValueJson());
                    return repository.save(newEntity);
                });
        return FeatureFlagResponse.fromEntity(entity);
    }
}
