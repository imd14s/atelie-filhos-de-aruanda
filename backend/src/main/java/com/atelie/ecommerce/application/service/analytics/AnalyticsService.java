package com.atelie.ecommerce.application.service.analytics;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import com.atelie.ecommerce.application.dto.analytics.AnalyticsEventMetadata;
import com.atelie.ecommerce.domain.analytics.model.CustomerCartItem;
import com.atelie.ecommerce.domain.analytics.model.CustomerFavoriteItem;
import com.atelie.ecommerce.domain.analytics.model.CustomerProfileResponse;
import com.atelie.ecommerce.domain.analytics.model.DashboardMetricsResponse;
import com.atelie.ecommerce.domain.analytics.model.DemographicMetricsResponse;
import com.atelie.ecommerce.domain.analytics.model.FunnelMetricsResponse;
import com.atelie.ecommerce.domain.analytics.model.PerformanceMetricsResponse;
import com.atelie.ecommerce.domain.analytics.model.ProductPerformanceResponse;
import com.atelie.ecommerce.domain.analytics.model.RetentionMetricsResponse;
import com.atelie.ecommerce.domain.order.model.Order;
import com.atelie.ecommerce.domain.order.model.OrderStatus;
import com.atelie.ecommerce.domain.order.repository.OrderRepository;
import com.atelie.ecommerce.infrastructure.persistence.analytics.entity.AnalyticsEventEntity;
import com.atelie.ecommerce.infrastructure.persistence.analytics.repository.JpaAnalyticsEventRepository;
import com.atelie.ecommerce.infrastructure.persistence.auth.JpaUserRepository;
import com.atelie.ecommerce.infrastructure.persistence.auth.entity.UserEntity;
import com.atelie.ecommerce.infrastructure.persistence.cart.JpaCartRepository;
import com.atelie.ecommerce.infrastructure.persistence.marketing.JpaProductFavoriteRepository;
import com.atelie.ecommerce.infrastructure.persistence.marketing.JpaProductViewHistoryRepository;
import com.atelie.ecommerce.infrastructure.persistence.order.JpaOrderItemRepository;
import com.atelie.ecommerce.infrastructure.persistence.order.JpaOrderRepository;
import com.atelie.ecommerce.infrastructure.persistence.order.OrderEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductRepository;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;

@Service
@org.springframework.transaction.annotation.Transactional(readOnly = true)
public class AnalyticsService {

	private final OrderRepository orderRepository;
	private final JpaProductRepository productRepository;
	private final JpaOrderItemRepository orderItemRepository;
	private final JpaOrderRepository orderJpaRepository;
	private final JpaCartRepository cartRepository;
	private final JpaProductViewHistoryRepository viewHistoryRepository;
	private final JpaUserRepository userRepository;
	private final JpaProductFavoriteRepository favoriteRepository;
	private final JpaAnalyticsEventRepository analyticsEventRepository;
	private final com.atelie.ecommerce.infrastructure.persistence.product.JpaProductVariantRepository variantRepository;
	private final MeterRegistry meterRegistry;

	public AnalyticsService(OrderRepository orderRepository, JpaProductRepository productRepository,
			JpaOrderItemRepository orderItemRepository, JpaOrderRepository orderJpaRepository,
			JpaCartRepository cartRepository, JpaProductViewHistoryRepository viewHistoryRepository,
			JpaUserRepository userRepository, JpaProductFavoriteRepository favoriteRepository,
			JpaAnalyticsEventRepository analyticsEventRepository,
			com.atelie.ecommerce.infrastructure.persistence.product.JpaProductVariantRepository variantRepository,
			MeterRegistry meterRegistry) {
		this.orderRepository = orderRepository;
		this.productRepository = productRepository;
		this.orderItemRepository = orderItemRepository;
		this.orderJpaRepository = orderJpaRepository;
		this.cartRepository = cartRepository;
		this.viewHistoryRepository = viewHistoryRepository;
		this.userRepository = userRepository;
		this.favoriteRepository = favoriteRepository;
		this.analyticsEventRepository = analyticsEventRepository;
		this.variantRepository = variantRepository;
		this.meterRegistry = meterRegistry;
	}

