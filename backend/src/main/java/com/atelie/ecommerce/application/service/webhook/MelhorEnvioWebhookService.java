package com.atelie.ecommerce.application.service.webhook;

import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.atelie.ecommerce.domain.order.model.Order;
import com.atelie.ecommerce.domain.order.model.OrderStatus;
import com.atelie.ecommerce.domain.order.repository.OrderRepository;

/**
 * Processes Melhor Envio webhook events.
 * Handles tracking status updates, label cancellations, and other shipping
 * lifecycle events sent by Melhor Envio's webhook system.
 *
 * Expected webhook payload structure:
 * {
 *   "event": "tracking_updated" | "label_canceled" | "label_generated",
 *   "data": {
 *     "id": 12345,
 *     "tracking": "ME123456789BR",
 *     "status": "delivered",
 *     "tracking_url": "https://melhorenvio.com.br/..."
 *   }
 * }
 */
@Service
public class MelhorEnvioWebhookService {

    private static final Logger log = LoggerFactory.getLogger(MelhorEnvioWebhookService.class);

    private final OrderRepository orderRepository;

    public MelhorEnvioWebhookService(OrderRepository orderRepository) {
        this.orderRepository = orderRepository;
    }

    /**
     * Processes a webhook event from Melhor Envio.
     * Updates the corresponding order's tracking information and status.
     *
     * @param event       the event type (e.g. tracking_updated, label_canceled)
     * @param dataId      the Melhor Envio data identifier for idempotency
     * @param tracking    the tracking code, may be null
     * @param status      the shipping status, may be null
     * @param trackingUrl the tracking URL, may be null
     */
    @Transactional
    public void processEvent(String event, String dataId, String tracking, String status) {
        Order order = findOrderByMelhorEnvioDataId(dataId);
        if (order == null) {
            log.warn("No order found for Melhor Envio dataId={}. Event={} tracking={}", dataId, event, tracking);
            return;
        }

        switch (event) {
            case "tracking_updated":
                handleTrackingUpdated(order, tracking, status);
                break;
            case "label_generated":
                handleLabelGenerated(order, tracking);
                break;
            case "label_canceled":
                handleLabelCanceled(order);
                break;
            default:
                log.info("Unhandled Melhor Envio webhook event type: {} for order {}", event, order.getId());
        }

        orderRepository.save(order);
    }

    private void handleTrackingUpdated(Order order, String tracking, String status) {
        if (tracking != null) {
            order.setTrackingCode(tracking);
        }
        if (status != null) {
            switch (status) {
                case "delivered":
                    order.setStatus(OrderStatus.DELIVERED);
                    break;
                case "canceled":
                    order.setStatus(OrderStatus.CANCELED);
                    break;
                default:
                    order.setStatus(OrderStatus.SHIPPED);
            }
        }
        log.info("Order {} tracking updated: tracking={} status={}", order.getId(), tracking, status);
    }

    private void handleLabelGenerated(Order order, String tracking) {
        if (tracking != null) {
            order.setTrackingCode(tracking);
        }
        log.info("Order {} label generated: tracking={}", order.getId(), tracking);
    }

    private void handleLabelCanceled(Order order) {
        log.info("Order {} label canceled", order.getId());
    }

    /**
     * Attempts to find an order by the Melhor Envio data ID.
     * Tries matching by shippingIdExternal (the cart/item ID),
     * then by tracking code.
     */
    private Order findOrderByMelhorEnvioDataId(String dataId) {
        Optional<Order> byExternalId = orderRepository.findByShippingIdExternal(dataId);
        if (byExternalId.isPresent()) {
            return byExternalId.get();
        }

        Optional<Order> byTracking = orderRepository.findByTrackingCode(dataId);
        if (byTracking.isPresent()) {
            return byTracking.get();
        }

        try {
            Optional<Order> byUuid = orderRepository.findById(dataId);
            if (byUuid.isPresent()) {
                return byUuid.get();
            }
        } catch (IllegalArgumentException notUuid) {
            // not a UUID, continue
        }

        return null;
    }
}
