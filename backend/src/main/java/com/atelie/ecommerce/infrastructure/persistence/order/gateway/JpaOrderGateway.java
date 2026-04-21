package com.atelie.ecommerce.infrastructure.persistence.order.gateway;

import java.util.UUID;
import org.springframework.stereotype.Component;
import com.atelie.ecommerce.domain.order.gateway.OrderGateway;
import com.atelie.ecommerce.infrastructure.persistence.order.JpaOrderRepository;
import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class JpaOrderGateway implements OrderGateway {

    private final JpaOrderRepository orderRepository;

    @Override
    public void nullifyUserId(UUID userId) {
        orderRepository.nullifyUserId(userId);
    }
}