	// ==================== DASHBOARD OVERVIEW ====================

	public DashboardMetricsResponse getDashboardMetrics(String period) {
		int days = parsePeriod(period);
		OffsetDateTime startDate = OffsetDateTime.now().minusDays(days);

		long activeProducts = productRepository.countByActiveTrue();

		List<Order> periodOrders = orderRepository.findByCreatedAtAfter(startDate);

        List<Order> validOrders = periodOrders.stream().filter(customerOrder -> {
            if (customerOrder.getStatus() == null)
                return false;
            String safeStatus = OrderStatus.fromSafeString(customerOrder.getStatus().name()).name();
            return "PAID".equals(safeStatus) || "SHIPPED".equals(safeStatus) || "DELIVERED".equals(safeStatus);
        }).collect(Collectors.toList());

        BigDecimal totalSales = validOrders.stream().map(customerOrder -> {
            BigDecimal subtotal = customerOrder.getTotalAmount() != null ? customerOrder.getTotalAmount() : BigDecimal.ZERO;
            BigDecimal shipping = customerOrder.getShippingCost() != null ? customerOrder.getShippingCost() : BigDecimal.ZERO;
            BigDecimal discount = customerOrder.getDiscount() != null ? customerOrder.getDiscount() : BigDecimal.ZERO;
            return subtotal.add(shipping).subtract(discount);
        }).reduce(BigDecimal.ZERO, BigDecimal::add);

		long totalOrdersCount = validOrders.size();

		BigDecimal averageTicket = totalOrdersCount > 0
				? totalSales.divide(BigDecimal.valueOf(totalOrdersCount), 2, RoundingMode.HALF_UP)
				: BigDecimal.ZERO;

        Map<String, BigDecimal> salesByDateMap;
        try {
            salesByDateMap = validOrders.stream()
                .filter(customerOrder -> customerOrder.getCreatedAt() != null)
                .collect(Collectors.groupingBy(
                    customerOrder -> customerOrder.getCreatedAt().format(DateTimeFormatter.ofPattern("dd/MM")),
                    Collectors.reducing(BigDecimal.ZERO, 
                        customerOrder -> customerOrder.getTotalAmount() != null ? customerOrder.getTotalAmount() : BigDecimal.ZERO, 
                        BigDecimal::add)
                ));
        } catch (Exception exception) {
            salesByDateMap = Map.of();
        }

		List<DashboardMetricsResponse.SalesByDate> salesByDate = salesByDateMap.entrySet().stream()
				.map(entry -> new DashboardMetricsResponse.SalesByDate(entry.getKey(), entry.getValue()))
				.sorted(Comparator.comparing(DashboardMetricsResponse.SalesByDate::date)).collect(Collectors.toList());

        List<Object[]> rawTopProducts;
        try {
            rawTopProducts = orderItemRepository.findTopSellingProductsRaw(startDate, PageRequest.of(0, 5));
        } catch (Exception exception) {
            rawTopProducts = List.of();
        }

		List<DashboardMetricsResponse.TopProduct> topProducts = rawTopProducts.stream()
				.filter(resultRow -> resultRow != null && resultRow.length >= 2).map(resultRow -> {
					String name = resultRow[0] != null ? resultRow[0].toString() : "Produto Desconhecido";
					Object quantityObj = resultRow[1];
					int quantity = 0;
					if (quantityObj instanceof Number) {
						quantity = ((Number) quantityObj).intValue();
					} else if (quantityObj != null) {
						try {
							quantity = Integer.parseInt(quantityObj.toString());
						} catch (NumberFormatException exception) {
							quantity = 0;
						}
					}
					return new DashboardMetricsResponse.TopProduct(name, quantity);
				}).collect(Collectors.toList());

		return new DashboardMetricsResponse(totalSales, totalOrdersCount, averageTicket, activeProducts, salesByDate,
				topProducts);
	}

	// ==================== FUNIL DE CONVERSÃO ====================

