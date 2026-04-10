package com.atelie.ecommerce.domain.subscription;

import com.atelie.ecommerce.domain.subscription.model.SubscriptionFrequency;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class SubscriptionFrequencyDDTTest {

    @Test
    void weekly_HasCorrectValues() {
        SubscriptionFrequency frequency = SubscriptionFrequency.WEEKLY;

        assertEquals(7, frequency.getDays());
        assertEquals("Semanal", frequency.getLabel());
        assertEquals(new BigDecimal("5.00"), frequency.getDiscountPercentage());
    }

    @Test
    void biweekly_HasCorrectValues() {
        SubscriptionFrequency frequency = SubscriptionFrequency.BIWEEKLY;

        assertEquals(15, frequency.getDays());
        assertEquals("Quinzenal", frequency.getLabel());
        assertEquals(new BigDecimal("10.00"), frequency.getDiscountPercentage());
    }

    @Test
    void monthly_HasCorrectValues() {
        SubscriptionFrequency frequency = SubscriptionFrequency.MONTHLY;

        assertEquals(30, frequency.getDays());
        assertEquals("Mensal", frequency.getLabel());
        assertEquals(new BigDecimal("15.00"), frequency.getDiscountPercentage());
    }

    @Test
    void fromString_ValidString_ReturnsFrequency() {
        assertEquals(SubscriptionFrequency.WEEKLY, SubscriptionFrequency.fromString("WEEKLY"));
        assertEquals(SubscriptionFrequency.BIWEEKLY, SubscriptionFrequency.fromString("biweekly"));
        assertEquals(SubscriptionFrequency.MONTHLY, SubscriptionFrequency.fromString("MONTHLY"));
    }

    @Test
    void fromString_NullInput_ReturnsNull() {
        assertNull(SubscriptionFrequency.fromString(null));
    }

    @Test
    void fromString_InvalidString_ThrowsException() {
        assertThrows(IllegalArgumentException.class, () -> SubscriptionFrequency.fromString("INVALID"));
    }
}