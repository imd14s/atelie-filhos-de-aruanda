package com.atelie.ecommerce.domain.affiliate.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.atelie.ecommerce.domain.affiliate.model.AffiliateSupportMessage;

public interface AffiliateSupportMessageRepository {
    Optional<AffiliateSupportMessage> findById(UUID messageId);
    List<AffiliateSupportMessage> findByAffiliateId(UUID affiliateId);
    List<AffiliateSupportMessage> findByAffiliateIdOrderByCreatedAtDesc(UUID affiliateId);
    AffiliateSupportMessage save(AffiliateSupportMessage message);
}
