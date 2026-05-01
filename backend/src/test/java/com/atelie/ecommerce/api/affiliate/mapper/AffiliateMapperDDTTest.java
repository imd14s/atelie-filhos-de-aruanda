package com.atelie.ecommerce.api.affiliate.mapper;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import com.atelie.ecommerce.application.dto.affiliate.AffiliateCouponDTO;
import com.atelie.ecommerce.application.dto.affiliate.AffiliateDTO;
import com.atelie.ecommerce.application.dto.affiliate.AffiliateRequest;
import com.atelie.ecommerce.domain.affiliate.model.Affiliate;
import com.atelie.ecommerce.domain.affiliate.model.AffiliateStatus;
import com.atelie.ecommerce.domain.marketing.model.Coupon;

class AffiliateMapperDDTTest {

    private final AffiliateMapper mapper = new AffiliateMapper();

    @Nested
    @DisplayName("AffiliateMapper - toEntity Tests")
    class ToEntityTests {

        @Test
        void toEntity_NullRequest_ReturnsNull() {
            Affiliate result = mapper.toEntity(null);
            assertNull(result);
        }

        @Test
        void toEntity_CompleteRequest_MapsAllFields() {
            UUID userId = UUID.randomUUID();

            AffiliateRequest request = new AffiliateRequest(
                    userId,
                    "John Doe",
                    "john@example.com"
            );

            Affiliate result = mapper.toEntity(request);

            assertNotNull(result);
            assertEquals(userId, result.getUserId());
            assertEquals("John Doe", result.getName());
            assertEquals("john@example.com", result.getEmail());
            assertEquals(AffiliateStatus.PENDING, result.getStatus());
            assertNotNull(result.getAppliedAt());
        }

        @Test
        void toEntity_MultipleRequests_CreatesDistinctEntities() {
            AffiliateRequest request1 = new AffiliateRequest(
                    UUID.randomUUID(),
                    "User One",
                    "user1@example.com"
            );

            AffiliateRequest request2 = new AffiliateRequest(
                    UUID.randomUUID(),
                    "User Two",
                    "user2@example.com"
            );

            Affiliate result1 = mapper.toEntity(request1);
            Affiliate result2 = mapper.toEntity(request2);

            assertNotNull(result1);
            assertNotNull(result2);
            assertNotEquals(result1.getId(), result2.getId());
            assertEquals("User One", result1.getName());
            assertEquals("User Two", result2.getName());
        }

        @ParameterizedTest
        @MethodSource("provideRequestScenarios")
        void toEntity_MappingScenarios(String description, AffiliateRequest request) {
            Affiliate result = mapper.toEntity(request);

            if (request == null) {
                assertNull(result);
            } else {
                assertNotNull(result);
                assertEquals(request.userId(), result.getUserId());
                assertEquals(request.name(), result.getName());
                assertEquals(request.email(), result.getEmail());
            }
        }

        static Stream<Object[]> provideRequestScenarios() {
            return Stream.of(
                    new Object[]{"T01: [CF] Null request", null},
                    new Object[]{"T02: [CF] Request with all fields", new AffiliateRequest(
                            UUID.randomUUID(),
                            "Full Name",
                            "full@example.com"
                    )},
                    new Object[]{"T03: [BC] Request with minimal fields", new AffiliateRequest(
                            UUID.randomUUID(),
                            "Min",
                            "min@example.com"
                    )}
            );
        }
    }

    @Nested
    @DisplayName("AffiliateMapper - toDTO(Affiliate) Tests")
    class ToDTOSimpleTests {

        @Test
        void toDTO_NullAffiliate_ReturnsNull() {
            AffiliateDTO result = mapper.toDTO((Affiliate) null);
            assertNull(result);
        }

        @Test
        void toDTO_CompleteAffiliate_MapsAllFields() {
            UUID affiliateId = UUID.randomUUID();
            UUID userId = UUID.randomUUID();
            LocalDateTime now = LocalDateTime.now();

            Affiliate affiliate = Affiliate.builder()
                    .id(affiliateId)
                    .userId(userId)
                    .name("Affiliate Name")
                    .email("affiliate@example.com")
                    .code("AFF123")
                    .commissionRate(new BigDecimal("5.0"))
                    .status(AffiliateStatus.APPROVED)
                    .bankCode("001")
                    .bankAgency("1234")
                    .bankAccount("56789012")
                    .bankAccountType("CONTA_CORRENTE")
                    .pixKey("affiliate@example.com")
                    .appliedAt(now.minusDays(10))
                    .approvedAt(now.minusDays(5))
                    .createdAt(now)
                    .updatedAt(now)
                    .build();

            AffiliateDTO result = mapper.toDTO(affiliate);

            assertNotNull(result);
            assertEquals(affiliateId, result.id());
            assertEquals(userId, result.userId());
            assertEquals("Affiliate Name", result.name());
            assertEquals("affiliate@example.com", result.email());
            assertEquals("AFF123", result.code());
            assertEquals(new BigDecimal("5.0"), result.commissionRate());
            assertEquals("APPROVED", result.status());
            assertEquals("001", result.bankCode());
            assertEquals("1234", result.bankAgency());
            assertEquals("56789012", result.bankAccount());
            assertEquals("CONTA_CORRENTE", result.bankAccountType());
            assertEquals("affiliate@example.com", result.pixKey());
            assertNotNull(result.appliedAt());
            assertNotNull(result.approvedAt());
        }

