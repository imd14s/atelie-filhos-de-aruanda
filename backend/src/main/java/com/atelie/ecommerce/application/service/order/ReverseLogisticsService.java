package com.atelie.ecommerce.application.service.order;

import java.util.Map;
import java.util.UUID;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.atelie.ecommerce.application.dto.order.OrderReverseLabelResponse;
import com.atelie.ecommerce.domain.exception.NotFoundException;
import com.atelie.ecommerce.domain.order.model.Order;
import com.atelie.ecommerce.domain.order.repository.OrderRepository;
import com.atelie.ecommerce.domain.service.model.ServiceType;
import com.atelie.ecommerce.infrastructure.serviceengine.ServiceOrchestrator;
import com.atelie.ecommerce.infrastructure.serviceengine.ServiceResult;

@Service
@RequiredArgsConstructor
public class ReverseLogisticsService {

	private final OrderRepository orderRepository;
	private final ServiceOrchestrator orchestrator;

	@Transactional
	public OrderReverseLabelResponse createReverseLabel(UUID orderId, Integer serviceId) {
		Order order = orderRepository.findById(orderId.toString())
				.orElseThrow(() -> new NotFoundException("Pedido não encontrado para logística reversa: " + orderId));

		ServiceResult result = orchestrator.execute(ServiceType.SHIPPING,
				Map.of("orderId", order.getId(), "customerName", order.getCustomerName(), "serviceId", serviceId),
				"production");

		if (result.success()) {
			Map<String, Object> payload = result.payload();
			String trackingCode = (String) payload.get("tracking_code");
			String labelUrl = (String) payload.get("label_url");
			if (trackingCode != null) {
				order.setReverseTrackingCode(trackingCode);
			}
			if (labelUrl != null) {
				order.setLabelUrlMe(labelUrl);
			}
			orderRepository.save(order);
			return OrderReverseLabelResponse.builder().trackingCode(trackingCode)
					.labelUrl(labelUrl).error(false).message("Etiqueta gerada com sucesso")
					.build();
		} else {
			return OrderReverseLabelResponse.builder().error(true).message((String) result.payload().get("message"))
					.build();
		}
	}
}
