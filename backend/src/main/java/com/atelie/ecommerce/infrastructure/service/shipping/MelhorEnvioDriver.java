package com.atelie.ecommerce.infrastructure.service.shipping;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import com.atelie.ecommerce.application.service.config.DynamicConfigService;
import com.atelie.ecommerce.application.service.shipping.J3FlexCepService;
import com.atelie.ecommerce.application.service.shipping.MelhorEnvioAuthService;
import com.atelie.ecommerce.domain.provider.RouteContext;
import com.atelie.ecommerce.domain.provider.RuleMatcher;
import com.atelie.ecommerce.domain.service.model.ServiceType;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;
import com.atelie.ecommerce.infrastructure.serviceengine.ServiceDriver;
import com.atelie.ecommerce.infrastructure.serviceengine.util.DriverConfigReader;
import com.atelie.ecommerce.infrastructure.shipping.melhorenvio.MelhorEnvioClient;

@Component
public class MelhorEnvioDriver implements ServiceDriver {

	private static final Logger log = LoggerFactory.getLogger(MelhorEnvioDriver.class);

	private final MelhorEnvioClient melhorEnvioClient;
	private final DynamicConfigService dynamicConfigService;
	private final J3FlexCepService j3FlexCepService;
	private final MelhorEnvioAuthService authService;
	private final JpaProductRepository productRepository;
	private final RuleMatcher ruleMatcher;

	public MelhorEnvioDriver(MelhorEnvioClient melhorEnvioClient, DynamicConfigService dynamicConfigService,
			J3FlexCepService j3FlexCepService, MelhorEnvioAuthService authService,
			JpaProductRepository productRepository, RuleMatcher ruleMatcher) {
		this.melhorEnvioClient = melhorEnvioClient;
		this.dynamicConfigService = dynamicConfigService;
		this.j3FlexCepService = j3FlexCepService;
		this.authService = authService;
		this.productRepository = productRepository;
		this.ruleMatcher = ruleMatcher;
	}

	@Override
	public String driverKey() {
		return "shipping.melhorenvio";
	}

	@Override
	public ServiceType serviceType() {
		return ServiceType.SHIPPING;
	}

	@Override
	public Map<String, Object> execute(Map<String, Object> request, Map<String, Object> config) {
		String action = (String) request.getOrDefault("action", "CALCULATE");

		if ("REVERSE".equals(action)) {
			return executeCreateReverseLabel(request, config);
		}
		if ("CREATE_SHIPMENT".equals(action)) {
			return executeCreateShipment(request, config);
		}

		return executeCalculate(request, config);
	}