        @Test
        void toDTO_AffiliateWithNullOptionalFields_MapsRequiredFields() {
            Affiliate affiliate = Affiliate.builder()
                    .id(UUID.randomUUID())
                    .userId(UUID.randomUUID())
                    .name("Minimal Affiliate")
                    .email("min@example.com")
                    .status(AffiliateStatus.PENDING)
                    .build();

            AffiliateDTO result = mapper.toDTO(affiliate);

            assertNotNull(result);
            assertEquals("Minimal Affiliate", result.name());
            assertEquals("min@example.com", result.email());
            assertEquals("PENDING", result.status());
            assertNull(result.document());
            assertNull(result.cellphone());
            assertNull(result.code());
        }

        @ParameterizedTest
        @MethodSource("provideAffiliateScenarios")
        void toDTO_AffiliateScenarios(String description, Affiliate affiliate) {
            AffiliateDTO result = mapper.toDTO(affiliate);

            if (affiliate == null) {
                assertNull(result);
            } else {
                assertNotNull(result);
            }
        }

        static Stream<Object[]> provideAffiliateScenarios() {
            return Stream.of(
                    new Object[]{"T01: [CF] Null affiliate", null},
                    new Object[]{"T02: [CF] Affiliate with all fields", Affiliate.builder()
                            .id(UUID.randomUUID())
                            .userId(UUID.randomUUID())
                            .name("Full Affiliate")
                            .email("full@example.com")
                            .code("CODE123")
                            .commissionRate(new BigDecimal("10.0"))
                            .status(AffiliateStatus.APPROVED)
                            .bankCode("033")
                            .bankAgency("0001")
                            .bankAccount("12345678")
                            .bankAccountType("POUPANCA")
                            .pixKey("pix@example.com")
                            .appliedAt(LocalDateTime.now().minusDays(5))
                            .approvedAt(LocalDateTime.now().minusDays(2))
                            .createdAt(LocalDateTime.now())
                            .updatedAt(LocalDateTime.now())
                            .build()},
                    new Object[]{"T03: [BC] Minimal affiliate", Affiliate.builder()
                            .id(UUID.randomUUID())
                            .userId(UUID.randomUUID())
                            .name("Min")
                            .email("min@example.com")
                            .status(AffiliateStatus.PENDING)
                            .build()}
            );
        }
    }

    @Nested
    @DisplayName("AffiliateMapper - toDTO(Affiliate, String, String) Tests")
    class ToDTOEnrichedTests {

        @Test
        void toDTO_WithDocumentAndCellphone_MapsAllFields() {
            Affiliate affiliate = Affiliate.builder()
                    .id(UUID.randomUUID())
                    .userId(UUID.randomUUID())
                    .name("Enriched Affiliate")
                    .email("enriched@example.com")
                    .code("ENRICHED")
                    .commissionRate(new BigDecimal("7.5"))
                    .status(AffiliateStatus.APPROVED)
                    .build();

            AffiliateDTO result = mapper.toDTO(affiliate, "12345678901", "11999999999");

            assertNotNull(result);
            assertEquals("12345678901", result.document());
            assertEquals("11999999999", result.cellphone());
        }

        @Test
        void toDTO_NullDocument_KeepsNull() {
            Affiliate affiliate = Affiliate.builder()
                    .id(UUID.randomUUID())
                    .userId(UUID.randomUUID())
                    .name("Test Affiliate")
                    .email("test@example.com")
                    .status(AffiliateStatus.APPROVED)
                    .build();

            AffiliateDTO result = mapper.toDTO(affiliate, null, "11988887777");

            assertNotNull(result);
            assertNull(result.document());
            assertEquals("11988887777", result.cellphone());
        }

        @Test
        void toDTO_NullCellphone_KeepsNull() {
            Affiliate affiliate = Affiliate.builder()
                    .id(UUID.randomUUID())
                    .userId(UUID.randomUUID())
                    .name("Test Affiliate")
                    .email("test@example.com")
                    .status(AffiliateStatus.APPROVED)
                    .build();

            AffiliateDTO result = mapper.toDTO(affiliate, "12345678901", null);

            assertNotNull(result);
            assertEquals("12345678901", result.document());
            assertNull(result.cellphone());
        }
    }

    @Nested
    @DisplayName("AffiliateMapper - toStatus Tests")
    class ToStatusTests {

        @Test
        void toStatus_NullString_ReturnsNull() {
            AffiliateStatus result = mapper.toStatus(null);
            assertNull(result);
        }

