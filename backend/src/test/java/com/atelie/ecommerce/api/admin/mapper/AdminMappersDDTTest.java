package com.atelie.ecommerce.api.admin.mapper;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.util.UUID;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import com.atelie.ecommerce.application.dto.admin.AdminOrderSummaryResponse;
import com.atelie.ecommerce.application.dto.admin.AdminUserResponse;
import com.atelie.ecommerce.application.dto.admin.AuditLogResponse;
import com.atelie.ecommerce.application.dto.admin.PerformedBy;
import com.atelie.ecommerce.domain.audit.model.AuditAction;
import com.atelie.ecommerce.domain.audit.model.AuditLog;
import com.atelie.ecommerce.domain.audit.model.AuditResource;
import com.atelie.ecommerce.domain.auth.model.Role;
import com.atelie.ecommerce.domain.auth.model.User;
import com.atelie.ecommerce.domain.order.model.Order;
import com.atelie.ecommerce.domain.order.model.OrderStatus;

class AdminMappersDDTTest {

    @Nested
    @DisplayName("AdminUserResponseMapper Tests")
    class AdminUserResponseMapperTests {

        private final AdminUserResponseMapper mapper = new AdminUserResponseMapper();

        @Test
        void toResponse_NullUser_ReturnsNull() {
            AdminUserResponse result = mapper.toResponse(null);
            assertNull(result);
        }

        @Test
        void toResponse_CompleteUser_MapsAllFields() {
            UUID userId = UUID.randomUUID();
            LocalDate birthDate = LocalDate.of(1990, 5, 15);
            LocalDateTime now = LocalDateTime.now();

            User user = User.builder()
                    .id(userId)
                    .name("John Admin")
                    .email("john@admin.com")
                    .role(Role.ADMIN)
                    .active(true)
                    .birthDate(birthDate)
                    .gender("M")
                    .cellphone("11999998888")
                    .createdAt(now)
                    .updatedAt(now)
                    .subscribedNewsletter(true)
                    .build();

            AdminUserResponse result = mapper.toResponse(user);

            assertNotNull(result);
            assertEquals(userId, result.id());
            assertEquals("John Admin", result.name());
            assertEquals("john@admin.com", result.email());
            assertEquals("ADMIN", result.role());
            assertTrue(result.active());
            assertEquals(birthDate, result.birthDate());
            assertEquals("M", result.gender());
            assertEquals("11999998888", result.cellphone());
            assertNotNull(result.createdAt());
            assertNotNull(result.updatedAt());
            assertTrue(result.subscribedNewsletter());
        }

        @Test
        void toResponse_UserWithNullRole_MapsAsNull() {
            User user = User.builder()
                    .id(UUID.randomUUID())
                    .name("Test User")
                    .email("test@test.com")
                    .role(null)
                    .active(true)
                    .build();

            AdminUserResponse result = mapper.toResponse(user);

            assertNotNull(result);
            assertNull(result.role());
        }

        @Test
        void toResponse_UserWithNullActive_DefaultsToFalse() {
            User user = User.builder()
                    .id(UUID.randomUUID())
                    .name("Test User")
                    .email("test@test.com")
                    .role(Role.CUSTOMER)
                    .active(null)
                    .build();

            AdminUserResponse result = mapper.toResponse(user);

            assertNotNull(result);
            assertFalse(result.active());
        }

        @Test
        void toResponse_UserWithNullNewsletter_DefaultsToFalse() {
            User user = User.builder()
                    .id(UUID.randomUUID())
                    .name("Test User")
                    .email("test@test.com")
                    .role(Role.CUSTOMER)
                    .active(true)
                    .subscribedNewsletter(null)
                    .build();

            AdminUserResponse result = mapper.toResponse(user);

            assertNotNull(result);
            assertFalse(result.subscribedNewsletter());
        }

        @ParameterizedTest
        @MethodSource("provideUserScenarios")
        void toResponse_UserScenarios(String description, User user) {
            AdminUserResponse result = mapper.toResponse(user);

            if (user == null) {
                assertNull(result);
            } else {
                assertNotNull(result);
            }
        }

        static Stream<Object[]> provideUserScenarios() {
            return Stream.of(
                    new Object[]{"T01: [CF] Null user", null},
                    new Object[]{"T02: [CF] Full user", User.builder()
                            .id(UUID.randomUUID())
                            .name("Full User")
                            .email("full@user.com")
                            .role(Role.ADMIN)
                            .active(true)
                            .birthDate(LocalDate.of(1985, 3, 20))
                            .gender("F")
                            .cellphone("11988887777")
                            .createdAt(LocalDateTime.now())
                            .updatedAt(LocalDateTime.now())
                            .subscribedNewsletter(true)
                            .build()},
                    new Object[]{"T03: [BC] Minimal user", User.builder()
                            .id(UUID.randomUUID())
                            .name("Min")
                            .email("min@u.com")
                            .role(Role.CUSTOMER)
                            .build()}
            );
        }
    }