	private Map<String, Object> executeCreateShipment(Map<String, Object> request, Map<String, Object> config) {
		try {
			String providerName = "Melhor Envio";
			String token = authService.getValidToken(providerName);
			String baseUrl = authService.getBaseUrl(providerName);

			Map<String, Object> seller = (Map<String, Object>) config.get("seller");
			Map<String, Object> customer = (Map<String, Object>) request.get("customer");
			List<Map<String, Object>> items = (List<Map<String, Object>>) request.get("items");
			Integer serviceId = (Integer) request.get("serviceId");

			if (seller == null || customer == null || items == null || serviceId == null) {
				return error("Dados insuficientes para criar envio (seller, customer, items ou serviceId ausentes)");
			}

			Map<String, Object> payload = new HashMap<>();
			payload.put("service", serviceId);

			// Remetente (Ateliê/Seller)
			payload.put("from",
					Map.of("name", seller.get("name"), "email", seller.get("email"), "phone", seller.get("phone"),
							"document", seller.get("document"), "address", seller.get("address"), "number",
							seller.get("number"), "district", seller.get("district"), "city", seller.get("city"),
							"state_abbr", seller.get("state"), "postal_code", seller.get("cep")));

			// Destinatário (Cliente)
			payload.put("to",
					Map.of("name", customer.get("name"), "email", customer.get("email"), "phone", customer.get("phone"),
							"document", customer.get("document"), "address", customer.get("address"), "number",
							customer.get("number"), "district", customer.get("district"), "city", customer.get("city"),
							"state_abbr", customer.get("state"), "postal_code", customer.get("cep")));

			payload.put("products", items.stream().map(item -> {
				Map<String, Object> product = new HashMap<>(item);
				product.put("unitary_value", toBigDecimal(item.get("price")));
				BigDecimal weightGrams = toBigDecimal(item.get("weight"));
				product.put("weight", weightGrams.divide(new BigDecimal("1000.0"), 3, BigDecimal.ROUND_HALF_UP));
				return product;
			}).collect(Collectors.toList()));

			// Ajustar volumes para KG e dimensões mínimas
			List<Map<String, Object>> volumes = (List<Map<String, Object>>) request.get("volumes");
			if (volumes != null) {
				volumes = volumes.stream().map(volume -> {
					Map<String, Object> newVolume = new HashMap<>(volume);
					BigDecimal weightGrams = toBigDecimal(volume.get("weight"));
					BigDecimal weightKg = weightGrams.divide(new BigDecimal("1000.0"), 3, BigDecimal.ROUND_HALF_UP);
					if (weightKg.compareTo(new BigDecimal("0.100")) < 0)
						weightKg = new BigDecimal("0.100");

					newVolume.put("weight", weightKg);
					newVolume.put("height", Math.max(toBigDecimal(volume.get("height")).doubleValue(), 16.0));
					newVolume.put("width", Math.max(toBigDecimal(volume.get("width")).doubleValue(), 16.0));
					newVolume.put("length", Math.max(toBigDecimal(volume.get("length")).doubleValue(), 16.0));
					return newVolume;
				}).collect(Collectors.toList());
				payload.put("volumes", volumes);
			}

			payload.put("options", Map.of("receipt", false, "own_hand", false));

			// 1. Adicionar ao carrinho
			Map<String, Object> cartResponse = melhorEnvioClient.addToCart(baseUrl, token, payload);
			String labelId = (String) cartResponse.get("id");

			if (labelId == null) {
				return error("Falha ao adicionar etiqueta ao carrinho Melhor Envio");
			}

			return Map.of("shipment_id", labelId, "status", "created");

        } catch (Exception exception) {
            return error("Erro ao criar envio: " + exception.getMessage());
        }
	}

