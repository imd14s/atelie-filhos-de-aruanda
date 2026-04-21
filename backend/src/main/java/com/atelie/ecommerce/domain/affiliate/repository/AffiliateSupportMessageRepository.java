package com.atelie.ecommerce.domain.affiliate.repository;

import com.atelie.ecommerce.domain.affiliate.model.AffiliateSupportMessage;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AffiliateSupportMessageRepository {
    Optional<AffiliateSupportMessage> findById(UUID messageId);
    List<AffiliateSupportMessage> findByAffiliateId(UUID affiliateId);
    List<AffiliateSupportMessage> findByAffiliateIdOrderByCreatedAtDesc(UUID affiliateId);
    AffiliateSupportMessage save(AffiliateSupportMessage message);
}
