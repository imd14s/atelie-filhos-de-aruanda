package com.atelie.ecommerce.application.service.affiliate.impl;

import java.time.LocalDateTime;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.atelie.ecommerce.application.dto.affiliate.AffiliateCreateRequest;
import com.atelie.ecommerce.application.dto.affiliate.AffiliateUpdateRequest;
import com.atelie.ecommerce.application.service.affiliate.AffiliateService;
import com.atelie.ecommerce.application.service.auth.PasswordResetService;
import com.atelie.ecommerce.domain.affiliate.exception.AffiliateAlreadyExistsException;
import com.atelie.ecommerce.domain.affiliate.exception.AffiliateInvalidStatusException;
import com.atelie.ecommerce.domain.affiliate.exception.AffiliateNotFoundException;
import com.atelie.ecommerce.domain.affiliate.exception.AffiliateStatusNotAllowedException;
import com.atelie.ecommerce.domain.affiliate.model.Affiliate;
import com.atelie.ecommerce.domain.affiliate.model.AffiliateStatus;
import com.atelie.ecommerce.domain.affiliate.repository.AffiliateRepository;

@Service
public class AffiliateServiceImpl implements AffiliateService {

    private final AffiliateRepository affiliateRepository;
    private final com.atelie.ecommerce.domain.auth.UserRepository userRepository;
    private final PasswordResetService passwordResetService;

    public AffiliateServiceImpl(
            AffiliateRepository affiliateRepository,
            com.atelie.ecommerce.domain.auth.UserRepository userRepository,
            PasswordResetService passwordResetService) {
        this.affiliateRepository = affiliateRepository;
        this.userRepository = userRepository;
        this.passwordResetService = passwordResetService;
    }

    @Override
    public Affiliate findById(UUID affiliateId) {
        return affiliateRepository.findById(affiliateId)
                .orElseThrow(() -> new AffiliateNotFoundException("Affiliate not found with id: " + affiliateId));
    }

    @Override
    public Affiliate findByUserId(UUID userId) {
        return affiliateRepository.findByUserId(userId)
                .orElseThrow(() -> new AffiliateNotFoundException("Affiliate not found for user: " + userId));
    }

@Override
public String getDocumentByUserId(UUID userId) {
return userRepository.findById(userId)
.map(u -> u.getDocument())
.orElse(null);
}

@Override
public String getCellphoneByUserId(UUID userId) {
return userRepository.findById(userId)
.map(u -> u.getCellphone())
.orElse(null);
}

    @Override
    @Transactional
    public Affiliate create(Affiliate affiliate) {
        if (affiliateRepository.existsByUserId(affiliate.getUserId())) {
            throw new AffiliateAlreadyExistsException("User already is a affiliate: " + affiliate.getUserId());
        }

        if (affiliate.getCode() == null || affiliate.getCode().isBlank()) {
            affiliate.setCode(Affiliate.generateCode(affiliate.getName()));
        }

        if (affiliateRepository.existsByCode(affiliate.getCode())) {
            throw new AffiliateAlreadyExistsException("Affiliate code already exists: " + affiliate.getCode());
        }

        if (affiliate.getCommissionRate() == null) {
            affiliate.setCommissionRate(java.math.BigDecimal.valueOf(10.00));
        }

        if (!Affiliate.isValidCommissionRate(affiliate.getCommissionRate())) {
            throw new AffiliateInvalidStatusException("Invalid commission rate. Must be between 0 and 50.");
        }

        affiliate.setStatus(AffiliateStatus.PENDING);
        affiliate.setAppliedAt(LocalDateTime.now());
        affiliate.setId(UUID.randomUUID());

        return affiliateRepository.save(affiliate);
    }

    @Override
    @Transactional
    public Affiliate createFullAffiliate(AffiliateCreateRequest request) {
        // 1. Verificar se o e-mail já existe
        User user = userRepository.findByEmail(request.email())
                .orElseGet(() -> {
                    // Criar novo usuário se não existir
                    User newUser = new User();
                    newUser.setId(UUID.randomUUID());
                    newUser.setName(request.name());
                    newUser.setEmail(request.email());
                    if (request.document() != null && !request.document().isBlank()) {
                        newUser.setDocument(request.document());
                        newUser.setDocumentType(request.document().length() > 11 ? "CNPJ" : "CPF");
                    }
                    newUser.setRole(com.atelie.ecommerce.domain.auth.model.Role.CUSTOMER);
                    newUser.setPassword(UUID.randomUUID().toString()); // Senha temporária aleatória
                    newUser.setEmailVerified(true);
                    newUser.setActive(true);
                    newUser.setCreatedAt(LocalDateTime.now());
                    newUser.setUpdatedAt(LocalDateTime.now());
                    return userRepository.save(newUser);
                });

        // 2. Criar perfil de afiliado aprovado
        Affiliate affiliate = Affiliate.builder()
                .id(UUID.randomUUID())
                .userId(user.getId())
                .name(user.getName())
                .email(user.getEmail())
                .status(AffiliateStatus.APPROVED)
                .code(request.code())
                .commissionRate(request.commissionRate())
                .bankCode(request.bankCode())
                .bankAgency(request.bankAgency())
                .bankAccount(request.bankAccount())
                .bankAccountType(request.bankAccountType())
                .pixKey(request.pixKey())
                .appliedAt(LocalDateTime.now())
                .approvedAt(LocalDateTime.now())
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        Affiliate savedAffiliate = affiliateRepository.save(affiliate);

        // 3. Disparar e-mail de convite (Onboarding)
        try {
            passwordResetService.requestAffiliateInvite(user.getEmail(), savedAffiliate.getCode());
        } catch (Exception e) {
            // Logar erro mas não falhar a criação
        }

        return savedAffiliate;
    }

