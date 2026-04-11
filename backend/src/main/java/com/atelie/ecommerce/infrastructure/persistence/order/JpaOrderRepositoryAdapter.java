package com.atelie.ecommerce.infrastructure.persistence.order;

import com.atelie.ecommerce.domain.order.model.Order;
import com.atelie.ecommerce.domain.order.model.OrderItem;
import com.atelie.ecommerce.domain.order.model.OrderStatus;
import com.atelie.ecommerce.domain.order.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;
import java.time.OffsetDateTime;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@org.springframework.transaction.annotation.Transactional(readOnly = true)
public class JpaOrderRepositoryAdapter implements OrderRepository {

    private final JpaOrderRepository jpaRepository;
    private final EntityManager entityManager;

    @Override
    public Optional<Order> findById(String id) {
        return jpaRepository.findById(UUID.fromString(id)).map(this::toDomain);
    }

    @Override
    public Optional<Order> findByExternalIdAndSource(String externalId, String source) {
        return jpaRepository.findByExternalIdAndSource(externalId, source).map(this::toDomain);
    }

    @Override
    public List<Order> findByUserId(String userId) {
        return jpaRepository.findDistinctByUserIdOrderByCreatedAtDesc(UUID.fromString(userId))
                .stream()
                .map(this::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public org.springframework.data.domain.Page<Order> findByUserId(String userId, org.springframework.data.domain.Pageable pageable) {
        return jpaRepository.findByUserId(UUID.fromString(userId), pageable)
                .map(this::toDomain);
    }

    @Override
    public List<Order> findAll() {
        return jpaRepository.findAll().stream().map(this::toDomain).collect(Collectors.toList());
    }

    @Override
    public org.springframework.data.domain.Page<Order> findAll(org.springframework.data.domain.Pageable pageable) {
        return jpaRepository.findAll(pageable).map(this::toDomain);
    }

    @Override
    public java.math.BigDecimal sumTotalSales() {
        return jpaRepository.sumTotalSales();
    }

    @Override
    public Long countPendingOrders() {
        return jpaRepository.countPendingOrders();
    }

    @Override
    public List<Order> findByCreatedAtAfter(OffsetDateTime date) {
        return jpaRepository.findDistinctByCreatedAtAfter(date).stream()
                .map(this::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public List<Order> findOrdersWithExpiredDocuments(OffsetDateTime now) {
        return jpaRepository.findOrdersWithExpiredDocuments(now).stream()
                .map(this::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public List<Order> findByUserIdOrderByCreatedAtDesc(String userId) {
        return jpaRepository.findDistinctByUserIdOrderByCreatedAtDesc(UUID.fromString(userId)).stream()
                .map(this::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public Order save(Order order) {
        OrderEntity entity = toEntity(order);
        OrderEntity saved = jpaRepository.save(entity);
        return toDomain(saved);
    }

    @Override
    public void deleteAll() {
        jpaRepository.deleteAll();
    }

    @Override
    public java.math.BigDecimal sumTotalSalesByAffiliate(java.util.UUID affiliateId) {
        return jpaRepository.sumTotalSalesByAffiliate(affiliateId);
    }

    @Override
    public Integer countOrdersByAffiliate(java.util.UUID affiliateId) {
        return jpaRepository.countOrdersByAffiliate(affiliateId);
    }

    private OrderEntity toEntity(Order order) {
        OrderEntity entity = new OrderEntity();
        if (order.getId() != null) {
            entity.setId(UUID.fromString(order.getId()));
        } else {
            entity.setId(UUID.randomUUID());
        }
        
        if (order.getUserId() != null) {
            try {
                UUID userUuid = UUID.fromString(order.getUserId());
                var userRef = entityManager.getReference(
                    com.atelie.ecommerce.infrastructure.persistence.auth.entity.UserEntity.class, 
                    userUuid
                );
                entity.setUser(userRef);
            } catch (Exception e) {
                // Se o UUID for inválido ou usuário não existir, ignoramos a associação silenciosamente
                // ou poderíamos logar um aviso.
            }
        }

        entity.setCustomerName(order.getCustomerName());
        entity.setCustomerEmail(order.getCustomerEmail());
        entity.setCustomerPhone(order.getCustomerPhone());
        entity.setStatus(order.getStatus());
        entity.setTotalAmount(order.getTotalAmount());
        entity.setDiscount(order.getDiscount());
        entity.setPaymentMethod(order.getPaymentMethod());
        entity.setSource(order.getSource());
        entity.setExternalId(order.getExternalId());
        entity.setUtmSource(order.getUtmSource());
        entity.setUtmMedium(order.getUtmMedium());
        entity.setUtmCampaign(order.getUtmCampaign());
        entity.setCreatedAt(order.getCreatedAt());
        entity.setUpdatedAt(order.getUpdatedAt());
        
        entity.setShippingStreet(order.getShippingStreet());
        entity.setShippingNumber(order.getShippingNumber());
        entity.setShippingComplement(order.getShippingComplement());
        entity.setShippingNeighborhood(order.getShippingNeighborhood());
        entity.setShippingCity(order.getShippingCity());
        entity.setShippingState(order.getShippingState());
        entity.setShippingZipCode(order.getShippingZipCode());
        entity.setShippingCost(order.getShippingCost());
        entity.setShippingProvider(order.getShippingProvider());
        entity.setTrackingCode(order.getTrackingCode());
        entity.setShippingIdExternal(order.getShippingIdExternal());
        entity.setReverseTrackingCode(order.getReverseTrackingCode());
        entity.setCustomerDocument(order.getCustomerDocument());
        entity.setInstallments(order.getInstallments());
        entity.setCouponCode(order.getCouponCode());
        
        entity.setCancelReason(order.getCancelReason());
        entity.setRefundId(order.getRefundId());
        entity.setInvoiceUrl(order.getInvoiceUrl());
        entity.setLabelUrlMe(order.getLabelUrlMe());
        entity.setLabelUrlCustom(order.getLabelUrlCustom());
        entity.setDocumentExpiryDate(order.getDocumentExpiryDate());
        entity.setPaymentExternalId(order.getPaymentIdExternal());

        if (order.getItems() != null) {
            order.getItems().forEach(item -> entity.addItem(itemToEntity(item, entity)));
        }

        return entity;
    }

    private OrderItemEntity itemToEntity(OrderItem item, OrderEntity order) {
        OrderItemEntity entity = new OrderItemEntity();
        if (item.getId() != null) {
            entity.setId(UUID.fromString(item.getId()));
        } else {
            entity.setId(UUID.randomUUID());
        }
        entity.setOrder(order);
        entity.setProductName(item.getProductName());
        entity.setSku(item.getSku());
        entity.setProductImageUrl(item.getProductImage());
        entity.setQuantity(item.getQuantity());
        entity.setUnitPrice(item.getPrice());
        entity.setDiscount(item.getDiscount());
        
        // Calcular total_price para evitar Not Null constraint violation
        if (item.getPrice() != null && item.getQuantity() != null) {
            entity.setTotalPrice(item.getPrice().multiply(new java.math.BigDecimal(item.getQuantity())));
        }
        
        if (item.getProductId() != null) {
            try {
                entity.setProduct(entityManager.getReference(
                    com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity.class, 
                    UUID.fromString(item.getProductId())
                ));
            } catch (Exception e) {
                // Ignore missing product ref for consistency with other parts
            }
        }
        if (item.getProductVariantId() != null) {
            try {
                entity.setVariant(entityManager.getReference(
                    com.atelie.ecommerce.infrastructure.persistence.product.ProductVariantEntity.class, 
                    UUID.fromString(item.getProductVariantId())
                ));
            } catch (Exception e) {
                // Ignore missing variant ref
            }
        }
        
        return entity;
    }

    private Order toDomain(OrderEntity entity) {
        return Order.builder()
                .id(entity.getId().toString())
                .userId(entity.getUser() != null ? entity.getUser().getId().toString() : null)
                .customerName(entity.getCustomerName())
                .customerEmail(entity.getCustomerEmail())
                .customerPhone(entity.getCustomerPhone())
                .status(entity.getStatus())
                .totalAmount(entity.getTotalAmount())
                .discount(entity.getDiscount())
                .paymentMethod(entity.getPaymentMethod())
                .source(entity.getSource())
                .externalId(entity.getExternalId())
                .utmSource(entity.getUtmSource())
                .utmMedium(entity.getUtmMedium())
                .utmCampaign(entity.getUtmCampaign())
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .shippingStreet(entity.getShippingStreet())
                .shippingNumber(entity.getShippingNumber())
                .shippingComplement(entity.getShippingComplement())
                .shippingNeighborhood(entity.getShippingNeighborhood())
                .shippingCity(entity.getShippingCity())
                .shippingState(entity.getShippingState())
                .shippingZipCode(entity.getShippingZipCode())
                .shippingCost(entity.getShippingCost())
                .shippingProvider(entity.getShippingProvider())
                .shippingServiceId(entity.getShippingServiceId())
                .trackingCode(entity.getTrackingCode())
                .shippingIdExternal(entity.getShippingIdExternal())
                .reverseTrackingCode(entity.getReverseTrackingCode())
                .cancelReason(entity.getCancelReason())
                .refundId(entity.getRefundId())
                .invoiceUrl(entity.getInvoiceUrl())
                .labelUrlMe(entity.getLabelUrlMe())
                .labelUrlCustom(entity.getLabelUrlCustom())
                .documentExpiryDate(entity.getDocumentExpiryDate())
                .customerDocument(entity.getCustomerDocument())
                .paymentIdExternal(entity.getPaymentExternalId())
                .installments(entity.getInstallments())
                .couponCode(entity.getCouponCode())
                .items(entity.getItems().stream().map(this::itemToDomain).collect(Collectors.toList()))
                .build();
    }

    private OrderItem itemToDomain(OrderItemEntity entity) {
        // Priorizar dados persistidos na própria tabela para garantir auto-suficiência
        String name = entity.getProductName() != null ? entity.getProductName() : (entity.getProduct() != null ? entity.getProduct().getName() : "Unknown");
        String sku = entity.getSku() != null ? entity.getSku() : (entity.getVariant() != null ? entity.getVariant().getSku() : null);
        String image = entity.getProductImageUrl();

        if (image == null) {
            // Fallback para pedidos legados sem imagem persistida
            if (entity.getVariant() != null) {
                if (entity.getVariant().getImages() != null && !entity.getVariant().getImages().isEmpty()) {
                    image = entity.getVariant().getImages().stream().findFirst().orElse(null);
                } else if (entity.getVariant().getImageUrl() != null) {
                    image = entity.getVariant().getImageUrl();
                }
            }
            if (image == null && entity.getProduct() != null) {
                image = entity.getProduct().getMainImage();
            }
        }

        return OrderItem.builder()
                .id(entity.getId().toString())
                .productId(entity.getProduct() != null ? entity.getProduct().getId().toString() : null)
                .productVariantId(entity.getVariant() != null ? entity.getVariant().getId().toString() : null)
                .productName(name)
                .productImage(image)
                .sku(sku)
                .quantity(entity.getQuantity())
                .price(entity.getUnitPrice())
                .discount(entity.getDiscount())
                .build();
    }
}
