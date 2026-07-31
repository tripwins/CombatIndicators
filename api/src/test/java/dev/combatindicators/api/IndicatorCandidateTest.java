package dev.combatindicators.api;

import net.kyori.adventure.text.Component;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class IndicatorCandidateTest {

    @Test
    void factoriesPreserveTextAndCancellationPolicy() {
        Component text = Component.text("PARRY");

        IndicatorCandidate enchant = IndicatorCandidate.enchant(text, 25);
        IndicatorCandidate cancelled = IndicatorCandidate.visibleWhenCancelled(text, 50);

        assertSame(text, enchant.text());
        assertFalse(enchant.showWhenCancelled());
        assertTrue(cancelled.showWhenCancelled());
    }
}