    @Override
    @Transactional
    public Affiliate update(UUID affiliateId, AffiliateUpdateRequest request) {
        Affiliate affiliate = findById(affiliateId);

        // Atualiza campos do afiliado
        if (request.code() != null) affiliate.setCode(request.code());
        if (request.commissionRate() != null) {
            if (!Affiliate.isValidCommissionRate(request.commissionRate())) {
                throw new AffiliateInvalidStatusException("Invalid commission rate.");
            }
            affiliate.setCommissionRate(request.commissionRate());
        }
        if (request.bankCode() != null) affiliate.setBankCode(request.bankCode());
        if (request.bankAgency() != null) affiliate.setBankAgency(request.bankAgency());
        if (request.bankAccount() != null) affiliate.setBankAccount(request.bankAccount());
        if (request.bankAccountType() != null) affiliate.setBankAccountType(request.bankAccountType());
        if (request.pixKey() != null) affiliate.setPixKey(request.pixKey());
        if (request.status() != null) {
            affiliate.setStatus(AffiliateStatus.valueOf(request.status().toUpperCase()));
        }

        // Atualiza campos do usuário vinculado
        userRepository.findById(affiliate.getUserId()).ifPresent(user -> {
            if (request.name() != null) {
                user.setName(request.name());
                affiliate.setName(request.name());
            }
            if (request.email() != null) {
                user.setEmail(request.email());
                affiliate.setEmail(request.email());
            }
            if (request.document() != null) user.setDocument(request.document());
            userRepository.save(user);
        });

        affiliate.setUpdatedAt(LocalDateTime.now());
        return affiliateRepository.save(affiliate);
    }

    @Override
    @Transactional
    public Affiliate approve(UUID affiliateId, java.math.BigDecimal commissionRate) {
        Affiliate affiliate = findById(affiliateId);

        if (!affiliate.canBeApproved()) {
            throw new AffiliateInvalidStatusException("Affiliate cannot be approved. Current status: " + affiliate.getStatus());
        }

        affiliate.setStatus(AffiliateStatus.APPROVED);
        affiliate.setApprovedAt(LocalDateTime.now());
        affiliate.setRejectedAt(null);
        affiliate.setRejectionReason(null);
        
        if (commissionRate != null) {
            if (!Affiliate.isValidCommissionRate(commissionRate)) {
                throw new AffiliateInvalidStatusException("Invalid commission rate. Must be between 0 and 50.");
            }
            affiliate.setCommissionRate(commissionRate);
        }

        return affiliateRepository.save(affiliate);
    }

    @Override
    @Transactional
    public Affiliate reject(UUID affiliateId, String reason) {
        Affiliate affiliate = findById(affiliateId);

        if (!affiliate.canBeApproved()) {
            throw new AffiliateInvalidStatusException("Affiliate cannot be rejected. Current status: " + affiliate.getStatus());
        }

        affiliate.setStatus(AffiliateStatus.REJECTED);
        affiliate.setRejectedAt(LocalDateTime.now());
        affiliate.setRejectionReason(reason);
        affiliate.setApprovedAt(null);

        return affiliateRepository.save(affiliate);
    }

    @Override
    @Transactional
    public Affiliate suspend(UUID affiliateId, String reason) {
        Affiliate affiliate = findById(affiliateId);

        if (!affiliate.canBeSuspended()) {
            throw new AffiliateInvalidStatusException("Affiliate cannot be suspended. Current status: " + affiliate.getStatus());
        }

        affiliate.setStatus(AffiliateStatus.SUSPENDED);
        affiliate.setSuspendedAt(LocalDateTime.now());
        affiliate.setSuspensionReason(reason);

        return affiliateRepository.save(affiliate);
    }

    @Override
    @Transactional
    public Affiliate reinstate(UUID affiliateId) {
        Affiliate affiliate = findById(affiliateId);

        if (!affiliate.canBeReinstated()) {
            throw new AffiliateInvalidStatusException("Affiliate cannot be reinstated. Current status: " + affiliate.getStatus());
        }

        affiliate.setStatus(AffiliateStatus.APPROVED);
        affiliate.setSuspendedAt(null);
        affiliate.setSuspensionReason(null);

        return affiliateRepository.save(affiliate);
    }

    @Override
    @Transactional
    public org.springframework.data.domain.Page<Affiliate> findAll(String status, org.springframework.data.domain.Pageable pageable) {
        return affiliateRepository.findAll(status, pageable);
    }

    @Override
    @Transactional
    public void updateCommissionRate(UUID affiliateId, java.math.BigDecimal rate) {
        Affiliate affiliate = findById(affiliateId);
        if (!Affiliate.isValidCommissionRate(rate)) {
            throw new AffiliateInvalidStatusException("Invalid commission rate.");
        }
        affiliate.setCommissionRate(rate);
        affiliateRepository.save(affiliate);
    }

    @Override
    public void validateAccess(AffiliateStatus status, String operation) {
        if (status == null) {
            throw new AffiliateNotFoundException("Affiliate not found");
        }

        if (status == AffiliateStatus.REJECTED) {
            throw new AffiliateStatusNotAllowedException("Affiliate account was rejected");
        }

        switch (operation) {
            case "metrics", "commissions", "coupon" -> {
                if (status != AffiliateStatus.APPROVED) {
                    throw new AffiliateStatusNotAllowedException(
                        "Only approved affiliates can access " + operation);
                }
            }
            case "profile", "support" -> {
                // All statuses allowed
            }
            default -> {
                // Allow by default
            }
        }
    }

    @Override
    public boolean hasAffiliateByUserId(UUID userId) {
        return affiliateRepository.findByUserId(userId).isPresent();
    }
}
