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
				// Conversão de peso unitário do produto para KG se estiver vindo em Gramas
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
			Integer serviceId = (Integer) request.get("serviceId"); // Ex: 1 (PAC), 2 (SEDEX)

			if (seller == null || customer == null || items == null || serviceId == null) {
				return error(
						"Dados insuficientes para gerar logística reversa (seller, customer, items ou serviceId ausentes)");
			}

			// Para Logística Reversa:
			// FROM = Customer (Remetente original virou destinatário, mas na reversa ele é
			// o remetente)
			// TO = Seller (Ateliê)
			Map<String, Object> payload = new HashMap<>();
			payload.put("service", serviceId);
			payload.put("agency", request.get("agency")); // Opcional para algumas transportadoras

			// Remetente (Cliente)
			payload.put("from",
					Map.of("name", customer.get("name"), "email", customer.get("email"), "phone", customer.get("phone"),
							"document", customer.get("document"), "address", customer.get("address"), "number",
							customer.get("number"), "district", customer.get("district"), "city", customer.get("city"),
							"state_abbr", customer.get("state"), "postal_code", customer.get("cep")));

			// Destinatário (Vendedor/Ateliê)
			payload.put("to",
					Map.of("name", seller.get("name"), "email", seller.get("email"), "phone", seller.get("phone"),
							"document", seller.get("document"), "address", seller.get("address"), "number",
							seller.get("number"), "district", seller.get("district"), "city", seller.get("city"),
							"state_abbr", seller.get("state"), "postal_code", seller.get("cep")));

			payload.put("products", items.stream().map(item -> {
				Map<String, Object> product = new HashMap<>(item);
				BigDecimal weightGrams = toBigDecimal(item.get("weight"));
				product.put("weight", weightGrams.divide(new BigDecimal("1000.0"), 3, BigDecimal.ROUND_HALF_UP));
				return product;
			}).collect(Collectors.toList()));

			// Ajustar volumes para Logística Reversa (KG e dimensões mínimas)
			List<Map<String, Object>> volumesRev = (List<Map<String, Object>>) request.get("volumes");
			if (volumesRev != null) {
				volumesRev = volumesRev.stream().map(volume -> {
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
				payload.put("volumes", volumesRev);
			}
			payload.put("options", Map.of("receipt", false, "own_hand", false, "reverse", true));

			// 1. Adicionar ao carrinho
			Map<String, Object> cartResponse = melhorEnvioClient.addToCart(baseUrl, token, payload);
			String labelId = (String) cartResponse.get("id");

			if (labelId == null) {
				return error("Falha ao adicionar etiqueta ao carrinho Melhor Envio");
			}

			// 2. Checkout (Pagamento/Confirmação)
			Map<String, Object> checkoutPayload = Map.of("orders", List.of(labelId));
			melhorEnvioClient.checkout(baseUrl, token, checkoutPayload);

			// 3. Resultado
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
			log.info("[DEBUG] Melhor Envio - CEP de origem: {}", originZipCode);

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

						log.info("[DEBUG] Item: {}, Peso Unit (kg): {}, Dimensões (cm): {}x{}x{}, Qtd: {}",
								product.getTitle(), weightKg, width, height, length, quantity);
					} else {
						log.warn("[DEBUG] Produto ID {} não encontrado para cálculo de frete.", productId);
					}
				}
			}

			log.info("[DEBUG] Total de produtos individuais: {}, Peso Total (g): {}",
					productsPayload.size(), totalWeightGrams);

			List<Map<String, Object>> consolidatedVolumes = consolidateIntoVolumes(productsPayload);

			Map<String, Object> apiRequest = new HashMap<>();
			apiRequest.put("from", Map.of("postal_code", originZipCode));
			apiRequest.put("to", Map.of("postal_code", destinationZipCode));
			apiRequest.put("products", consolidatedVolumes);

			log.info("[DEBUG] Melhor Envio - Volumes consolidados ({}) para API: {}", consolidatedVolumes.size(), apiRequest);

			// 2. Chamada à API
			List<Map<String, Object>> responses = melhorEnvioClient.calculate(baseUrl, token, apiRequest);
			log.info("[DEBUG] Melhor Envio - Respostas recebidas ({}): {}", responses.size(),
					responses.stream()            .map(apiResponse -> apiResponse.get("name")).collect(Collectors.toList()));

			// 3. Filtragem e Aplicação de Regras (Frete Grátis via SpEL)
			BigDecimal subtotal = DriverConfigReader.requireMoney(request.get("subtotal"), "subtotal");

			// Lendo as regras diretamente do config injetado (via configJson do Painel)
			Map<String, Object> rules = (Map<String, Object>) config.get("rules");

        List<Map<String, Object>> filtered = responses.stream().filter(apiResponse -> apiResponse.get("error") == null)
            .filter(apiResponse -> apiResponse.get("price") != null).map(apiResponse -> {
                Map<String, Object> option = new HashMap<>();
                String name = apiResponse.get("name").toString();

                // Prefixar o nome da empresa para melhor legibilidade (ex: "Jadlog .Package")
                if (apiResponse.get("company") instanceof Map) {
                    Map<String, Object> company = (Map<String, Object>) apiResponse.get("company");
                if (company.get("name") != null) {
                    String companyName = company.get("name").toString();
                    if (!name.toLowerCase().contains(companyName.toLowerCase())) {
                        name = companyName + " " + name;
                    }
                }
            }

            BigDecimal originalPrice = toBigDecimal(apiResponse.get("price"));

						boolean isFree = false;
						if (rules != null && !rules.isEmpty()) {
							RouteContext routeCtx = new RouteContext("BR", destinationZipCode, subtotal, request);
							// Se bater em qualquer regra SpEL configurada visualmente, dá frete grátis
							isFree = rules.values().stream().map(Object::toString)
									.anyMatch(spel -> ruleMatcher.matches(routeCtx, spel).matched());
						}

						option.put("name", name);
						option.put("price", isFree ? BigDecimal.ZERO : originalPrice);
						option.put("original_price", originalPrice);
      option.put("delivery_time", apiResponse.get("delivery_time"));
						option.put("free_shipping", isFree);
						return option;
					}).collect(Collectors.toList());

			if (filtered.isEmpty())
				return error("Nenhuma transportadora disponível");

			// Retornamos a primeira opção (ou poderíamos modificar o core para retornar
			// lista)
			// Para manter compatibilidade com ShippingQuoteResponse atual:
			Map<String, Object> best = filtered.get(0);
			Map<String, Object> result = new HashMap<>();
			result.put("provider", best.get("name"));
			result.put("cost", best.get("price"));
			result.put("eligible", true);
			result.put("free_shipping", false); // Regras SpEL serão aplicadas no orquestrador/serviço
			result.put("options", filtered); // Passamos a lista completa para o frontend caso ele suporte

			return result;

        } catch (Exception exception) {
            log.error("[DEBUG] Erro no cálculo de frete Melhor Envio: {}", exception.getMessage(), exception);
            return error(exception.getMessage());
        }
	}

	private List<Map<String, Object>> consolidateIntoVolumes(List<Map<String, Object>> productsPayload) {
		final BigDecimal maxKgPerVolume = new BigDecimal("30.0");

		BigDecimal totalWeightKg = BigDecimal.ZERO;
		for (Map<String, Object> product : productsPayload) {
			BigDecimal weight = (BigDecimal) product.get("weight");
			int quantity = ((Number) product.get("quantity")).intValue();
			totalWeightKg = totalWeightKg.add(weight.multiply(new BigDecimal(quantity)));
		}

		int volumeCount = totalWeightKg.divide(maxKgPerVolume, BigDecimal.ROUND_UP).intValue();
		if (volumeCount < 1)
			volumeCount = 1;

		List<Map<String, Object>> volumes = new java.util.ArrayList<>();
		List<Map<String, Object>> remaining = new java.util.ArrayList<>(productsPayload);

		for (int volumeIdx = 0; volumeIdx < volumeCount; volumeIdx++) {
			BigDecimal volWeight = BigDecimal.ZERO;
			BigDecimal volInsurance = BigDecimal.ZERO;
			List<Map<String, Object>> volItems = new java.util.ArrayList<>();

			java.util.Iterator<Map<String, Object>> iter = remaining.iterator();
			while (iter.hasNext()) {
				Map<String, Object> product = iter.next();
				BigDecimal unitWeight = (BigDecimal) product.get("weight");
				int quantity = ((Number) product.get("quantity")).intValue();
				BigDecimal itemTotalWeight = unitWeight.multiply(new BigDecimal(quantity));

				if (volWeight.add(itemTotalWeight).compareTo(maxKgPerVolume) <= 0 || volWeight.signum() == 0) {
					volWeight = volWeight.add(itemTotalWeight);

					BigDecimal unitInsurance = new BigDecimal(String.valueOf(product.get("insurance_value")));
					volInsurance = volInsurance.add(unitInsurance.multiply(new BigDecimal(quantity)));

					Map<String, Object> itemCopy = new HashMap<>(product);
					volItems.add(itemCopy);
					iter.remove();
				}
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
			volumeEntry.put("id", "volume-" + (volumeIdx + 1));
			volumeEntry.put("width", bagW);
			volumeEntry.put("height", bagH);
			volumeEntry.put("length", bagL);
			volumeEntry.put("weight", volWeight.setScale(3, BigDecimal.ROUND_HALF_UP));
			volumeEntry.put("insurance_value", volInsurance.doubleValue());
			volumeEntry.put("quantity", 1);
			volumes.add(volumeEntry);

			log.info("[DEBUG] Volume {}: {}kg, dimensões: {}x{}x{}cm",
					(volumeIdx + 1), volWeight.setScale(1, BigDecimal.ROUND_HALF_UP), bagW, bagH, bagL);
		}

		return volumes;
	}

	private int[] estimateBoxDimensions(int quantity, int width, int height, int length) {
		int bestVol = Integer.MAX_VALUE;
		int bestW = 16;
		int bestH = 16;
		int bestL = 16;

		int[][] orientations = {
				{ height, width, length },
				{ height, length, width },
				{ width, height, length },
				{ width, length, height },
				{ length, width, height },
				{ length, height, width }
		};

		for (int[] orient : orientations) {
			int hDim = orient[0];
			int wDim = orient[1];
			int lDim = orient[2];

			int maxLayers = Math.min(quantity, 10);
			for (int layers = 1; layers <= maxLayers; layers++) {
				int itemsPerLayer = (int) Math.ceil((double) quantity / layers);
				int cols = (int) Math.ceil(Math.sqrt(itemsPerLayer));
				int rows = (int) Math.ceil((double) itemsPerLayer / cols);

				if (cols * rows * layers < quantity)
					continue;

				int boxW = cols * wDim;
				int boxL = rows * lDim;
				int boxH = layers * hDim;

				boxW = Math.max(boxW, 16);
				boxH = Math.max(boxH, 16);
				boxL = Math.max(boxL, 16);

				int boxVolume = boxW * boxH * boxL;
				if (boxVolume < bestVol) {
					bestVol = boxVolume;
					bestW = boxW;
					bestH = boxH;
					bestL = boxL;
				}
			}
		}

		return new int[]{ bestW, bestH, bestL };
	}

	private int[] estimateMixedBoxDimensions(List<Map<String, Object>> items) {
		long maxVol = 0;
		int repW = 16;
		int repH = 16;
		int repL = 16;
		long totalVolume = 0;
		int totalQuantity = 0;

		for (Map<String, Object> item : items) {
			int itemW = Integer.parseInt(String.valueOf(item.get("width")));
			int itemH = Integer.parseInt(String.valueOf(item.get("height")));
			int itemL = Integer.parseInt(String.valueOf(item.get("length")));
			int itemQty = ((Number) item.get("quantity")).intValue();
			long itemVol = (long) itemW * itemH * itemL * itemQty;
			totalVolume += itemVol;
			totalQuantity += itemQty;

			if (itemVol > maxVol) {
				maxVol = itemVol;
				repW = itemW;
				repH = itemH;
				repL = itemL;
			}
		}

		long repUnitVol = (long) repW * repH * repL;
		int equivQty = (int) Math.ceil((double) totalVolume / repUnitVol);
		if (equivQty < totalQuantity)
			equivQty = totalQuantity;

		return estimateBoxDimensions(equivQty, repW, repH, repL);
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
