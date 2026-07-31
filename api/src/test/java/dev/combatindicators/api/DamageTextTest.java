package dev.combatindicators.api;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DamageTextTest {

    @Test
    void formatsOneDecimalWithoutLocaleState() {
        assertEquals("0.0", DamageText.oneDecimal(0.0D));
        assertEquals("12.3", DamageText.oneDecimal(12.34D));
        assertEquals("12.4", DamageText.oneDecimal(12.35D));
    }

    @Test
    void clampsInvalidValuesToZero() {
        assertEquals("0.0", DamageText.oneDecimal(-4.0D));
        assertEquals("0.0", DamageText.oneDecimal(Double.NaN));
        assertEquals("0.0", DamageText.oneDecimal(Double.POSITIVE_INFINITY));
    }
}
