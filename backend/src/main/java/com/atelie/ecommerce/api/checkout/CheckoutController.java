package com.atelie.ecommerce.api.checkout;

import lombok.RequiredArgsConstructor;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.atelie.ecommerce.application.dto.checkout.CheckoutProcessRequest;
import com.atelie.ecommerce.application.dto.checkout.CheckoutResponse;
import com.atelie.ecommerce.application.security.UserPrincipal;
import com.atelie.ecommerce.application.service.checkout.CheckoutService;
import com.atelie.ecommerce.domain.checkout.dto.CheckoutResult;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/api/checkout")
@Tag(name = "Checkout", description = "Orquestração de pedidos entity pagamentos")
@RequiredArgsConstructor
public class CheckoutController {

	private final CheckoutService checkoutService;

	@PostMapping
	@Operation(summary = "Processar checkout unificado (Pedido + Pagamento)")
	public ResponseEntity<CheckoutResponse> processOrder(@Valid @RequestBody CheckoutProcessRequest request,
			@AuthenticationPrincipal UserPrincipal principal) {

		var items = new java.util.ArrayList<com.atelie.ecommerce.domain.checkout.dto.CheckoutProcessRequest.CheckoutItem>();
		if (request.items() != null) {
			for (var item : request.items()) {
				items.add(new com.atelie.ecommerce.domain.checkout.dto.CheckoutProcessRequest.CheckoutItem(
						item.productId(), item.variantId(), item.quantity()));
			}
		}

		com.atelie.ecommerce.domain.checkout.dto.CheckoutProcessRequest.CheckoutShipping shipping = null;
		if (request.shipping() != null) {
			var shippingRequest = request.shipping();
		shipping = new com.atelie.ecommerce.domain.checkout.dto.CheckoutProcessRequest.CheckoutShipping(shippingRequest.street(),
			shippingRequest.number(), shippingRequest.complement(), shippingRequest.neighborhood(), shippingRequest.city(), shippingRequest.state(), shippingRequest.zipCode(), shippingRequest.price(),
			shippingRequest.serviceId(), shippingRequest.providerCode(), shippingRequest.serviceName(), shippingRequest.quoteId());
		}

		var domainRequest = com.atelie.ecommerce.domain.checkout.dto.CheckoutProcessRequest.create(
				request.customerName(), request.customerEmail(), request.paymentMethod(), request.paymentMethodId(),
				request.paymentToken(), request.cardId(), request.customerDocument(), request.customerDocumentType(),
				request.customerPhone(), request.installments(), items, shipping, request.couponCode(),
				request.discount(), request.saveCard(), request.issuerId(), request.deviceId(), request.utm_source(),
				request.utm_medium(), request.utm_campaign(), request.securityCode());

		CheckoutResult result = checkoutService.processCheckout(domainRequest, principal);

		com.atelie.ecommerce.application.dto.payment.PaymentResponse paymentResponse = null;
		if (result.payment() != null) {
			var paymentResult = result.payment();
var cardMeta = paymentResult.cardLastDigits() != null
          ? new com.atelie.ecommerce.application.dto.payment.PaymentMetadata.CardMetadata(null,
              paymentResult.cardLastDigits(), null, null, null)
          : null;
      var metadata = new com.atelie.ecommerce.application.dto.payment.PaymentMetadata(paymentResult.qrCode(), paymentResult.qrCodeUrl(),
          null, paymentResult.externalId(), null, paymentResult.dateOfExpiration(), cardMeta);
      paymentResponse = new com.atelie.ecommerce.application.dto.payment.PaymentResponse(paymentResult.status(), paymentResult.provider(),
          null, paymentResult.paidAmount(), false, metadata);
		}

		CheckoutResponse response = new CheckoutResponse(result.orderId(), result.orderStatus(), paymentResponse);
		return ResponseEntity.status(HttpStatus.CREATED).body(response);
	}
}
