package com.atelie.ecommerce.application.service.notification;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;

import org.junit.jupiter.api.Test;

class AlertDeduplicationServiceDDTTest {

	private final AlertDeduplicationService service = new AlertDeduplicationService();

	@Test
	void shouldSend_FirstCall_ReturnsTrue() {
		assertTrue(service.shouldSend("key1", Duration.ofMinutes(15), 1000L));
	}

	@Test
	void shouldSend_SameKeyWithinWindow_ReturnsFalse() {
		service.shouldSend("key2", Duration.ofMinutes(15), 1000L);
		assertFalse(service.shouldSend("key2", Duration.ofMinutes(15), 2000L));
	}

	@Test
	void shouldSend_SameKeyAfterWindow_ReturnsTrue() {
		Duration window = Duration.ofMinutes(15);
		long now = 1000L;
		service.shouldSend("key3", window, now);
		// janela de 15 min = 900000 ms; avançar além
		assertTrue(service.shouldSend("key3", window, now + 900001L));
	}

	@Test
	void shouldSend_BlankKey_AlwaysTrue() {
		assertTrue(service.shouldSend("", Duration.ofMinutes(15), 1000L));
		assertTrue(service.shouldSend(null, Duration.ofMinutes(15), 1000L));
	}

	@Test
	void shouldSend_DifferentKeys_Independent() {
		assertTrue(service.shouldSend("a", Duration.ofMinutes(15), 1000L));
		assertTrue(service.shouldSend("b", Duration.ofMinutes(15), 1000L));
	}

	@Test
	void reset_ClearsCache() {
		service.shouldSend("resetKey", Duration.ofMinutes(15), 1000L);
		service.reset();
		assertTrue(service.shouldSend("resetKey", Duration.ofMinutes(15), 1000L));
	}

	@Test
	void constants_HaveExpectedValues() {
		org.junit.jupiter.api.Assertions.assertEquals(Duration.ofMinutes(15), AlertDeduplicationService.P1_WINDOW);
		org.junit.jupiter.api.Assertions.assertEquals(Duration.ofMinutes(30), AlertDeduplicationService.P2_WINDOW);
		org.junit.jupiter.api.Assertions.assertEquals(Duration.ofMinutes(60), AlertDeduplicationService.P3_WINDOW);
	}
}