package com.atelie.ecommerce.application.service.config;

import com.atelie.ecommerce.domain.config.SystemConfig;
import com.atelie.ecommerce.domain.config.SystemConfigGateway;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("[DDT] SystemConfigService - Data-Driven Tests")
class SystemConfigServiceDDTTest {

    @Mock
    private SystemConfigGateway gateway;

    @InjectMocks
    private SystemConfigService systemConfigService;

    @BeforeEach
    void setUp() {
    }

    @Test
    @DisplayName("[CF] Get all configs as list should return all configs")
    void getAllCurrentSystemConfigsAsList_ShouldReturnAll() {
        SystemConfig config1 = new SystemConfig("KEY_1", "VALUE_1");
        SystemConfig config2 = new SystemConfig("KEY_2", "VALUE_2");
        
        when(gateway.findAll()).thenReturn(List.of(config1, config2));

        List<SystemConfig> result = systemConfigService.getAllCurrentSystemConfigsAsList();

        assertEquals(2, result.size());
        verify(gateway).findAll();
    }

    @Test
    @DisplayName("[CF] Get all configs as page should return paged results")
    void getAllCurrentSystemConfigsAsPage_ShouldReturnPaged() {
        SystemConfig config = new SystemConfig("KEY_1", "VALUE_1");
        Page<SystemConfig> page = new PageImpl<>(List.of(config), PageRequest.of(0, 10), 1);

        when(gateway.findAll(PageRequest.of(0, 10))).thenReturn(page);

        Page<SystemConfig> result = systemConfigService.getAllCurrentSystemConfigsAsPage(PageRequest.of(0, 10));

        assertEquals(1, result.getTotalElements());
        assertEquals(1, result.getTotalPages());
    }

    @Test
    @DisplayName("[CF] Find by key should return config when exists")
    void findByKey_ExistingKey_ShouldReturnConfig() {
        SystemConfig config = new SystemConfig("APP_NAME", "Ateliê Filhos de Aruanda");
        
        when(gateway.findByKey("APP_NAME")).thenReturn(Optional.of(config));

        Optional<SystemConfig> result = systemConfigService.findByKey("APP_NAME");

        assertTrue(result.isPresent());
        assertEquals("APP_NAME", result.get().key());
    }

    @Test
    @DisplayName("[CF] Find by key should return empty when not exists")
    void findByKey_NonExistingKey_ShouldReturnEmpty() {
        when(gateway.findByKey("NON_EXISTENT")).thenReturn(Optional.empty());

        Optional<SystemConfig> result = systemConfigService.findByKey("NON_EXISTENT");

        assertTrue(result.isEmpty());
    }

    @Test
    @DisplayName("[CF] Upsert should save new config")
    void upsert_NewKey_ShouldSaveConfig() {
        doAnswer(invocation -> null).when(gateway).save(any(SystemConfig.class));

        systemConfigService.upsert("NEW_KEY", "NEW_VALUE");
        
        verify(gateway).save(argThat(config -> "NEW_KEY".equals(config.key())));
    }

    @Test
    @DisplayName("[CF] Upsert should update existing config")
    void upsert_ExistingKey_ShouldUpdateConfig() {
        SystemConfig existingConfig = new SystemConfig("EXISTING_KEY", "OLD_VALUE");
        
        when(gateway.findByKey("EXISTING_KEY")).thenReturn(Optional.of(existingConfig));
        doAnswer(invocation -> null).when(gateway).save(any(SystemConfig.class));

        systemConfigService.upsert("EXISTING_KEY", "NEW_VALUE");
        
        verify(gateway).save(argThat(config -> "EXISTING_KEY".equals(config.key())));
    }

    @Test
    @DisplayName("[CF] Delete should remove config by key")
    void delete_ExistingKey_ShouldDeleteConfig() {
        doNothing().when(gateway).deleteByKey("KEY_TO_DELETE");

        assertDoesNotThrow(() -> systemConfigService.delete("KEY_TO_DELETE"));
        
        verify(gateway).deleteByKey("KEY_TO_DELETE");
    }

    @Test
    @DisplayName("[BC] Empty list should return empty page")
    void getAllCurrentSystemConfigsAsPage_EmptyList_ShouldReturnEmptyPage() {
        Page<SystemConfig> emptyPage = new PageImpl<>(List.of(), PageRequest.of(0, 10), 0);

        when(gateway.findAll(PageRequest.of(0, 10))).thenReturn(emptyPage);

        Page<SystemConfig> result = systemConfigService.getAllCurrentSystemConfigsAsPage(PageRequest.of(0, 10));

        assertEquals(0, result.getTotalElements());
        assertTrue(result.isEmpty());
    }
}