	private Map<String, Object> executeCreateReverseLabel(Map<String, Object> request, Map<String, Object> config) {
		try {
			String providerName = "Melhor Envio";
			String token = authService.getValidToken(providerName);
			String baseUrl = authService.getBaseUrl(providerName);

			Map<String, Object> seller = (Map<String, Object>) config.get("seller");
			Map<String, Object> customer = (Map<String, Object>) request.get("customer");
			List<Map<String, Object>> items = (List<Map<String, Object>>) request.get("items");
			Integer serviceId = (Integer) request.get("serviceId");

			if (seller == null || customer == null || items == null || serviceId == null) {
				return error(
						"Dados insuficientes para gerar logística reversa (seller, customer, items ou serviceId ausentes)");
			}

			BigDecimal insuranceTotal = items.stream()
					.map(item -> {
						Object itemPrice = item.get("price");
						Object itemQuantity = item.get("quantity");
						if (itemPrice instanceof Number priceNum && itemQuantity instanceof Number quantityNum) {
							return BigDecimal.valueOf(priceNum.doubleValue() * quantityNum.doubleValue());
						}
						return BigDecimal.ZERO;
					})
					.reduce(BigDecimal.ZERO, BigDecimal::add);

			Map<String, Object> payload = new HashMap<>();
			payload.put("service", serviceId);
			payload.put("agency", request.get("agency"));
			payload.put("new_sender_mail", customer.get("email"));
			payload.put("new_sender_phone", customer.get("phone"));
			payload.put("insurance_value", insuranceTotal.doubleValue());

			// Remetente (Cliente — quem devolve)
			payload.put("from",
					Map.of("name", customer.get("name"), "email", customer.get("email"), "phone", customer.get("phone"),
							"document", customer.get("document"), "address", customer.get("address"), "number",
							customer.get("number"), "district", customer.get("district"), "city", customer.get("city"),
							"state_abbr", customer.get("state"), "postal_code", customer.get("cep")));

			// Destinatário (Vendedor/Ateliê — quem recebe a devolução)
			payload.put("to",
					Map.of("name", seller.get("name"), "email", seller.get("email"), "phone", seller.get("phone"),
							"document", seller.get("document"), "address", seller.get("address"), "number",
							seller.get("number"), "district", seller.get("district"), "city", seller.get("city"),
							"state_abbr", seller.get("state"), "postal_code", seller.get("cep")));

			payload.put("products", items.stream().map(item -> {
				Map<String, Object> product = new HashMap<>(item);
				product.put("unitary_value", toBigDecimal(item.get("price")));
				return product;
			}).collect(Collectors.toList()));

			// A doc da API exige "package" (objeto único, não array) em vez de "volumes"
			List<Map<String, Object>> volumesRev = (List<Map<String, Object>>) request.get("volumes");
			if (volumesRev != null && !volumesRev.isEmpty()) {
				Map<String, Object> firstVolume = volumesRev.get(0);
				BigDecimal weightGrams = toBigDecimal(firstVolume.get("weight"));
				BigDecimal weightKg = weightGrams.divide(new BigDecimal("1000.0"), 3, BigDecimal.ROUND_HALF_UP);
				if (weightKg.compareTo(new BigDecimal("0.100")) < 0) {
					weightKg = new BigDecimal("0.100");
				}
				payload.put("package", Map.of(
						"weight", weightKg.doubleValue(),
						"height", Math.max(toBigDecimal(firstVolume.get("height")).doubleValue(), 16.0),
						"width", Math.max(toBigDecimal(firstVolume.get("width")).doubleValue(), 16.0),
						"length", Math.max(toBigDecimal(firstVolume.get("length")).doubleValue(), 16.0)));
			}

			payload.put("options", List.of(Map.of("receipt", false, "own_hand", false, "reverse", true)));

			Map<String, Object> cartResponse = melhorEnvioClient.addReverseToCart(baseUrl, token, payload);
			String labelId = (String) cartResponse.get("id");

			if (labelId == null) {
				return error("Falha ao adicionar etiqueta de reversa ao carrinho Melhor Envio");
			}

			Map<String, Object> checkoutPayload = Map.of("orders", List.of(labelId));
			melhorEnvioClient.checkout(baseUrl, token, checkoutPayload);

			return Map.of("label_id", labelId, "status", "pending");

        } catch (Exception exception) {
            return error("Erro ao gerar logística reversa: " + exception.getMessage());
        }
	}

