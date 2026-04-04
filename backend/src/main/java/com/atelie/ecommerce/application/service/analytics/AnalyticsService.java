package com.atelie.ecommerce.application.service.analytics;

import com.atelie.ecommerce.api.analytics.dto.CustomerCartItem;
import com.atelie.ecommerce.api.analytics.dto.CustomerFavoriteItem;
import com.atelie.ecommerce.api.analytics.dto.DemographicMetricsResponse;
import com.atelie.ecommerce.api.analytics.dto.MetricEntry;
import com.atelie.ecommerce.api.analytics.dto.AnalyticsEventMetadata;
import com.atelie.ecommerce.api.analytics.dto.DashboardMetricsResponse;
import com.atelie.ecommerce.api.analytics.dto.FunnelMetricsResponse;
import com.atelie.ecommerce.api.analytics.dto.ProductPerformanceResponse;
import com.atelie.ecommerce.api.analytics.dto.PerformanceMetricsResponse;
import com.atelie.ecommerce.api.analytics.dto.RetentionMetricsResponse;
import com.atelie.ecommerce.api.analytics.dto.CustomerProfileResponse;
import java.util.ArrayList;
import java.util.HashMap;
import com.atelie.ecommerce.domain.order.model.Order;
import com.atelie.ecommerce.domain.order.model.OrderStatus;
import com.atelie.ecommerce.infrastructure.persistence.auth.JpaUserRepository;
import com.atelie.ecommerce.infrastructure.persistence.auth.entity.UserEntity;
import com.atelie.ecommerce.infrastructure.persistence.cart.JpaCartRepository;
import com.atelie.ecommerce.infrastructure.persistence.analytics.repository.JpaAnalyticsEventRepository;
import com.atelie.ecommerce.infrastructure.persistence.analytics.entity.AnalyticsEventEntity;
import com.atelie.ecommerce.infrastructure.persistence.marketing.JpaProductFavoriteRepository;
import com.atelie.ecommerce.infrastructure.persistence.marketing.JpaProductViewHistoryRepository;
import com.atelie.ecommerce.infrastructure.persistence.order.JpaOrderItemRepository;
import com.atelie.ecommerce.infrastructure.persistence.order.OrderEntity;
import com.atelie.ecommerce.infrastructure.persistence.order.JpaOrderRepository;
import com.atelie.ecommerce.domain.order.repository.OrderRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductRepository;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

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
    private final MeterRegistry meterRegistry;

    public AnalyticsService(OrderRepository orderRepository, JpaProductRepository productRepository,
            JpaOrderItemRepository orderItemRepository, JpaOrderRepository orderJpaRepository,
            JpaCartRepository cartRepository, JpaProductViewHistoryRepository viewHistoryRepository,
            JpaUserRepository userRepository, JpaProductFavoriteRepository favoriteRepository,
            JpaAnalyticsEventRepository analyticsEventRepository,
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
        this.meterRegistry = meterRegistry;
    }

    // ==================== DASHBOARD OVERVIEW ====================

    public DashboardMetricsResponse getDashboardMetrics(String period) {
        int days = parsePeriod(period);
        OffsetDateTime startDate = OffsetDateTime.now().minusDays(days);

        long activeProducts = productRepository.countByActiveTrue();

        List<Order> periodOrders = orderRepository.findByCreatedAtAfter(startDate);

        List<Order> validOrders = periodOrders.stream()
                .filter(o -> OrderStatus.PAID.equals(o.getStatus()) ||
                        OrderStatus.SHIPPED.equals(o.getStatus()) ||
                        OrderStatus.DELIVERED.equals(o.getStatus()))
                .collect(Collectors.toList());

        BigDecimal totalSales = validOrders.stream()
                .map(o -> {
                    BigDecimal subtotal = o.getTotalAmount() != null ? o.getTotalAmount() : BigDecimal.ZERO;
                    BigDecimal shipping = o.getShippingCost() != null ? o.getShippingCost() : BigDecimal.ZERO;
                    BigDecimal discount = o.getDiscount() != null ? o.getDiscount() : BigDecimal.ZERO;
                    return subtotal.add(shipping).subtract(discount);
                })
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        long totalOrdersCount = validOrders.size();

        BigDecimal averageTicket = totalOrdersCount > 0
                ? totalSales.divide(BigDecimal.valueOf(totalOrdersCount), 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;

        Map<String, BigDecimal> salesByDateMap = validOrders.stream()
                .filter(o -> o.getCreatedAt() != null && o.getTotalAmount() != null)
                .collect(Collectors.groupingBy(
                        o -> o.getCreatedAt().format(DateTimeFormatter.ofPattern("dd/MM")),
                        Collectors.reducing(BigDecimal.ZERO, Order::getTotalAmount, BigDecimal::add)));

        List<DashboardMetricsResponse.SalesByDate> salesByDate = salesByDateMap.entrySet().stream()
                .map(e -> new DashboardMetricsResponse.SalesByDate(e.getKey(), e.getValue()))
                .sorted(Comparator.comparing(DashboardMetricsResponse.SalesByDate::date))
                .collect(Collectors.toList());

        List<Object[]> rawTopProducts = orderItemRepository.findTopSellingProductsRaw(startDate,
                PageRequest.of(0, 5));

        List<DashboardMetricsResponse.TopProduct> topProducts = rawTopProducts.stream()
                .filter(row -> row != null && row.length >= 2)
                .map(row -> {
                    String name = row[0] != null ? row[0].toString() : "Produto Desconhecido";
                    int quantity = row[1] != null ? ((Number) row[1]).intValue() : 0;
                    return new DashboardMetricsResponse.TopProduct(name, quantity);
                })
                .collect(Collectors.toList());

        return new DashboardMetricsResponse(
                totalSales,
                totalOrdersCount,
                averageTicket,
                activeProducts,
                salesByDate,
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
                ? BigDecimal.valueOf(paidOrders)
                        .multiply(BigDecimal.valueOf(100))
                        .divide(BigDecimal.valueOf(productViews), 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;

        return new FunnelMetricsResponse(
                productViews,
                cartsCreated,
                allOrders,
                paidOrders,
                conversionRate);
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
                        .multiply(BigDecimal.valueOf(100))
                        .setScale(2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;

        BigDecimal lifetimeValue = totalCustomers > 0
                ? totalRevenue.divide(BigDecimal.valueOf(totalCustomers), 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;

        BigDecimal averageTicket = BigDecimal.ZERO;
        long totalOrders = orderJpaRepository.countByStatusNot(
                com.atelie.ecommerce.domain.order.model.OrderStatus.CANCELED);
        if (totalOrders > 0) {
            averageTicket = totalRevenue.divide(BigDecimal.valueOf(totalOrders), 2, RoundingMode.HALF_UP);
        }

        return new RetentionMetricsResponse(
                averageTicket,
                totalRevenue,
                totalCustomers,
                returningCustomers,
                returningRate,
                lifetimeValue);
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

        BigDecimal totalSpent = orders.stream()
                .filter(o -> !OrderStatus.CANCELED.equals(o.getStatus()))
                .map(o -> {
                    BigDecimal subtotal = o.getTotalAmount() != null ? o.getTotalAmount() : BigDecimal.ZERO;
                    BigDecimal shipping = o.getShippingCost() != null ? o.getShippingCost() : BigDecimal.ZERO;
                    BigDecimal discount = o.getDiscount() != null ? o.getDiscount() : BigDecimal.ZERO;
                    return subtotal.add(shipping).subtract(discount);
                })
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        long validOrderCount = orders.stream()
                .filter(o -> !OrderStatus.CANCELED.equals(o.getStatus()))
                .count();

        BigDecimal avgTicket = validOrderCount > 0
                ? totalSpent.divide(BigDecimal.valueOf(validOrderCount), 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;

        DateTimeFormatter dtf = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")
                .withZone(ZoneId.systemDefault());

        List<CustomerProfileResponse.CustomerOrder> recentOrders = orders.stream()
                .limit(20)
                .map(o -> new CustomerProfileResponse.CustomerOrder(
                        o.getId().toString(),
                        o.getCreatedAt() != null ? dtf.format(o.getCreatedAt()) : "—",
                        (o.getStatus() != null ? o.getStatus().name() : "PENDING"),
                        o.getTotalAmount() != null ? o.getTotalAmount() : BigDecimal.ZERO,
                        o.getItems() != null ? o.getItems().size() : 0,
                        o.getDiscount() != null ? o.getDiscount() : BigDecimal.ZERO,
                        o.getShippingCost() != null ? o.getShippingCost() : BigDecimal.ZERO))
                .collect(Collectors.toList());

        String memberSince = user.getCreatedAt() != null ? dtf.format(user.getCreatedAt()) : "—";

        // Favoritos
        List<CustomerFavoriteItem> favoritedItems = favoriteRepository.findDistinctByUserId(user.getId()).stream()
                .map(f -> new CustomerFavoriteItem(
                        f.getProduct().getId(),
                        f.getProduct().getName(),
                        f.getProduct().getPrice(),
                        f.getProduct().getFirstImageUrl()
                ))
                .collect(Collectors.toList());

        // Carrinho Atual
        List<CustomerCartItem> currentCart = cartRepository.findByUserId(user.getId())
                .map(c -> c.getItems().stream()
                        .map(i -> new CustomerCartItem(
                                i.getProduct().getId(),
                                i.getProduct().getName(),
                                i.getQuantity(),
                                i.getProduct().getPrice(),
                                i.getVariant() != null ? i.getVariant().getName() : null,
                                i.getProduct().getFirstImageUrl()
                        ))
                        .collect(Collectors.toList()))
                .orElse(List.of());

        // Histórico de Visualizações
        List<CustomerFavoriteItem> recentViews = viewHistoryRepository.findByUserIdOrderByViewedAtDesc(user.getId()).stream()
                .limit(10)
                .map(v -> new CustomerFavoriteItem(
                        v.getProduct().getId(),
                        v.getProduct().getName(),
                        v.getProduct().getPrice(),
                        v.getProduct().getFirstImageUrl()
                ))
                .collect(Collectors.toList());

        return new CustomerProfileResponse(
                user.getId().toString(),
                user.getName(),
                user.getEmail(),
                memberSince,
                totalSpent,
                validOrderCount,
                avgTicket,
                recentOrders,
                favoritedItems,
                currentCart,
                recentViews);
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
                        .multiply(BigDecimal.valueOf(100))
                        .setScale(2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;

        // Uptime em segundos desde a JVM
        long uptimeMs = java.lang.management.ManagementFactory.getRuntimeMXBean().getUptime();
        long uptimeSec = uptimeMs / 1000;

        return new PerformanceMetricsResponse(
                totalRequests,
                errors4xx,
                errors5xx,
                errorRate,
                BigDecimal.valueOf(avgMs).setScale(2, RoundingMode.HALF_UP),
                uptimeSec);
    }

    public List<ProductPerformanceResponse> getProductPerformanceMetrics(String period) {
        LocalDateTime start = getStartDate(period);
        List<AnalyticsEventEntity> events = analyticsEventRepository.findByCreatedAtAfter(start);

        return productRepository.findAll().stream().map(product -> {
            long views = events.stream()
                    .filter(e -> "VIEW".equals(e.getEventType()) && e.getProduct() != null && product.getId().equals(e.getProduct().getId()))
                    .count();
            long cartAdds = events.stream()
                    .filter(e -> "CART_ADD".equals(e.getEventType()) && e.getProduct() != null && product.getId().equals(e.getProduct().getId()))
                    .count();
            long purchases = events.stream()
                    .filter(e -> "PURCHASE".equals(e.getEventType()) && e.getProduct() != null && product.getId().equals(e.getProduct().getId()))
                    .count();

            BigDecimal abandonmentRate = cartAdds > 0
                    ? BigDecimal.valueOf(cartAdds - purchases)
                            .divide(BigDecimal.valueOf(cartAdds), 4, RoundingMode.HALF_UP)
                            .multiply(BigDecimal.valueOf(100))
                    : BigDecimal.ZERO;

            long fullScreensCount = events.stream()
                    .filter(e -> "FULLSCREEN".equals(e.getEventType()) && e.getProduct() != null && product.getId().equals(e.getProduct().getId()))
                    .count();

            // Score simples: Views (1pt) + CartAdd (5pt) + FullScreen (3pt) + Purchase (10pt)
            BigDecimal interestScore = BigDecimal.valueOf(views * 1 + cartAdds * 5 + fullScreensCount * 3 + purchases * 10);

            return new ProductPerformanceResponse(
                    product.getId(),
                    product.getName(),
                    product.getPrice(),
                    product.getFirstImageUrl(),
                    views,
                    cartAdds,
                    purchases,
                    abandonmentRate.setScale(2, RoundingMode.HALF_UP),
                    interestScore);
        }).sorted(Comparator.comparing(ProductPerformanceResponse::interestScore).reversed())
                .limit(20)
                .collect(Collectors.toList());
    }

    public DemographicMetricsResponse getDemographicMetrics() {
        long totalUsers = userRepository.count();
        List<AnalyticsEventEntity> events = eventsInLast30Days();
        
        long loggedUsers = events.stream()
                .filter(e -> e.getUser() != null)
                .map(e -> e.getUser().getId())
                .distinct()
                .count();

        Map<String, Long> devices = events.stream()
                .filter(e -> e.getDeviceType() != null)
                .collect(Collectors.groupingBy(AnalyticsEventEntity::getDeviceType, Collectors.counting()));

        Map<String, Long> locations = events.stream()
                .filter(e -> e.getState() != null)
                .collect(Collectors.groupingBy(AnalyticsEventEntity::getState, Collectors.counting()));

        // FAIXA ETÁRIA E GÊNERO
        Map<String, Long> ageGroups = new java.util.HashMap<>();
        Map<String, Long> genderGroups = new java.util.HashMap<>();
        
        userRepository.findAll().forEach(u -> {
            // Sexo/Gênero
            if (u.getGender() != null) {
                String g = u.getGender().equalsIgnoreCase("M") ? "Masculino" : 
                           u.getGender().equalsIgnoreCase("F") ? "Feminino" : "Outro";
                genderGroups.put(g, genderGroups.getOrDefault(g, 0L) + 1);
            }

            // Idade
            if (u.getBirthDate() != null) {
                int age = java.time.Period.between(u.getBirthDate(), java.time.LocalDate.now()).getYears();
                String group = getAgeGroup(age);
                ageGroups.put(group, ageGroups.getOrDefault(group, 0L) + 1);
            }
        });

        return new DemographicMetricsResponse(
                loggedUsers,
                totalUsers - loggedUsers,
                toMetricList(devices),
                toMetricList(locations), // Locations is mapped to states (per the logic above)
                new ArrayList<>(), // cities (vazio por enquanto)
                toMetricList(devices), // devices
                new ArrayList<>(), // browsers (vazio por enquanto)
                toMetricList(ageGroups),
                toMetricList(genderGroups));
    }

    private List<MetricEntry> toMetricList(Map<String, Long> map) {
        return map.entrySet().stream()
                .map(e -> new MetricEntry(e.getKey(), e.getValue()))
                .sorted(Comparator.comparing(MetricEntry::count).reversed())
                .collect(Collectors.toList());
    }

    private List<AnalyticsEventEntity> eventsInLast30Days() {
        return analyticsEventRepository.findByCreatedAtAfter(LocalDateTime.now().minusDays(30));
    }

    private String getAgeGroup(int age) {
        if (age < 18) return "Sub-18";
        if (age <= 24) return "18-24";
        if (age <= 34) return "25-34";
        if (age <= 44) return "35-44";
        if (age <= 54) return "45-54";
        return "55+";
    }

    private LocalDateTime getStartDate(String period) {
        return switch (period) {
            case "7d" -> LocalDateTime.now().minusDays(7);
            case "90d" -> LocalDateTime.now().minusDays(90);
            default -> LocalDateTime.now().minusDays(30);
        };
    }

    // ==================== EVENT RECORDING ====================

    @org.springframework.transaction.annotation.Transactional
    public void recordEvent(com.atelie.ecommerce.api.analytics.dto.AnalyticsEventRequest request) {
        Map<String, Object> metadataMap = new HashMap<>();
        if (request.metadata() != null) {
            AnalyticsEventMetadata meta = request.metadata();
            if (meta.pagePath() != null) metadataMap.put("pagePath", meta.pagePath());
            if (meta.referrer() != null) metadataMap.put("referrer", meta.referrer());
            if (meta.label() != null) metadataMap.put("label", meta.label());
            if (meta.value() != null) metadataMap.put("value", meta.value());
            if (meta.category() != null) metadataMap.put("category", meta.category());
        }

        AnalyticsEventEntity event = AnalyticsEventEntity.builder()
                .eventType(request.eventType())
                .sessionId(request.sessionId())
                .deviceType(request.deviceType())
                .browser(request.browser())
                .country(request.country())
                .state(request.state())
                .city(request.city())
                .metadata(metadataMap)
                .build();

        if (request.productId() != null) {
            productRepository.findById(request.productId())
                    .ifPresent(event::setProduct);
        }

        if (request.userId() != null) {
            userRepository.findById(request.userId())
                    .ifPresent(event::setUser);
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
