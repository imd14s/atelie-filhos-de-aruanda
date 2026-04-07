package com.atelie.ecommerce.api.webhook;

import com.atelie.ecommerce.application.service.subscription.SubscriptionRenewalService;
import com.atelie.ecommerce.infrastructure.persistence.subscription.repository.JpaSubscriptionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/webhooks/mercado-pago")
@RequiredArgsConstructor
@Slf4j
public class MercadoPagoSubscriptionWebhookController {

    private final JpaSubscriptionRepository subscriptionRepository;
    private final SubscriptionRenewalService renewalService;

    @PostMapping("/subscription")
    public ResponseEntity<Map<String, String>> handleSubscriptionWebhook(
            @RequestBody Map<String, Object> payload,
            @RequestHeader(value = "X-Signature", required = false) String signature) {

        String topic = (String) payload.get("topic");
        String resourceId = (String) payload.get("resource_id");

        log.info("[MercadoPagoWebhook] Recebido webhook tipo={}, resourceId={}", topic, resourceId);

        try {
            switch (topic) {
                case "subscription.created" -> handleSubscriptionCreated(payload);
                case "subscription.updated" -> handleSubscriptionUpdated(payload);
                case "subscription.cancelled" -> handleSubscriptionCancelled(payload);
                case "payment" -> handlePayment(payload);
                default -> log.warn("[MercadoPagoWebhook] Topic não tratado: {}", topic);
            }
        } catch (Exception e) {
            log.error("[MercadoPagoWebhook] Erro ao processar webhook: {}", e.getMessage());
            return ResponseEntity.internalServerError().body(Map.of("error", e.getMessage()));
        }

        return ResponseEntity.ok(Map.of("status", "received"));
    }

    private void handleSubscriptionCreated(Map<String, Object> payload) {
        String mpSubscriptionId = (String) payload.get("id");
        String externalReference = (String) payload.get("external_reference");

        if (externalReference != null) {
            subscriptionRepository.findAll().stream()
                .filter(sub -> sub.getId().toString().equals(externalReference))
                .findFirst()
                .ifPresent(sub -> {
                    sub.setMercadoPagoSubscriptionId(mpSubscriptionId);
                    sub.setStatus("ACTIVE");
                    subscriptionRepository.save(sub);
                    log.info("[MercadoPagoWebhook] Assinatura {} vinculada ao MP {}", externalReference, mpSubscriptionId);
                });
        }
    }

    private void handleSubscriptionUpdated(Map<String, Object> payload) {
        String mpSubscriptionId = (String) payload.get("id");
        String status = (String) payload.get("status");

        subscriptionRepository.findAll().stream()
            .filter(sub -> mpSubscriptionId.equals(sub.getMercadoPagoSubscriptionId()))
            .findFirst()
            .ifPresent(sub -> {
                sub.setPaymentStatus(mapMpStatus(status));
                subscriptionRepository.save(sub);
                log.info("[MercadoPagoWebhook] Assinatura {} atualizada para status {}", mpSubscriptionId, status);
            });
    }

    private void handleSubscriptionCancelled(Map<String, Object> payload) {
        String mpSubscriptionId = (String) payload.get("id");

        subscriptionRepository.findAll().stream()
            .filter(sub -> mpSubscriptionId.equals(sub.getMercadoPagoSubscriptionId()))
            .findFirst()
            .ifPresent(sub -> {
                sub.setStatus("CANCELLED");
                sub.setCancelledAt(java.time.LocalDateTime.now());
                subscriptionRepository.save(sub);
                log.info("[MercadoPagoWebhook] Assinatura {} cancelada pelo MP", mpSubscriptionId);
            });
    }

    private void handlePayment(Map<String, Object> payload) {
        String paymentId = String.valueOf(payload.get("id"));
        String status = (String) payload.get("status");
        String subscriptionId = (String) payload.get("subscription_id");

        if (subscriptionId != null) {
            subscriptionRepository.findAll().stream()
                .filter(sub -> subscriptionId.equals(sub.getMercadoPagoSubscriptionId()))
                .findFirst()
                .ifPresent(sub -> {
                    sub.setPaymentStatus(mapMpStatus(status));
                    subscriptionRepository.save(sub);
                    log.info("[MercadoPagoWebhook] Pagamento {} para assinatura {} - status: {}", 
                        paymentId, subscriptionId, status);
                });
        }
    }

    private String mapMpStatus(String mpStatus) {
        return switch (mpStatus) {
            case "approved", "active" -> "APPROVED";
            case "pending", "paused" -> "PENDING";
            case "cancelled", "deleted" -> "CANCELLED";
            case "failed" -> "FAILED";
            default -> "PENDING";
        };
    }
}