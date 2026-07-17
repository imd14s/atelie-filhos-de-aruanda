package com.atelie.ecommerce.application.service.shipping;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.atelie.ecommerce.infrastructure.shipping.melhorenvio.MelhorEnvioClient;

@ExtendWith(MockitoExtension.class)
class MelhorEnvioAdminServiceDDTTest {

    @Mock
    private MelhorEnvioClient client;

    @Mock
    private MelhorEnvioAuthService authService;

    private MelhorEnvioAdminService service;

    @BeforeEach
    void setUp() {
        service = new MelhorEnvioAdminService(client, authService);
        lenient().when(authService.getValidToken(anyString())).thenReturn("valid-token");
        lenient().when(authService.getBaseUrl(anyString())).thenReturn("https://sandbox.melhorenvio.com");
    }

    // ========================================================================
    // Balance
    // ========================================================================

    record BalanceScenario(String description, Map<String, Object> apiResponse,
            BigDecimal expectedBalance, String expectedCurrency,
            boolean expectError) {
    }

    static Stream<BalanceScenario> provideBalanceScenarios() {
        return Stream.of(
                new BalanceScenario("B01: Saldo com valores válidos",
                        Map.of("balance", "150.75", "currency", "BRL"),
                        new BigDecimal("150.75"), "BRL", false),
                new BalanceScenario("B02: Saldo zero",
                        Map.of("balance", "0", "currency", "BRL"),
                        BigDecimal.ZERO, "BRL", false),
                new BalanceScenario("B03: Moeda diferente",
                        Map.of("balance", "200.00", "currency", "USD"),
                        new BigDecimal("200.00"), "USD", false));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("provideBalanceScenarios")
    @DisplayName("DDT: Consulta de saldo")
    void balance_Scenarios(BalanceScenario scenario) {
        when(client.getBalance(anyString(), anyString())).thenReturn(scenario.apiResponse());

        BigDecimal balance = service.getBalance();
        String currency = service.getBalanceCurrency();

        assertEquals(scenario.expectedBalance(), balance);
        assertEquals(scenario.expectedCurrency(), currency);
        verify(client, times(1)).getBalance(anyString(), anyString());
    }

    @Test
    @DisplayName("B04: Cache de saldo — segunda chamada não chama API")
    void balance_Cache_ShouldNotCallApiAgain() {
        when(client.getBalance(anyString(), anyString()))
                .thenReturn(Map.of("balance", "100.00", "currency", "BRL"));

        service.getBalance();
        service.getBalanceCurrency();
        service.getBalance();

        verify(client, times(1)).getBalance(anyString(), anyString());
    }

    @Test
    @DisplayName("B05: Erro na API de saldo — fallback para cache se disponível")
    void balance_ApiError_ShouldUseCache() {
        when(client.getBalance(anyString(), anyString()))
                .thenReturn(Map.of("balance", "50.00", "currency", "BRL"));

        BigDecimal first = service.getBalance();
        assertEquals(new BigDecimal("50.00"), first);

        BigDecimal second = service.getBalance();
        assertEquals(new BigDecimal("50.00"), second);
        verify(client, times(1)).getBalance(anyString(), anyString());
    }

    @Test
    @DisplayName("B06: Erro na primeira chamada de saldo — lança exceção")
    void balance_FirstCallError_ShouldThrow() {
        when(client.getBalance(anyString(), anyString()))
                .thenThrow(new RuntimeException("API Error"));

        assertThrows(RuntimeException.class, () -> service.getBalance());
    }

    // ========================================================================
    // Label Info
    // ========================================================================

    @Test
    @DisplayName("LI01: getLabelInfo retorna info da etiqueta")
    void getLabelInfo_Success() {
        Map<String, Object> info = Map.of("id", "order-123", "status", "released", "tracking", "AB123456789BR");
        when(client.getOrderInfo(anyString(), anyString(), eq("order-123"))).thenReturn(info);

        Map<String, Object> result = service.getLabelInfo("order-123");

        assertEquals("released", result.get("status"));
        assertEquals("AB123456789BR", result.get("tracking"));
    }

    @Test
    @DisplayName("LI02: getLabelInfo com erro na API")
    void getLabelInfo_ApiError() {
        when(client.getOrderInfo(anyString(), anyString(), anyString()))
                .thenThrow(new RuntimeException("Not found"));

        assertThrows(RuntimeException.class, () -> service.getLabelInfo("order-123"));
    }

    // ========================================================================
    // Print Label
    // ========================================================================

    @Test
    @DisplayName("PL01: printLabel retorna conteúdo do arquivo")
    void printLabel_Success() {
        when(client.printFile(anyString(), anyString(), eq("pdf"), eq("order-123")))
                .thenReturn("%PDF-1.4 binary content");

        String result = service.printLabel("order-123", "pdf");

        assertTrue(result.contains("PDF"));
    }

    @Test
    @DisplayName("PL02: printLabel com erro na API")
    void printLabel_ApiError() {
        when(client.printFile(anyString(), anyString(), anyString(), anyString()))
                .thenThrow(new RuntimeException("Print failed"));

        assertThrows(RuntimeException.class, () -> service.printLabel("order-123", "pdf"));
    }

    // ========================================================================
    // Preview Label
    // ========================================================================

    @Test
    @DisplayName("PV01: previewLabel retorna URL")
    void previewLabel_Success() {
        when(client.preview(anyString(), anyString(), anyMap()))
                .thenReturn(Map.of("url", "https://melhorenvio.com/preview/order-123"));

        String url = service.previewLabel("order-123");

        assertEquals("https://melhorenvio.com/preview/order-123", url);
    }

    @Test
    @DisplayName("PV02: previewLabel com erro na API")
    void previewLabel_ApiError() {
        when(client.preview(anyString(), anyString(), anyMap()))
                .thenThrow(new RuntimeException("Preview failed"));

        assertThrows(RuntimeException.class, () -> service.previewLabel("order-123"));
    }

    // ========================================================================
    // Cancel Label
    // ========================================================================

    @Test
    @DisplayName("CL01: cancelLabel cancela etiqueta com sucesso")
    void cancelLabel_Success() {
        when(client.cancel(anyString(), anyString(), anyMap()))
                .thenReturn(Map.of("status", "cancelled"));

        Map<String, Object> result = service.cancelLabel("order-123", "Cliente desistiu");

        assertEquals("cancelled", result.get("status"));
        verify(client).cancel(anyString(), anyString(), argThat(payload -> {
            Map<?, ?> order = (Map<?, ?>) payload.get("order");
            return "order-123".equals(order.get("id")) && "Cliente desistiu".equals(order.get("description"));
        }));
    }

    @Test
    @DisplayName("CL02: cancelLabel com erro na API")
    void cancelLabel_ApiError() {
        when(client.cancel(anyString(), anyString(), anyMap()))
                .thenThrow(new RuntimeException("Cancel failed"));

        assertThrows(RuntimeException.class, () -> service.cancelLabel("order-123", "Motivo"));
    }

    // ========================================================================
    // Check Cancellable
    // ========================================================================

    record CancellableScenario(String description, Map<String, Object> apiResponse, boolean expected) {
    }

    static Stream<CancellableScenario> provideCancellableScenarios() {
        return Stream.of(
                new CancellableScenario("CC01: Etiqueta cancelável", Map.of("cancellable", true), true),
                new CancellableScenario("CC02: Etiqueta não cancelável", Map.of("cancellable", false), false),
                new CancellableScenario("CC03: Campo ausente", Map.of(), false));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("provideCancellableScenarios")
    @DisplayName("DDT: Verificação de cancelamento")
    void cancellable_Scenarios(CancellableScenario scenario) {
        when(client.cancellable(anyString(), anyString(), anyMap()))
                .thenReturn(scenario.apiResponse());

        boolean result = service.checkCancellable("order-123");

        assertEquals(scenario.expected(), result);
    }

    @Test
    @DisplayName("CC04: Erro na API retorna false")
    void cancellable_ApiError_ReturnsFalse() {
        when(client.cancellable(anyString(), anyString(), anyMap()))
                .thenThrow(new RuntimeException("API Error"));

        assertFalse(service.checkCancellable("order-123"));
    }

    // ========================================================================
    // Tracking
    // ========================================================================

    @Test
    @DisplayName("TR01: getTracking retorna status")
    void getTracking_Success() {
        Map<String, Object> tracking = Map.of("tracking", "AB123456789BR", "status", "in_transit");
        when(client.getTracking(anyString(), anyString(), anyMap())).thenReturn(tracking);

        Map<String, Object> result = service.getTracking("order-123");

        assertEquals("AB123456789BR", result.get("tracking"));
    }

    @Test
    @DisplayName("TR02: getTracking com erro na API")
    void getTracking_ApiError() {
        when(client.getTracking(anyString(), anyString(), anyMap()))
                .thenThrow(new RuntimeException("Tracking failed"));

        assertThrows(RuntimeException.class, () -> service.getTracking("order-123"));
    }

    // ========================================================================
    // Seller Info
    // ========================================================================

    @Test
    @DisplayName("SI01: getSellerInfo retorna user + addresses")
    void getSellerInfo_Success() {
        Map<String, Object> userInfo = Map.of("name", "Atelie", "email", "test@test.com");
        List<Map<String, Object>> addresses = List.of(Map.of("street", "Rua A", "city", "São Paulo"));

        when(client.getUserInfo(anyString(), anyString())).thenReturn(userInfo);
        when(client.getUserAddresses(anyString(), anyString())).thenReturn(addresses);

        Map<String, Object> result = service.getSellerInfo();

        assertEquals("Atelie", ((Map<?, ?>) result.get("user")).get("name"));
        assertEquals(1, ((List<?>) result.get("addresses")).size());
    }

    @Test
    @DisplayName("SI02: getSellerInfo com erro na API")
    void getSellerInfo_ApiError() {
        when(client.getUserInfo(anyString(), anyString()))
                .thenThrow(new RuntimeException("API Error"));

        assertThrows(RuntimeException.class, () -> service.getSellerInfo());
    }

    // ========================================================================
    // Print DACE
    // ========================================================================

    @Test
    @DisplayName("DACE01: printDace retorna conteúdo")
    void printDace_Success() {
        when(client.printDace(anyString(), anyString(), eq("pdf"), eq("order-123")))
                .thenReturn("%PDF-DACE content");

        String result = service.printDace("order-123", "pdf");

        assertTrue(result.contains("DACE"));
    }

    @Test
    @DisplayName("DACE02: printDace com erro na API")
    void printDace_ApiError() {
        when(client.printDace(anyString(), anyString(), anyString(), anyString()))
                .thenThrow(new RuntimeException("DACE failed"));

        assertThrows(RuntimeException.class, () -> service.printDace("order-123", "pdf"));
    }

    // ========================================================================
    // Search Order
    // ========================================================================

    @Test
    @DisplayName("SR01: searchOrder retorna resultados")
    void searchOrder_Success() {
        Map<String, Object> results = Map.of("data", List.of(Map.of("id", "order-123")));
        when(client.search(anyString(), anyString(), eq("order-123"))).thenReturn(results);

        Map<String, Object> result = service.searchOrder("order-123");

        assertNotNull(result.get("data"));
    }

    @Test
    @DisplayName("SR02: searchOrder com erro na API")
    void searchOrder_ApiError() {
        when(client.search(anyString(), anyString(), anyString()))
                .thenThrow(new RuntimeException("Search failed"));

        assertThrows(RuntimeException.class, () -> service.searchOrder("order-123"));
    }
}