	public FunnelMetricsResponse getFunnelMetrics(String period) {
		int days = parsePeriod(period);
		OffsetDateTime startDate = OffsetDateTime.now().minusDays(days);
		LocalDateTime localStart = startDate.toLocalDateTime();

		// Agora usamos contagem de eventos reais para maior precisão
		long productViews = analyticsEventRepository.countByEventTypeAndCreatedAtAfter("VIEW", localStart);
		long cartsCreated = analyticsEventRepository.countByEventTypeAndCreatedAtAfter("CART_ADD", localStart);
		long allOrders = orderJpaRepository.countAllOrdersAfter(startDate);
		long paidOrders = orderJpaRepository.countPaidOrdersAfter(startDate);

		BigDecimal conversionRate = productViews > 0
				? BigDecimal.valueOf(paidOrders).multiply(BigDecimal.valueOf(100))
						.divide(BigDecimal.valueOf(productViews), 2, RoundingMode.HALF_UP)
				: BigDecimal.ZERO;

		return new FunnelMetricsResponse(productViews, cartsCreated, allOrders, paidOrders, conversionRate);
	}

	// ==================== RETENÇÃO E SAÚDE FINANCEIRA ====================

	public RetentionMetricsResponse getRetentionMetrics() {
		BigDecimal totalRevenue = orderJpaRepository.sumTotalSales();
		if (totalRevenue == null) {
			totalRevenue = BigDecimal.ZERO;
		}
		long totalCustomers = orderJpaRepository.countDistinctCustomers();
		long returningCustomers = orderJpaRepository.countReturningCustomers();

		BigDecimal returningRate = totalCustomers > 0
				? BigDecimal.valueOf(returningCustomers)
						.divide(BigDecimal.valueOf(totalCustomers), 4, RoundingMode.HALF_UP)
						.multiply(BigDecimal.valueOf(100)).setScale(2, RoundingMode.HALF_UP)
				: BigDecimal.ZERO;

		BigDecimal lifetimeValue = totalCustomers > 0
				? totalRevenue.divide(BigDecimal.valueOf(totalCustomers), 2, RoundingMode.HALF_UP)
				: BigDecimal.ZERO;

		BigDecimal averageTicket = BigDecimal.ZERO;
		long totalOrders = orderJpaRepository
				.countByStatusNot(com.atelie.ecommerce.domain.order.model.OrderStatus.CANCELED);
		if (totalOrders > 0) {
			averageTicket = totalRevenue.divide(BigDecimal.valueOf(totalOrders), 2, RoundingMode.HALF_UP);
		}

		return new RetentionMetricsResponse(totalRevenue, averageTicket, totalCustomers, returningCustomers,
				returningRate, lifetimeValue);
	}

	// ==================== PERFIL DE CLIENTE (CRM) ====================

