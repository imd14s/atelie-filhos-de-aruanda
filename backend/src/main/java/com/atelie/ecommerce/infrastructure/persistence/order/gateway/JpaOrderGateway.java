package com.atelie.ecommerce.infrastructure.persistence.order.gateway;

import com.atelie.ecommerce.domain.order.gateway.OrderGateway;
import com.atelie.ecommerce.infrastructure.persistence.order.JpaOrderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
@RequiredArgsConstructor
public class JpaOrderGateway implements OrderGateway {

    private final JpaOrderRepository orderRepository;

    @Override
    public void nullifyUserId(UUID userId) {
        orderRepository.nullifyUserId(userId);
    }
}