    @Nested
    @DisplayName("AdminOrderMapper Tests")
    class AdminOrderMapperTests {

        private final AdminOrderMapper mapper = new AdminOrderMapper();

        @Test
        void toSummaryResponse_NullOrder_ReturnsNull() {
            AdminOrderSummaryResponse result = mapper.toSummaryResponse(null);
            assertNull(result);
        }

        @Test
        void toSummaryResponse_CompleteOrder_MapsAllFields() {
            String orderId = UUID.randomUUID().toString();
            LocalDateTime now = LocalDateTime.now();

            Order order = Order.builder()
                    .id(orderId)
                    .customerName("Customer Name")
                    .customerEmail("customer@email.com")
                    .status(OrderStatus.PAID)
                    .totalAmount(new BigDecimal("299.90"))
                    .createdAt(OffsetDateTime.now())
                    .paymentMethod("PIX")
                    .shippingProvider("Correios")
                    .trackingCode("AB123456789BR")
                    .orderNumber("ORD-2026-001")
                    .build();

            AdminOrderSummaryResponse result = mapper.toSummaryResponse(order);

            assertNotNull(result);
            assertEquals(orderId, result.id());
            assertEquals("Customer Name", result.customerName());
            assertEquals("customer@email.com", result.customerEmail());
            assertEquals(OrderStatus.PAID, result.status());
            assertEquals(new BigDecimal("299.90"), result.totalAmount());
            assertNotNull(result.createdAt());
            assertEquals("PIX", result.paymentMethod());
            assertEquals("Correios", result.shippingProvider());
            assertEquals("AB123456789BR", result.trackingCode());
            assertEquals("ORD-2026-001", result.orderNumber());
        }

        @Test
        void toSummaryResponse_OrderWithNullOrderNumber_EmptyString() {
            Order order = Order.builder()
                    .id(UUID.randomUUID().toString())
                    .customerName("Test")
                    .customerEmail("test@test.com")
                    .status(OrderStatus.PENDING)
                    .totalAmount(new BigDecimal("100.00"))
                    .createdAt(OffsetDateTime.now())
                    .orderNumber(null)
                    .build();

            AdminOrderSummaryResponse result = mapper.toSummaryResponse(order);

            assertNotNull(result);
            assertEquals("", result.orderNumber());
        }

        @ParameterizedTest
        @MethodSource("provideOrderScenarios")
        void toSummaryResponse_OrderScenarios(String description, Order order) {
            AdminOrderSummaryResponse result = mapper.toSummaryResponse(order);

            if (order == null) {
                assertNull(result);
            } else {
                assertNotNull(result);
            }
        }

        static Stream<Object[]> provideOrderScenarios() {
            return Stream.of(
                    new Object[]{"T01: [CF] Null order", null},
                    new Object[]{"T02: [CF] Full order", Order.builder()
                            .id(UUID.randomUUID().toString())
                            .customerName("Full Customer")
                            .customerEmail("full@customer.com")
                            .status(OrderStatus.SHIPPED)
                            .totalAmount(new BigDecimal("500.00"))
                            .createdAt(OffsetDateTime.now())
                            .paymentMethod("CREDIT_CARD")
                            .shippingProvider("Jadlog")
                            .trackingCode("TRACK123")
                            .orderNumber("ORD-2026-999")
                            .build()},
                    new Object[]{"T03: [BC] Minimal order", Order.builder()
                            .id(UUID.randomUUID().toString())
                            .customerName("Min")
                            .customerEmail("m@m.com")
                            .status(OrderStatus.CANCELED)
                            .totalAmount(new BigDecimal("10.00"))
                            .createdAt(OffsetDateTime.now())
                            .build()}
            );
        }
    }

    @Nested
    @DisplayName("AuditMapper Tests")
    class AuditMapperTests {

        private final AuditMapper mapper = new AuditMapper();

        @Test
        void toResponse_NullModel_ReturnsNull() {
            AuditLogResponse result = mapper.toResponse(null);
            assertNull(result);
        }