	public CustomerProfileResponse getCustomerProfile(String query) {
		// Tenta encontrar pelo email primeiro, depois pelo nome
		UserEntity user = userRepository.findByEmail(query.trim()).orElse(null);

		List<OrderEntity> orders;
		if (user != null) {
			orders = orderJpaRepository.findDistinctByUserIdOrderByCreatedAtDesc(user.getId());
		} else {
			// Buscar por nome
			orders = orderJpaRepository.findDistinctByUserNameContainingOrderByCreatedAtDesc(query.trim());
			if (!orders.isEmpty() && orders.get(0).getUser() != null) {
				user = orders.get(0).getUser();
			}
		}

		if (user == null) {
			return null;
		}

        BigDecimal totalSpent = orders.stream().filter(customerOrder -> !OrderStatus.CANCELED.equals(customerOrder.getStatus())).map(customerOrder -> {
            BigDecimal subtotal = customerOrder.getTotalAmount() != null ? customerOrder.getTotalAmount() : BigDecimal.ZERO;
            BigDecimal shipping = customerOrder.getShippingCost() != null ? customerOrder.getShippingCost() : BigDecimal.ZERO;
            BigDecimal discount = customerOrder.getDiscount() != null ? customerOrder.getDiscount() : BigDecimal.ZERO;
            return subtotal.add(shipping).subtract(discount);
        }).reduce(BigDecimal.ZERO, BigDecimal::add);

        long validOrderCount = orders.stream().filter(customerOrder -> !OrderStatus.CANCELED.equals(customerOrder.getStatus())).count();

        BigDecimal avgTicket = validOrderCount > 0
            ? totalSpent.divide(BigDecimal.valueOf(validOrderCount), 2, RoundingMode.HALF_UP)
            : BigDecimal.ZERO;

        DateTimeFormatter dateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")
            .withZone(ZoneId.systemDefault());

        List<CustomerProfileResponse.CustomerOrder> recentOrders = orders.stream().limit(20)
            .map(customerOrder -> new CustomerProfileResponse.CustomerOrder(customerOrder.getId().toString(),
                customerOrder.getCreatedAt() != null ? dateTimeFormatter.format(customerOrder.getCreatedAt()) : "—",
                (customerOrder.getStatus() != null ? customerOrder.getStatus().name() : "PENDING"),
                customerOrder.getTotalAmount() != null ? customerOrder.getTotalAmount() : BigDecimal.ZERO,
                customerOrder.getItems() != null ? customerOrder.getItems().size() : 0,
                customerOrder.getDiscount() != null ? customerOrder.getDiscount() : BigDecimal.ZERO,
                customerOrder.getShippingCost() != null ? customerOrder.getShippingCost() : BigDecimal.ZERO))
            .collect(Collectors.toList());

		String memberSince = user.getCreatedAt() != null ? dateTimeFormatter.format(user.getCreatedAt()) : "—";

		// Favoritos
    List<CustomerFavoriteItem> favoritedItems = favoriteRepository
        .findDistinctByUserId(user.getId()).stream().map(favoriteProduct -> new CustomerFavoriteItem(favoriteProduct.getProduct().getId(),
        favoriteProduct.getProduct().getName(), favoriteProduct.getProduct().getPrice(), favoriteProduct.getProduct().getFirstImageUrl()))
				.collect(Collectors.toList());

    List<CustomerCartItem> currentCart = cartRepository.findByUserId(user.getId()).map(customer -> customer.getItems().stream()
        .map(itemIndex -> new CustomerCartItem(itemIndex.getProduct().getId(), itemIndex.getProduct().getName(), itemIndex.getQuantity(),
            itemIndex.getProduct().getPrice(), itemIndex.getVariant() != null ? itemIndex.getVariant().getName() : null,
            itemIndex.getProduct().getFirstImageUrl()))
				.collect(Collectors.toList())).orElse(List.of());

		// Histórico de Visualizações
		List<CustomerFavoriteItem> recentViews = viewHistoryRepository.findByUserIdOrderByViewedAtDesc(user.getId())
            .stream().limit(10).map(productView -> new CustomerFavoriteItem(productView.getProduct().getId(), productView.getProduct().getName(),
                productView.getProduct().getPrice(), productView.getProduct().getFirstImageUrl()))
				.collect(Collectors.toList());

		return new CustomerProfileResponse(user.getId().toString(), user.getName(), user.getEmail(), memberSince,
				totalSpent, validOrderCount, avgTicket, recentOrders, favoritedItems, currentCart, recentViews);
	}

	// ==================== PERFORMANCE ====================

	public PerformanceMetricsResponse getPerformanceMetrics() {
		Counter counter4xx = meterRegistry.find("api.errors.4xx").counter();
		Counter counter5xx = meterRegistry.find("api.errors.5xx").counter();

		long errors4xx = counter4xx != null ? (long) counter4xx.count() : 0;
		long errors5xx = counter5xx != null ? (long) counter5xx.count() : 0;

		// Total de requisições HTTP rastreadas pelo Actuator (http.server.requests)
		Timer httpTimer = meterRegistry.find("http.server.requests").timer();
		long totalRequests = httpTimer != null ? httpTimer.count() : 0;
		double avgMs = httpTimer != null && httpTimer.count() > 0
				? httpTimer.mean(java.util.concurrent.TimeUnit.MILLISECONDS)
				: 0.0;

		BigDecimal errorRate = totalRequests > 0
				? BigDecimal.valueOf(errors4xx + errors5xx)
						.divide(BigDecimal.valueOf(totalRequests), 4, RoundingMode.HALF_UP)
						.multiply(BigDecimal.valueOf(100)).setScale(2, RoundingMode.HALF_UP)
				: BigDecimal.ZERO;

		// Uptime em segundos desde a JVM
		long uptimeMs = java.lang.management.ManagementFactory.getRuntimeMXBean().getUptime();
		long uptimeSec = uptimeMs / 1000;

		return new PerformanceMetricsResponse(totalRequests, errors4xx, errors5xx, errorRate,
				BigDecimal.valueOf(avgMs).setScale(2, RoundingMode.HALF_UP), uptimeSec);
	}