	private Map<String, Object> executeCalculate(Map<String, Object> request, Map<String, Object> config) {
		try {
			String providerName = "Melhor Envio";
			String token = authService.getValidToken(providerName);
			String baseUrl = authService.getBaseUrl(providerName);

			String originZipCode = DriverConfigReader.requireString(config, "zipCode");
			log.info(" Melhor Envio - CEP de origem: {}", originZipCode);

			String destinationZipCode = (String) request.get("cep");
			List<Map<String, Object>> items = (List<Map<String, Object>>) request.getOrDefault("items",
					java.util.Collections.emptyList());

			if (items.isEmpty())
				return error("Carrinho vazio");

			List<Map<String, Object>> productsPayload = new java.util.ArrayList<>();
			BigDecimal totalWeightGrams = BigDecimal.ZERO;

			List rawItems = (List) items;
			for (Object itemObj : rawItems) {
				UUID productId = null;
				int quantity = 1;

				if (itemObj instanceof Map) {
					Map itemMap = (Map) itemObj;
					Object productIdObj = itemMap.get("productId");
					productId = (productIdObj instanceof UUID)
							? (UUID) productIdObj
							: UUID.fromString(productIdObj.toString());
					Object quantityValue = itemMap.get("quantity");
					quantity = (quantityValue instanceof Number) ? ((Number) quantityValue).intValue() : 1;
				} else {
					try {
						productId = (UUID) itemObj.getClass().getMethod("getProductId").invoke(itemObj);
						Object quantityObj = itemObj.getClass().getMethod("getQuantity").invoke(itemObj);
						quantity = (quantityObj instanceof Number carrierName) ? carrierName.intValue() : 1;
					} catch (Exception reflectionException) {
					}
				}

				if (productId != null) {
					ProductEntity product = productRepository.findById(productId).orElse(null);
					if (product != null) {
						BigDecimal weight = product.getWeight() != null ? product.getWeight() : BigDecimal.ZERO;
						BigDecimal height = product.getHeight() != null && product.getHeight().doubleValue() > 0
								? product.getHeight()
								: new BigDecimal("16.0");
						BigDecimal width = product.getWidth() != null && product.getWidth().doubleValue() > 0
								? product.getWidth()
								: new BigDecimal("16.0");
						BigDecimal length = product.getLength() != null && product.getLength().doubleValue() > 0
								? product.getLength()
								: new BigDecimal("16.0");

						BigDecimal weightKg = weight.divide(new BigDecimal("1000.0"), 3, BigDecimal.ROUND_HALF_UP);
						if (weightKg.compareTo(new BigDecimal("0.100")) < 0) {
							weightKg = new BigDecimal("0.100");
						}

						totalWeightGrams = totalWeightGrams.add(weight.multiply(new BigDecimal(quantity)));

						Map<String, Object> productEntry = new HashMap<>();
						productEntry.put("id", productId.toString());
						productEntry.put("width", width.setScale(0, BigDecimal.ROUND_HALF_UP).intValue());
						productEntry.put("height", height.setScale(0, BigDecimal.ROUND_HALF_UP).intValue());
						productEntry.put("length", length.setScale(0, BigDecimal.ROUND_HALF_UP).intValue());
						productEntry.put("weight", weightKg);
						productEntry.put("insurance_value", product.getPrice() != null ? product.getPrice().doubleValue() : 0.0);
						productEntry.put("quantity", quantity);
						productsPayload.add(productEntry);

						log.info(" Item: {}, Peso Unit (kg): {}, Dimensoes (cm): {}x{}x{}, Qtd: {}",
								product.getTitle(), weightKg, width, height, length, quantity);
					} else {
						log.warn(" Produto ID {} nao encontrado para calculo de frete.", productId);
					}
				}
			}

			log.info(" Total de produtos individuais: {}, Peso Total (g): {}",
					productsPayload.size(), totalWeightGrams);

			List<Map<String, Object>> consolidatedVolumes;
			try {
				consolidatedVolumes = consolidateIntoVolumes(productsPayload);
			} catch (IllegalStateException weightException) {
				// Peso excede limite de 30kg por volume
				return error(weightException.getMessage());
			}

			Map<String, Object> apiRequest = new HashMap<>();
			apiRequest.put("from", Map.of("postal_code", originZipCode));
			apiRequest.put("to", Map.of("postal_code", destinationZipCode));
			apiRequest.put("products", consolidatedVolumes);

			// M1 — Filter by specific service IDs if provided in the request
			if (request.containsKey("services")) {
				Object services = request.get("services");
				if (services instanceof String) {
					apiRequest.put("services", services);
				} else if (services instanceof List) {
					apiRequest.put("services", String.join(",",
							((List<?>) services).stream().map(Object::toString).collect(Collectors.toList())));
				}
			}

			// M2 — Pass receipt/own_hand options from request if present
			Map<String, Object> calcOptions = new HashMap<>();
			if (request.containsKey("receipt")) {
				calcOptions.put("receipt", request.get("receipt"));
			}
			if (request.containsKey("own_hand")) {
				calcOptions.put("own_hand", request.get("own_hand"));
			}
			if (!calcOptions.isEmpty()) {
				apiRequest.put("options", calcOptions);
			}

			log.info(" Melhor Envio - Volumes consolidados ({}) para API: {}", consolidatedVolumes.size(), apiRequest);

			List<Map<String, Object>> responses = melhorEnvioClient.calculate(baseUrl, token, apiRequest);
			log.info(" Melhor Envio - Respostas recebidas ({}): {}", responses.size(),
					responses.stream().map(apiResponse -> apiResponse.get("name")).collect(Collectors.toList()));

			BigDecimal subtotal = DriverConfigReader.requireMoney(request.get("subtotal"), "subtotal");

			Map<String, Object> rules = (Map<String, Object>) config.get("rules");

        List<Map<String, Object>> filtered = responses.stream().filter(apiResponse -> apiResponse.get("error") == null)
            .filter(apiResponse -> apiResponse.get("price") != null).map(apiResponse -> {
                Map<String, Object> option = new HashMap<>();
                String name = apiResponse.get("name").toString();

                if (apiResponse.get("company") instanceof Map) {
                    Map<String, Object> company = (Map<String, Object>) apiResponse.get("company");
                if (company.get("name") != null) {
                    String companyName = company.get("name").toString();
                    if (!name.toLowerCase().contains(companyName.toLowerCase())) {
                        name = companyName + " " + name;
                    }
                }
            }

            BigDecimal originalPrice = toBigDecimal(
                apiResponse.getOrDefault("custom_price", apiResponse.get("price")));
            Object rawDeliveryTime = apiResponse.getOrDefault(
                "custom_delivery_time", apiResponse.get("delivery_time"));

            // Generate deterministic fallback id when API returns null
            String optionId;
            Object rawId = apiResponse.get("id");
            if (rawId == null || rawId.toString().isBlank()) {
                optionId = "hash_" + Integer.toHexString(name.hashCode());
            } else {
                optionId = rawId.toString();
            }

            boolean isFree = false;
            if (rules != null && !rules.isEmpty()) {
                RouteContext routeCtx = new RouteContext("BR", destinationZipCode, subtotal, request);
                isFree = rules.values().stream().map(Object::toString)
                    .anyMatch(spel -> ruleMatcher.matches(routeCtx, spel).matched());
            }

            option.put("name", name);
            option.put("price", isFree ? BigDecimal.ZERO : originalPrice);
            option.put("original_price", originalPrice);
            option.put("delivery_time", rawDeliveryTime);
            option.put("id", optionId);
            option.put("free_shipping", isFree);
						return option;
					}).collect(Collectors.toList());

			if (filtered.isEmpty())
				return error("Nenhuma transportadora disponível");

			Map<String, Object> best = filtered.get(0);
			Map<String, Object> result = new HashMap<>();
			result.put("provider", best.get("name"));
			result.put("cost", best.get("price"));
			result.put("eligible", true);
			result.put("free_shipping", false);
			result.put("options", filtered);

			return result;

        } catch (Exception exception) {
            log.error(" Erro no calculo de frete Melhor Envio: {}", exception.getMessage(), exception);
            return error(exception.getMessage());
        }
	}

