package com.atelie.ecommerce.application.service.webhook;

import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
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
 * Expected webhook payload structure (per official docs):
 * {
 *   "event": "order.created" | "order.generated" | "order.posted"
 *         | "order.delivered" | "order.cancelled" | "order.undelivered"
 *         | "order.released" | "order.pending" | "order.suspended",
 *   "data": {
 *     "id": "0000aaaa-aa00-00aa-00aa-000000aaaaaa",
 *     "protocol": "ORD-2024XXXXXXXXXX",
 *     "tracking": null,
 *     "self_tracking": null,
 *     "status": "posted",
 *     "tracking_url": "https://www.melhorrastreio.com.br/rastreio/XXXXXXXXX"
 *   }
 * }
 */
@Service
public class MelhorEnvioWebhookService {

    private static final Logger log = LoggerFactory.getLogger(MelhorEnvioWebhookService.class);

    private final OrderRepository orderRepository;

    @Autowired(required = false)
    private com.atelie.ecommerce.application.service.notification.StaffNotificationService staffNotificationService;
    @Autowired(required = false)
    private com.atelie.ecommerce.application.service.notification.AlertDeduplicationService alertDeduplicationService;

    public MelhorEnvioWebhookService(OrderRepository orderRepository) {
        this.orderRepository = orderRepository;
    }

    /**
     * Processes a webhook event from Melhor Envio.
     * Updates the corresponding order's tracking information and status.
     *
     * @param event       the event type (e.g. order.delivered, order.cancelled)
     * @param dataId      the Melhor Envio data identifier for idempotency
     * @param tracking    the tracking code, may be null
     * @param status      the shipping status, may be null
     * @param trackingUrl the tracking URL, may be null
     */
    @Transactional
    public void processEvent(String event, String dataId, String tracking, String status) {
        try {
        Order order = findOrderByMelhorEnvioDataId(dataId);
        if (order == null) {
            log.warn("No order found for Melhor Envio dataId={}. Event={} tracking={}", dataId, event, tracking);
            return;
        }

        switch (event) {
            case "order.generated":
                if (tracking != null) {
                    order.setTrackingCode(tracking);
                }
                log.info("Order {} label generated: tracking={}", order.getId(), tracking);
                break;
            case "order.released":
                log.info("Order {} label paid/released", order.getId());
                break;
            case "order.posted":
                if (tracking != null) {
                    order.setTrackingCode(tracking);
                }
                order.setStatus(OrderStatus.SHIPPED);
                log.info("Order {} posted: tracking={}", order.getId(), tracking);
                break;
            case "order.delivered":
                if (tracking != null) {
                    order.setTrackingCode(tracking);
                }
                order.setStatus(OrderStatus.DELIVERED);
                log.info("Order {} delivered: tracking={}", order.getId(), tracking);
                break;
            case "order.cancelled":
                order.setStatus(OrderStatus.CANCELED);
                log.info("Order {} label canceled", order.getId());
                break;
            case "order.undelivered":
                log.warn("Order {} delivery failed (undelivered)", order.getId());
                break;
            case "order.created":
            case "order.pending":
            case "order.suspended":
            case "order.paused":
                if (tracking != null) {
                    order.setTrackingCode(tracking);
                }
                log.info("Order {} event={}: tracking={}", order.getId(), event, tracking);
                break;
            default:
                log.info("Unhandled Melhor Envio webhook event type: {} for order {}", event, order.getId());
        }

        orderRepository.save(order);
        } catch (Exception exception) {
            sendShippingWebhookFailedAlert("MELHOR_ENVIO", dataId, exception.getMessage());
            throw exception;
        }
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

    private void sendShippingWebhookFailedAlert(String provider, String dataId, String reason) {
        if (staffNotificationService == null || alertDeduplicationService == null) {
            return;
        }
        String alertKey = "SHIPPING_WEBHOOK_FAILED:" + provider + ":" + (dataId == null ? "NA" : dataId);
        if (!alertDeduplicationService.shouldSend(alertKey, com.atelie.ecommerce.application.service.notification.AlertDeduplicationService.P2_WINDOW,
                System.currentTimeMillis())) {
            return;
        }
        try {
            java.util.Map<String, Object> context = new java.util.HashMap<>();
            context.put("provider", provider);
            context.put("data_id", dataId == null ? "" : dataId);
            context.put("reason", reason == null ? "" : reason);
            staffNotificationService.notifyStaff(
                    com.atelie.ecommerce.domain.notification.model.StaffNotificationType.SHIPPING_WEBHOOK_FAILED, context);
        } catch (Exception ignored) {
        }
    }
}