	// ==================== PRODUCT PERFORMANCE ====================

	/**
	 * Retrieves performance metrics for products and their variants.
	 * If a product has variants, metrics are generated for each variant separately.
	 * If a product has no variants, it fallbacks to product-level metrics (compatibility with existing tests).
	 *
	 * @param period The time period to analyze (7d, 30d, 90d).
	 * @return A list of product performance responses sorted by interest score.
	 */
	public List<ProductPerformanceResponse> getProductPerformanceMetrics(String period) {
		LocalDateTime start = getStartDate(period);
		List<AnalyticsEventEntity> events = analyticsEventRepository.findByCreatedAtAfter(start);

		// Group events by variant label for specific variant tracking, and fallback to product ID
		Map<String, Map<String, Long>> statsByLabel = events.stream()
				.filter(event -> event.getMetadata() != null && event.getMetadata().get("label") != null)
				.collect(Collectors.groupingBy(event -> event.getMetadata().get("label").toString(),
						Collectors.groupingBy(AnalyticsEventEntity::getEventType, Collectors.counting())));

		Map<UUID, Map<String, Long>> statsByProduct = events.stream().filter(event -> event.getProduct() != null)
				.collect(Collectors.groupingBy(event -> event.getProduct().getId(),
						Collectors.groupingBy(AnalyticsEventEntity::getEventType, Collectors.counting())));

		return productRepository.findAll().stream().flatMap(product -> {
			// If product has no variants, we maintain the old behavior (required for existing tests)
			if (product.getVariants() == null || product.getVariants().isEmpty()) {
				Map<String, Long> stats = statsByProduct.getOrDefault(product.getId(), Map.of());
				return Stream.of(createPerformanceResponse(product.getId().toString(), product.getName(),
						product.getPrice(), product.getMainImage(), stats));
			}

			// If it has variants, we explode the report to show each variant separately
			return product.getVariants().stream().map(variant -> {
				// Try to get specific stats by label (variant name), otherwise fallback to product total stats
				Map<String, Long> stats = statsByLabel.getOrDefault(variant.getName(),
						statsByProduct.getOrDefault(product.getId(), Map.of()));

				return createPerformanceResponse(variant.getId().toString(), variant.getName(), variant.getPrice(),
						variant.getImageUrl(), stats);
			});
		}).sorted(Comparator.comparing(ProductPerformanceResponse::interestScore).reversed()).limit(20)
				.collect(Collectors.toList());
	}

	/**
	 * Helper method to create a ProductPerformanceResponse from raw metrics.
	 */
	private ProductPerformanceResponse createPerformanceResponse(String id, String name, BigDecimal price,
			String photoUrl, Map<String, Long> stats) {
		long views = stats.getOrDefault("VIEW", 0L);
		long cartAdds = stats.getOrDefault("CART_ADD", 0L);
		long purchases = stats.getOrDefault("PURCHASE", 0L);

		BigDecimal abandonmentRate = cartAdds > 0
				? BigDecimal.valueOf(cartAdds - purchases).divide(BigDecimal.valueOf(cartAdds), 4, RoundingMode.HALF_UP)
						.multiply(BigDecimal.valueOf(100))
				: BigDecimal.ZERO;

		BigDecimal interestScore = BigDecimal.valueOf(views * 1.0 + cartAdds * 3.0 + purchases * 5.0);

		return new ProductPerformanceResponse(id, name, price != null ? price : BigDecimal.ZERO, photoUrl, views,
				cartAdds, purchases, abandonmentRate.setScale(2, RoundingMode.HALF_UP),
				interestScore.setScale(2, RoundingMode.HALF_UP));
	}