	/**
	 * Splits products into volumes respecting the API max weight per volume (30kg).
	 * Each volume is filled greedily until adding the next item would exceed
	 * the limit. If a single item already exceeds 30kg alone, it goes in its own volume.
	 *
	 * @param productsPayload product entries with weight, dimensions, insurance
	 * @return list of volume entries with id, dimensions, weight, insurance_value
	 */
	private List<Map<String, Object>> consolidateIntoVolumes(List<Map<String, Object>> productsPayload) {
		final BigDecimal maxKgPerVolume = new BigDecimal("30.0");

		List<Map<String, Object>> volumes = new java.util.ArrayList<>();
		List<Map<String, Object>> remaining = new java.util.ArrayList<>(productsPayload);

		while (!remaining.isEmpty()) {
			BigDecimal volWeight = BigDecimal.ZERO;
			BigDecimal volInsurance = BigDecimal.ZERO;
			List<Map<String, Object>> volItems = new java.util.ArrayList<>();

			java.util.Iterator<Map<String, Object>> iter = remaining.iterator();
			while (iter.hasNext()) {
				Map<String, Object> product = iter.next();
				BigDecimal unitWeight = (BigDecimal) product.get("weight");
				int quantity = ((Number) product.get("quantity")).intValue();
				BigDecimal itemTotalWeight = unitWeight.multiply(new BigDecimal(quantity));

				if (volWeight.add(itemTotalWeight).compareTo(maxKgPerVolume) <= 0) {
					volWeight = volWeight.add(itemTotalWeight);
					volInsurance = volInsurance.add(safeInsuranceValue(product, quantity));
					Map<String, Object> itemCopy = new HashMap<>(product);
					volItems.add(itemCopy);
					iter.remove();
				}
			}

			if (volItems.isEmpty() && !remaining.isEmpty()) {
				// Nenhum item coube no volume atual.
				// Verifica se o primeiro item sozinho excede 30kg.
				Map<String, Object> product = remaining.get(0);
				BigDecimal unitWeight = (BigDecimal) product.get("weight");
				int quantity = ((Number) product.get("quantity")).intValue();
				BigDecimal itemTotalWeight = unitWeight.multiply(new BigDecimal(quantity));
				
				if (itemTotalWeight.compareTo(maxKgPerVolume) > 0) {
					// Item sozinho excede 30kg -> lanca excecao para propagar erro
					throw new IllegalStateException("Peso do item (" + itemTotalWeight.setScale(1, BigDecimal.ROUND_HALF_UP) + "kg) excede limite de 30kg por volume");
				}
				
				// Item cabe sozinho (<=30kg), mas nao coube no volume anterior
				// Forca adicao em volume proprio
				product = remaining.remove(0);
				volWeight = itemTotalWeight;
				volInsurance = safeInsuranceValue(product, quantity);
				volItems.add(product);
			}

			if (volWeight.signum() == 0)
				continue;

			int bagW, bagH, bagL;
			int firstW = Integer.parseInt(String.valueOf(volItems.get(0).get("width")));
			int firstH = Integer.parseInt(String.valueOf(volItems.get(0).get("height")));
			int firstL = Integer.parseInt(String.valueOf(volItems.get(0).get("length")));

			boolean sameDimensions = true;
			for (Map<String, Object> item : volItems) {
				int itemW = Integer.parseInt(String.valueOf(item.get("width")));
				int itemH = Integer.parseInt(String.valueOf(item.get("height")));
				int itemL = Integer.parseInt(String.valueOf(item.get("length")));
				if (itemW != firstW || itemH != firstH || itemL != firstL) {
					sameDimensions = false;
					break;
				}
			}

			if (sameDimensions) {
				int totalQty = volItems.stream()
						.mapToInt(item -> ((Number) item.get("quantity")).intValue())
						.sum();
				int[] dims = estimateBoxDimensions(totalQty, firstW, firstH, firstL);
				bagW = dims[0];
				bagH = dims[1];
				bagL = dims[2];
			} else {
				int[] dims = estimateMixedBoxDimensions(volItems);
				bagW = dims[0];
				bagH = dims[1];
				bagL = dims[2];
			}

			Map<String, Object> volumeEntry = new HashMap<>();
			volumeEntry.put("id", "volume-" + (volumes.size() + 1));
			volumeEntry.put("width", bagW);
			volumeEntry.put("height", bagH);
			volumeEntry.put("length", bagL);
			volumeEntry.put("weight", volWeight.setScale(3, BigDecimal.ROUND_HALF_UP));
			volumeEntry.put("insurance_value", volInsurance.doubleValue());
			volumeEntry.put("quantity", 1);
			volumes.add(volumeEntry);

			log.info(" Volume {}: {}kg, dimensoes: {}x{}x{}cm",
					(volumes.size()), volWeight.setScale(1, BigDecimal.ROUND_HALF_UP), bagW, bagH, bagL);
		}

		return volumes;
	}

