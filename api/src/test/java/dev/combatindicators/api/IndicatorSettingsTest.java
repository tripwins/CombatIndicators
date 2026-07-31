package dev.combatindicators.api;

import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.configuration.MemoryConfiguration;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class IndicatorSettingsTest {

    @Test
    void configurationValuesAreClampedAndValidated() {
        MemoryConfiguration config = new MemoryConfiguration();
        config.set("automatic-damage.minimum-damage", -12.0D);
        config.set("automatic-damage.color", "not-a-color");
        config.set("automatic-damage.critical-suffix", "abcdefghijklmnopq");
        config.set("render.view-range", 500.0D);
        config.set("render.lifetime-ticks", 2);
        config.set("render.follow-period-ticks", 40);
        config.set("render.scale", 0.0D);

        IndicatorSettings settings = IndicatorSettings.from(config);

        assertEquals(0.0D, settings.minimumDamage());
        assertEquals(NamedTextColor.RED, settings.damageColor());
        assertEquals("abcdefghijklmnop", settings.criticalSuffix());
        assertEquals(128.0F, settings.rendering().viewRange());
        assertEquals(4, settings.rendering().lifetimeTicks());
        assertEquals(4, settings.rendering().followPeriodTicks());
        assertEquals(0.1F, settings.rendering().scale());
    }

    @Test
    void directRenderingSettingsRejectInvalidRanges() {
        assertThrows(IllegalArgumentException.class, () -> new IndicatorSettings.Rendering(
                0.0F,
                12,
                4,
                1.0F,
                0.5F,
                0.6F,
                0.6F,
                1.0F,
                false,
                true
        ));
    }
}
