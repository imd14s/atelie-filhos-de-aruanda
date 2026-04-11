package com.atelie.ecommerce.application.service.creator.impl;

import com.atelie.ecommerce.domain.creator.exception.CreatorAlreadyExistsException;
import com.atelie.ecommerce.domain.creator.exception.CreatorInvalidStatusException;
import com.atelie.ecommerce.domain.creator.exception.CreatorNotFoundException;
import com.atelie.ecommerce.domain.creator.model.Creator;
import com.atelie.ecommerce.domain.creator.model.CreatorStatus;
import com.atelie.ecommerce.domain.creator.repository.CreatorRepository;
import com.atelie.ecommerce.application.service.creator.CreatorService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
public class CreatorServiceImpl implements CreatorService {

    private final CreatorRepository creatorRepository;

    public CreatorServiceImpl(CreatorRepository creatorRepository) {
        this.creatorRepository = creatorRepository;
    }

    @Override
    public Creator findById(UUID id) {
        return creatorRepository.findById(id)
                .orElseThrow(() -> new CreatorNotFoundException("Creator not found with id: " + id));
    }

    @Override
    public Creator findByUserId(UUID userId) {
        return creatorRepository.findByUserId(userId)
                .orElseThrow(() -> new CreatorNotFoundException("Creator not found for user: " + userId));
    }

    @Override
    @Transactional
    public Creator create(Creator creator) {
        if (creatorRepository.existsByUserId(creator.getUserId())) {
            throw new CreatorAlreadyExistsException("User already is a creator: " + creator.getUserId());
        }

        if (creator.getCode() == null || creator.getCode().isBlank()) {
            creator.setCode(Creator.generateCode(creator.getName()));
        }

        if (creatorRepository.existsByCode(creator.getCode())) {
            throw new CreatorAlreadyExistsException("Creator code already exists: " + creator.getCode());
        }

        if (creator.getCommissionRate() == null) {
            creator.setCommissionRate(java.math.BigDecimal.valueOf(10.00));
        }

        if (!Creator.isValidCommissionRate(creator.getCommissionRate())) {
            throw new CreatorInvalidStatusException("Invalid commission rate. Must be between 0 and 50.");
        }

        creator.setStatus(CreatorStatus.PENDING);
        creator.setAppliedAt(LocalDateTime.now());
        creator.setId(UUID.randomUUID());

        return creatorRepository.save(creator);
    }

    @Override
    @Transactional
    public Creator approve(UUID id, java.math.BigDecimal commissionRate) {
        Creator creator = findById(id);

        if (!creator.canBeApproved()) {
            throw new CreatorInvalidStatusException("Creator cannot be approved. Current status: " + creator.getStatus());
        }

        creator.setStatus(CreatorStatus.APPROVED);
        creator.setApprovedAt(LocalDateTime.now());
        creator.setRejectedAt(null);
        creator.setRejectionReason(null);
        
        if (commissionRate != null) {
            if (!Creator.isValidCommissionRate(commissionRate)) {
                throw new CreatorInvalidStatusException("Invalid commission rate. Must be between 0 and 50.");
            }
            creator.setCommissionRate(commissionRate);
        }

        return creatorRepository.save(creator);
    }

    @Override
    @Transactional
    public Creator reject(UUID id, String reason) {
        Creator creator = findById(id);

        if (!creator.canBeApproved()) {
            throw new CreatorInvalidStatusException("Creator cannot be rejected. Current status: " + creator.getStatus());
        }

        creator.setStatus(CreatorStatus.REJECTED);
        creator.setRejectedAt(LocalDateTime.now());
        creator.setRejectionReason(reason);
        creator.setApprovedAt(null);

        return creatorRepository.save(creator);
    }

    @Override
    @Transactional
    public Creator suspend(UUID id, String reason) {
        Creator creator = findById(id);

        if (!creator.canBeSuspended()) {
            throw new CreatorInvalidStatusException("Creator cannot be suspended. Current status: " + creator.getStatus());
        }

        creator.setStatus(CreatorStatus.SUSPENDED);
        creator.setSuspendedAt(LocalDateTime.now());
        creator.setSuspensionReason(reason);

        return creatorRepository.save(creator);
    }

    @Override
    @Transactional
    public Creator reinstate(UUID id) {
        Creator creator = findById(id);

        if (!creator.canBeReinstated()) {
            throw new CreatorInvalidStatusException("Creator cannot be reinstated. Current status: " + creator.getStatus());
        }

        creator.setStatus(CreatorStatus.APPROVED);
        creator.setSuspendedAt(null);
        creator.setSuspensionReason(null);

        return creatorRepository.save(creator);
    }

    @Override
    @Transactional
    public org.springframework.data.domain.Page<Creator> findAll(String status, org.springframework.data.domain.Pageable pageable) {
        return creatorRepository.findAll(status, pageable);
    }

    @Override
    @Transactional
    public void updateCommissionRate(UUID id, java.math.BigDecimal rate) {
        Creator creator = findById(id);
        if (!Creator.isValidCommissionRate(rate)) {
            throw new CreatorInvalidStatusException("Invalid commission rate.");
        }
        creator.setCommissionRate(rate);
        creatorRepository.save(creator);
    }
}