        @Test
        void toResponse_CompleteModel_MapsAllFields() {
            UUID auditId = UUID.randomUUID();
            String userId = UUID.randomUUID().toString();
            LocalDateTime timestamp = LocalDateTime.of(2026, 5, 1, 10, 30, 0);

            AuditLog model = AuditLog.builder()
                    .id(auditId)
                    .action(AuditAction.CREATE)
                    .resource(AuditResource.PRODUCT)
                    .resourceId("prod-123")
                    .details("Product created successfully")
                    .performedByUserId(userId)
                    .performedByUserName("Admin User")
                    .performedByUserEmail("admin@atelie.com")
                    .timestamp(timestamp)
                    .tenantId("tenant-001")
                    .build();

            AuditLogResponse result = mapper.toResponse(model);

            assertNotNull(result);
            assertEquals(auditId.toString(), result.id());
            assertEquals("CREATE", result.action());
            assertEquals("PRODUCT", result.resource());
            assertEquals("prod-123", result.resourceId());
            assertEquals("Product created successfully", result.details());
            assertNotNull(result.performedBy());
            assertEquals(userId, result.performedBy().id());
            assertEquals("Admin User", result.performedBy().name());
            assertEquals("admin@atelie.com", result.performedBy().email());
            assertEquals(timestamp.toString(), result.timestamp());
            assertEquals("tenant-001", result.tenantId());
        }

        @Test
        void toResponse_UpdateAction_MapsCorrectly() {
            AuditLog model = AuditLog.builder()
                    .id(UUID.randomUUID())
                    .action(AuditAction.UPDATE)
                    .resource(AuditResource.ORDER)
                    .resourceId("order-456")
                    .details("Order updated")
                    .performedByUserId(UUID.randomUUID().toString())
                    .performedByUserName("Manager")
                    .performedByUserEmail("manager@atelie.com")
                    .timestamp(LocalDateTime.now())
                    .tenantId("tenant-002")
                    .build();

            AuditLogResponse result = mapper.toResponse(model);

            assertNotNull(result);
            assertEquals("UPDATE", result.action());
            assertEquals("ORDER", result.resource());
        }

        @Test
        void toResponse_DeleteAction_MapsCorrectly() {
            AuditLog model = AuditLog.builder()
                    .id(UUID.randomUUID())
                    .action(AuditAction.DELETE)
                    .resource(AuditResource.USER)
                    .resourceId("user-789")
                    .details("User deleted")
                    .performedByUserId(UUID.randomUUID().toString())
                    .performedByUserName("Admin")
                    .performedByUserEmail("admin@atelie.com")
                    .timestamp(LocalDateTime.now())
                    .tenantId("tenant-003")
                    .build();

            AuditLogResponse result = mapper.toResponse(model);

            assertNotNull(result);
            assertEquals("DELETE", result.action());
            assertEquals("USER", result.resource());
        }

        @ParameterizedTest
        @MethodSource("provideAuditScenarios")
        void toResponse_AuditScenarios(String description, AuditLog model) {
            AuditLogResponse result = mapper.toResponse(model);

            if (model == null) {
                assertNull(result);
            } else {
                assertNotNull(result);
            }
        }

        static Stream<Object[]> provideAuditScenarios() {
            return Stream.of(
                    new Object[]{"T01: [CF] Null model", null},
                    new Object[]{"T02: [CF] Full audit log", AuditLog.builder()
                            .id(UUID.randomUUID())
                            .action(AuditAction.CREATE)
                            .resource(AuditResource.MARKETING)
                            .resourceId("coupon-123")
                            .details("Coupon created")
                            .performedByUserId(UUID.randomUUID().toString())
                            .performedByUserName("Creator")
                            .performedByUserEmail("creator@atelie.com")
                            .timestamp(LocalDateTime.of(2026, 1, 1, 0, 0, 0))
                            .tenantId("tenant-100")
                            .build()},
                    new Object[]{"T03: [BC] Minimal audit log", AuditLog.builder()
                            .id(UUID.randomUUID())
                            .action(AuditAction.LOGIN)
                            .resource(AuditResource.ORDER)
                            .resourceId("order-1")
                            .build()}
            );
        }
    }

    @Nested
    @DisplayName("PerformedBy Tests")
    class PerformedByTests {

        @Test
        void performedBy_AllFields_MapsCorrectly() {
            PerformedBy performedBy = new PerformedBy(
                    "user-123",
                    "Test User",
                    "test@atelie.com",
                    "+55 11 99999-9999"
            );

            assertEquals("user-123", performedBy.id());
            assertEquals("Test User", performedBy.name());
            assertEquals("test@atelie.com", performedBy.email());
        }

        @Test
        void performedBy_NullFields_AllowsNull() {
            PerformedBy performedBy = new PerformedBy(null, null, null, null);

            assertNull(performedBy.id());
            assertNull(performedBy.name());
            assertNull(performedBy.email());
        }
    }
}