	/**
	 * Safely extracts insurance value. Returns zero if null, blank, or unparseable.
	 *
	 * @param product   product map with optional "insurance_value" key
	 * @param quantity  item quantity
	 * @return insurance value multiplied by quantity, or BigDecimal.ZERO
	 */
	private BigDecimal safeInsuranceValue(Map<String, Object> product, int quantity) {
		Object rawValue = product.get("insurance_value");
		if (rawValue == null || rawValue.toString().isBlank()) {
			return BigDecimal.ZERO;
		}
		try {
			return new BigDecimal(rawValue.toString()).multiply(new BigDecimal(quantity));
		} catch (NumberFormatException exception) {
			return BigDecimal.ZERO;
		}
	}

	private int[] estimateBoxDimensions(int quantity, int width, int height, int length) {
		return BoxDimensionCalculator.estimateBoxDimensions(quantity, width, height, length);
	}

	private int[] estimateMixedBoxDimensions(List<Map<String, Object>> items) {
		return BoxDimensionCalculator.estimateMixedBoxDimensions(items);
	}

	private BigDecimal toBigDecimal(Object value) {
		if (value == null)
			return BigDecimal.ZERO;
		if (value instanceof BigDecimal)
			return (BigDecimal) value;
		try {
			return new BigDecimal(value.toString());
        } catch (Exception conversionException) {
            return BigDecimal.ZERO;
        }
	}

	private Map<String, Object> error(String errorMessage) {
		return Map.of("error", true, "error_message", errorMessage);
	}
}