	public DemographicMetricsResponse getDemographicMetrics() {
		long totalUsers = userRepository.count();
		List<AnalyticsEventEntity> events = eventsInLast30Days();

        long loggedUsers = events.stream().filter(event -> event.getUser() != null).map(event -> event.getUser().getId()).distinct()
            .count();

        Map<String, Long> devices = events.stream().filter(event -> event.getDeviceType() != null)
            .collect(Collectors.groupingBy(AnalyticsEventEntity::getDeviceType, Collectors.counting()));

        Map<String, Long> locations = events.stream().filter(event -> event.getState() != null)
            .collect(Collectors.groupingBy(AnalyticsEventEntity::getState, Collectors.counting()));

		// FAIXA ETÁRIA E GÊNERO
		Map<String, Long> ageGroups = new java.util.HashMap<>();
		Map<String, Long> genderGroups = new java.util.HashMap<>();

		userRepository.findAll().forEach(user -> {
			// Sexo/Gênero
			if (user.getGender() != null) {
				String genderLabel = user.getGender().equalsIgnoreCase("M")
						? "Masculino"
						: user.getGender().equalsIgnoreCase("F") ? "Feminino" : "Outro";
				genderGroups.put(genderLabel, genderGroups.getOrDefault(genderLabel, 0L) + 1);
			}

			// Idade
			if (user.getBirthDate() != null) {
				int userAge = java.time.Period.between(user.getBirthDate(), java.time.LocalDate.now()).getYears();
				String ageGroup = getAgeGroup(userAge);
				ageGroups.put(ageGroup, ageGroups.getOrDefault(ageGroup, 0L) + 1);
			}
		});

		return new DemographicMetricsResponse(loggedUsers, totalUsers - loggedUsers, devices, locations, ageGroups,
				genderGroups);
	}

	private List<AnalyticsEventEntity> eventsInLast30Days() {
		return analyticsEventRepository.findByCreatedAtAfter(LocalDateTime.now().minusDays(30));
	}

	private String getAgeGroup(int userAge) {
		if (userAge < 18)
			return "Sub-18";
		if (userAge <= 24)
			return "18-24";
		if (userAge <= 34)
			return "25-34";
		if (userAge <= 44)
			return "35-44";
		if (userAge <= 54)
			return "45-54";
		return "55+";
	}

	private LocalDateTime getStartDate(String period) {
		return switch (period) {
			case "7d" -> LocalDateTime.now().minusDays(7);
			case "90d" -> LocalDateTime.now().minusDays(90);
			default -> LocalDateTime.now().minusDays(30);
		};
	}

	/**
	 * Records a new analytics event based on the provided request.
	 * Persists product, variant, and user associations if IDs are provided.
	 *
	 * @param request The event details to record.
	 */
	@org.springframework.transaction.annotation.Transactional
	public void recordEvent(com.atelie.ecommerce.application.dto.analytics.AnalyticsEventRequest request) {
		Map<String, Object> metadataMap = new HashMap<>();
		if (request.metadata() != null) {
			AnalyticsEventMetadata meta = request.metadata();
			if (meta.pagePath() != null)
				metadataMap.put("pagePath", meta.pagePath());
			if (meta.referrer() != null)
				metadataMap.put("referrer", meta.referrer());
			if (meta.label() != null)
				metadataMap.put("label", meta.label());
			if (meta.value() != null)
				metadataMap.put("value", meta.value());
			if (meta.category() != null)
				metadataMap.put("category", meta.category());
		}

		AnalyticsEventEntity event = AnalyticsEventEntity.builder().eventType(request.eventType())
				.sessionId(request.sessionId()).deviceType(request.deviceType()).browser(request.browser())
				.country(request.country()).state(request.state()).city(request.city()).metadata(metadataMap).build();

		if (request.productId() != null) {
			productRepository.findById(request.productId()).ifPresent(event::setProduct);
		}

		if (request.variantId() != null) {
			variantRepository.findById(request.variantId()).ifPresent(event::setVariant);
		}

		if (request.userId() != null) {
			userRepository.findById(request.userId()).ifPresent(event::setUser);
		}

		analyticsEventRepository.save(event);
	}

	// ==================== UTILS ====================

	private int parsePeriod(String period) {
		if ("7d".equals(period))
			return 7;
		if ("90d".equals(period))
			return 90;
		return 30;
	}
}