        @Test
        void toStatus_ValidStatus_ReturnsEnum() {
            assertEquals(AffiliateStatus.PENDING, mapper.toStatus("PENDING"));
            assertEquals(AffiliateStatus.APPROVED, mapper.toStatus("APPROVED"));
            assertEquals(AffiliateStatus.REJECTED, mapper.toStatus("REJECTED"));
            assertEquals(AffiliateStatus.SUSPENDED, mapper.toStatus("SUSPENDED"));
        }

        @Test
        void toStatus_Lowercase_ReturnsEnum() {
            assertEquals(AffiliateStatus.PENDING, mapper.toStatus("pending"));
            assertEquals(AffiliateStatus.APPROVED, mapper.toStatus("approved"));
        }

        @Test
        void toStatus_MixedCase_ReturnsEnum() {
            assertEquals(AffiliateStatus.PENDING, mapper.toStatus("Pending"));
            assertEquals(AffiliateStatus.APPROVED, mapper.toStatus("ApprOved"));
        }

        @Test
        void toStatus_InvalidStatus_ReturnsNull() {
            assertNull(mapper.toStatus("INVALID"));
            assertNull(mapper.toStatus("ACTIVE"));
            assertNull(mapper.toStatus(""));
        }

        @ParameterizedTest
        @MethodSource("provideStatusScenarios")
        void toStatus_Scenarios(String input, AffiliateStatus expected) {
            AffiliateStatus result = mapper.toStatus(input);
            assertEquals(expected, result);
        }

        static Stream<Object[]> provideStatusScenarios() {
            return Stream.of(
                    new Object[]{"PENDING", AffiliateStatus.PENDING},
                    new Object[]{"APPROVED", AffiliateStatus.APPROVED},
                    new Object[]{"REJECTED", AffiliateStatus.REJECTED},
                    new Object[]{"SUSPENDED", AffiliateStatus.SUSPENDED},
                    new Object[]{"pending", AffiliateStatus.PENDING},
                    new Object[]{"approved", AffiliateStatus.APPROVED},
                    new Object[]{"Rejected", AffiliateStatus.REJECTED},
                    new Object[]{null, null},
                    new Object[]{"", null},
                    new Object[]{"INVALID", null}
            );
        }
    }

    @Nested
    @DisplayName("AffiliateMapper - toAffiliateCouponDTO Tests")
    class ToAffiliateCouponDTOTests {

        @Test
        void toAffiliateCouponDTO_NullAffiliateCoupon_ReturnsNull() {
            Coupon coupon = Coupon.builder()
                    .id(UUID.randomUUID())
                    .code("TEST")
                    .active(true)
                    .usedCount(0)
                    .usageLimit(100)
                    .build();

            AffiliateCouponDTO result = mapper.toAffiliateCouponDTO(null, coupon);
            assertNull(result);
        }

        @Test
        void toAffiliateCouponDTO_NullCoupon_ReturnsNull() {
            com.atelie.ecommerce.domain.affiliate.model.AffiliateCoupon affiliateCoupon =
                    com.atelie.ecommerce.domain.affiliate.model.AffiliateCoupon.builder()
                            .id(UUID.randomUUID())
                            .affiliateId(UUID.randomUUID())
                            .discountPercentage(new BigDecimal("10.0"))
                            .build();

            AffiliateCouponDTO result = mapper.toAffiliateCouponDTO(affiliateCoupon, null);
            assertNull(result);
        }

        @Test
        void toAffiliateCouponDTO_BothNull_ReturnsNull() {
            AffiliateCouponDTO result = mapper.toAffiliateCouponDTO(null, null);
            assertNull(result);
        }

        @Test
        void toAffiliateCouponDTO_CompleteData_MapsAllFields() {
            UUID affiliateCouponId = UUID.randomUUID();
            UUID affiliateId = UUID.randomUUID();

            com.atelie.ecommerce.domain.affiliate.model.AffiliateCoupon affiliateCoupon =
                    com.atelie.ecommerce.domain.affiliate.model.AffiliateCoupon.builder()
                            .id(affiliateCouponId)
                            .affiliateId(affiliateId)
                            .discountPercentage(new BigDecimal("15.0"))
                            .build();

            Coupon coupon = Coupon.builder()
                    .id(UUID.randomUUID())
                    .code("AFFILIATE15")
                    .active(true)
                    .usedCount(5)
                    .usageLimit(50)
                    .build();

            AffiliateCouponDTO result = mapper.toAffiliateCouponDTO(affiliateCoupon, coupon);

            assertNotNull(result);
            assertEquals(affiliateCouponId, result.id());
            assertEquals(affiliateId, result.affiliateId());
            assertEquals("AFFILIATE15", result.code());
            assertEquals(new BigDecimal("15.0"), result.discountPercentage());
            assertTrue(result.active());
            assertEquals(5, result.usageCount());
            assertEquals(50, result.usageLimit());
        }
    }
}